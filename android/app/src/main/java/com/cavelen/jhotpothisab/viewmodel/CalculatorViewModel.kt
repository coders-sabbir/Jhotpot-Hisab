package com.cavelen.jhotpothisab.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.data.repository.BillStorage
import com.cavelen.jhotpothisab.data.repository.DraftBillSnapshot
import com.cavelen.jhotpothisab.data.repository.InMemoryBillStorage
import com.cavelen.jhotpothisab.domain.calculator.CalculationOutcome
import com.cavelen.jhotpothisab.domain.calculator.FieldValidation
import com.cavelen.jhotpothisab.domain.calculator.HisabCalculator
import com.cavelen.jhotpothisab.domain.calculator.KeypadAction
import com.cavelen.jhotpothisab.domain.model.ActiveInput
import com.cavelen.jhotpothisab.domain.model.BillItem
import com.cavelen.jhotpothisab.domain.model.CalculatorMode
import com.cavelen.jhotpothisab.domain.model.CustomerNames
import com.cavelen.jhotpothisab.domain.model.PaymentEvaluation
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.UnitType
import com.cavelen.jhotpothisab.domain.model.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import java.math.BigDecimal
import java.util.UUID

data class CalculatorUiState(
    val items: List<BillItem> = emptyList(),
    val unit: UnitType = UnitType.KG,
    val quantityInput: String = "",
    val rateInput: String = "",
    val paidInput: String = "",
    val activeInput: ActiveInput = ActiveInput.QUANTITY,
    val mode: CalculatorMode = CalculatorMode.ADD_ITEMS,
    val editingItemId: String? = null,
    val editingProductName: String = "",
    val currentItemPreview: BigDecimal? = null,
    val totalBill: BigDecimal = BigDecimal.ZERO.setScale(2),
    val paymentEvaluation: PaymentEvaluation = HisabCalculator.evaluatePayment(BigDecimal.ZERO, ""),
    val validationError: ValidationError? = null,
    val databaseError: Boolean = false,
    val saleSavedEvent: Boolean = false,
    val awaitingCreditName: Boolean = false,
    val isSavingSale: Boolean = false,
    /** Set with [saleSavedEvent] when the sale was saved on credit: who owes, and how much from this bill. */
    val savedCreditCustomer: String? = null,
    val savedCreditDue: BigDecimal? = null
) {
    /** The customer paid less than the bill (nothing, or part of it): the rest goes on credit. */
    val isCreditPayment: Boolean
        get() = paymentEvaluation.status == PaymentStatus.INSUFFICIENT

    val canCompleteSale: Boolean
        get() = items.isNotEmpty() && !isSavingSale && (paymentEvaluation.isSufficient || isCreditPayment)

    val allowDecimal: Boolean
        get() = when (activeInput) {
            ActiveInput.PAYMENT -> true
            ActiveInput.QUANTITY -> unit != UnitType.PCS
            ActiveInput.RATE -> true
        }
}

class CalculatorViewModel(
    private val storage: BillStorage = InMemoryBillStorage(),
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedQty: String? = savedStateHandle["qty"]
            val savedRate: String? = savedStateHandle["rate"]
            val savedPaid: String? = savedStateHandle["paid"]
            val savedUnit: UnitType? = savedStateHandle.get<String>("unit")?.let { raw ->
                runCatching { UnitType.valueOf(raw) }.getOrNull()
            }
            val savedMode: CalculatorMode? = savedStateHandle.get<String>("mode")?.let { raw ->
                runCatching { CalculatorMode.valueOf(raw) }.getOrNull()
            }
            val savedActiveInput: ActiveInput? = savedStateHandle.get<String>("activeInput")?.let { raw ->
                runCatching { ActiveInput.valueOf(raw) }.getOrNull()
            }

            val draft = storage.loadDraft()
            if (draft != null) {
                val editedItem = draft.items.firstOrNull { it.id == draft.editingItemId }
                val resolvedMode = savedMode ?: draft.mode
                val resolvedActiveInput = savedActiveInput ?: if (resolvedMode == CalculatorMode.PAYMENT) {
                    ActiveInput.PAYMENT
                } else {
                    ActiveInput.QUANTITY
                }
                val resolvedUnit = savedUnit ?: draft.unit
                val resolvedQty = HisabCalculator.normalizeQuantityForUnit(savedQty ?: draft.quantityInput, resolvedUnit)
                _uiState.update { state ->
                    recomputeDerived(
                        state.copy(
                            items = draft.items,
                            editingItemId = editedItem?.id,
                            editingProductName = draft.editingProductName ?: editedItem?.productName.orEmpty(),
                            quantityInput = resolvedQty,
                            rateInput = savedRate ?: draft.rateInput,
                            unit = resolvedUnit,
                            paidInput = savedPaid ?: draft.paidInput,
                            mode = resolvedMode,
                            activeInput = resolvedActiveInput
                        )
                    )
                }
            } else if (
                savedQty != null || savedRate != null || savedPaid != null ||
                savedUnit != null || savedMode != null || savedActiveInput != null
            ) {
                val resolvedMode = savedMode ?: CalculatorMode.ADD_ITEMS
                val resolvedUnit = savedUnit ?: UnitType.KG
                val resolvedActiveInput = savedActiveInput ?: if (resolvedMode == CalculatorMode.PAYMENT) {
                    ActiveInput.PAYMENT
                } else {
                    ActiveInput.QUANTITY
                }
                _uiState.update { state ->
                    recomputeDerived(
                        state.copy(
                            quantityInput = HisabCalculator.normalizeQuantityForUnit(savedQty ?: "", resolvedUnit),
                            rateInput = savedRate ?: "",
                            unit = resolvedUnit,
                            paidInput = savedPaid ?: "",
                            mode = resolvedMode,
                            activeInput = resolvedActiveInput
                        )
                    )
                }
            }
        }
    }

    fun selectActiveInput(input: ActiveInput) {
        val nextMode = if (input == ActiveInput.PAYMENT) CalculatorMode.PAYMENT else CalculatorMode.ADD_ITEMS
        savedStateHandle["activeInput"] = input.name
        savedStateHandle["mode"] = nextMode.name
        _uiState.update { state ->
            state.copy(activeInput = input, mode = nextMode, validationError = null)
        }
    }

    fun switchMode(mode: CalculatorMode) {
        val nextInput = if (mode == CalculatorMode.PAYMENT) ActiveInput.PAYMENT else ActiveInput.QUANTITY
        savedStateHandle["mode"] = mode.name
        savedStateHandle["activeInput"] = nextInput.name
        _uiState.update { state ->
            state.copy(mode = mode, activeInput = nextInput, validationError = null)
        }
        persistDraft()
    }

    fun changeUnit(unit: UnitType) {
        _uiState.update { state ->
            val adjustedQty = HisabCalculator.normalizeQuantityForUnit(state.quantityInput, unit)
            savedStateHandle["qty"] = adjustedQty
            savedStateHandle["unit"] = unit.name
            savedStateHandle["activeInput"] = ActiveInput.QUANTITY.name
            savedStateHandle["mode"] = CalculatorMode.ADD_ITEMS.name
            recomputeDerived(
                state.copy(
                    unit = unit,
                    quantityInput = adjustedQty,
                    activeInput = ActiveInput.QUANTITY,
                    mode = CalculatorMode.ADD_ITEMS,
                    validationError = null
                )
            )
        }
        persistDraft()
    }

    fun onKeypadAction(action: KeypadAction) {
        _uiState.update { state ->
            val updated = when (state.activeInput) {
                ActiveInput.PAYMENT -> {
                    val nextPaid = HisabCalculator.applyKeypadInput(
                        current = state.paidInput,
                        action = action,
                        allowDecimal = true
                    )
                    savedStateHandle["paid"] = nextPaid
                    state.copy(paidInput = nextPaid, validationError = null, databaseError = false)
                }
                ActiveInput.QUANTITY -> {
                    val nextQty = HisabCalculator.applyKeypadInput(
                        current = state.quantityInput,
                        action = action,
                        allowDecimal = state.unit != UnitType.PCS
                    )
                    savedStateHandle["qty"] = nextQty
                    state.copy(quantityInput = nextQty, validationError = null, databaseError = false)
                }
                ActiveInput.RATE -> {
                    val nextRate = HisabCalculator.applyKeypadInput(
                        current = state.rateInput,
                        action = action,
                        allowDecimal = true
                    )
                    savedStateHandle["rate"] = nextRate
                    state.copy(rateInput = nextRate, validationError = null, databaseError = false)
                }
            }
            recomputeDerived(updated)
        }
        persistDraft()
    }

    fun setQuickCash(amount: String) {
        savedStateHandle["paid"] = amount
        savedStateHandle["activeInput"] = ActiveInput.PAYMENT.name
        savedStateHandle["mode"] = CalculatorMode.PAYMENT.name
        _uiState.update { state ->
            recomputeDerived(
                state.copy(
                    paidInput = amount,
                    activeInput = ActiveInput.PAYMENT,
                    mode = CalculatorMode.PAYMENT,
                    validationError = null
                )
            )
        }
        persistDraft()
    }

    fun onEnterPressed(currency: BillCurrency = BillCurrency.BDT) {
        val current = _uiState.value
        when (current.activeInput) {
            ActiveInput.QUANTITY -> {
                when (val qtyValidation = HisabCalculator.validateQuantity(current.quantityInput, current.unit)) {
                    is FieldValidation.Invalid -> {
                        _uiState.update { it.copy(validationError = qtyValidation.error) }
                    }
                    is FieldValidation.Valid -> {
                        savedStateHandle["activeInput"] = ActiveInput.RATE.name
                        _uiState.update {
                            it.copy(
                                activeInput = ActiveInput.RATE,
                                validationError = null
                            )
                        }
                    }
                }
            }
            ActiveInput.RATE -> {
                addOrUpdateCurrentItem()
            }
            ActiveInput.PAYMENT -> {
                completeSale(currency)
            }
        }
    }

    fun addOrUpdateCurrentItem() {
        val state = _uiState.value
        when (val result = HisabCalculator.calculateItemTotal(state.quantityInput, state.unit, state.rateInput)) {
            is CalculationOutcome.Failure -> {
                _uiState.update { it.copy(validationError = result.error) }
            }
            is CalculationOutcome.Success -> {
                val qtyDisplay = HisabCalculator.normalizeDisplayNumber(state.quantityInput)
                val rateDisplay = HisabCalculator.normalizeDisplayNumber(state.rateInput)
                val qtyBd = BigDecimal(qtyDisplay)
                val rateBd = BigDecimal(rateDisplay)

                val nextItems = if (state.editingItemId != null) {
                    state.items.map { existing ->
                        if (existing.id == state.editingItemId) {
                            existing.copy(
                                productName = state.editingProductName.trim(),
                                quantity = qtyBd,
                                quantityDisplay = qtyDisplay,
                                unit = state.unit,
                                rate = rateBd,
                                rateDisplay = rateDisplay,
                                total = result.amount
                            )
                        } else {
                            existing
                        }
                    }
                } else {
                    state.items + BillItem(
                        id = UUID.randomUUID().toString(),
                        quantity = qtyBd,
                        quantityDisplay = qtyDisplay,
                        unit = state.unit,
                        rate = rateBd,
                        rateDisplay = rateDisplay,
                        total = result.amount
                    )
                }

                val projectedTotal = HisabCalculator.calculateBillTotal(nextItems)
                if (projectedTotal > HisabCalculator.MAX_ALLOWED_BILL_TOTAL) {
                    _uiState.update { it.copy(validationError = ValidationError.NUMBER_TOO_LARGE) }
                    return
                }

                savedStateHandle["qty"] = ""
                savedStateHandle["rate"] = ""
                savedStateHandle["activeInput"] = ActiveInput.QUANTITY.name
                savedStateHandle["mode"] = CalculatorMode.ADD_ITEMS.name
                _uiState.update {
                    recomputeDerived(
                        it.copy(
                            items = nextItems,
                            quantityInput = "",
                            rateInput = "",
                            editingItemId = null,
                            activeInput = ActiveInput.QUANTITY,
                            validationError = null
                        )
                    )
                }
                persistDraft()
            }
        }
    }

    fun startEditItem(item: BillItem) {
        savedStateHandle["qty"] = item.quantityDisplay
        savedStateHandle["rate"] = item.rateDisplay
        savedStateHandle["unit"] = item.unit.name
        savedStateHandle["activeInput"] = ActiveInput.QUANTITY.name
        savedStateHandle["mode"] = CalculatorMode.ADD_ITEMS.name
        _uiState.update { state ->
            recomputeDerived(
                state.copy(
                    mode = CalculatorMode.ADD_ITEMS,
                    editingItemId = item.id,
                    editingProductName = item.productName,
                    quantityInput = item.quantityDisplay,
                    unit = item.unit,
                    rateInput = item.rateDisplay,
                    activeInput = ActiveInput.QUANTITY,
                    validationError = null
                )
            )
        }
        persistDraft()
    }

    fun setEditingProductName(name: String) {
        if (_uiState.value.editingItemId == null) return
        _uiState.update { it.copy(editingProductName = name) }
        persistDraft()
    }

    fun cancelEdit() {
        savedStateHandle["qty"] = ""
        savedStateHandle["rate"] = ""
        savedStateHandle["activeInput"] = ActiveInput.QUANTITY.name
        _uiState.update { state ->
            recomputeDerived(
                state.copy(
                    editingItemId = null,
                    quantityInput = "",
                    rateInput = "",
                    activeInput = ActiveInput.QUANTITY,
                    validationError = null
                )
            )
        }
        persistDraft()
    }

    fun deleteItem(itemId: String) {
        _uiState.update { state ->
            val nextItems = state.items.filterNot { it.id == itemId }
            val clearedEdit = if (state.editingItemId == itemId) {
                savedStateHandle["qty"] = ""
                savedStateHandle["rate"] = ""
                state.copy(
                    items = nextItems,
                    editingItemId = null,
                    quantityInput = "",
                    rateInput = "",
                    activeInput = ActiveInput.QUANTITY
                )
            } else {
                state.copy(items = nextItems)
            }
            recomputeDerived(clearedEdit.copy(validationError = null))
        }
        persistDraft()
    }

    fun clearAllItems() {
        _uiState.update { state ->
            val nextState = if (state.editingItemId != null) {
                savedStateHandle["qty"] = ""
                savedStateHandle["rate"] = ""
                state.copy(
                    items = emptyList(),
                    editingItemId = null,
                    quantityInput = "",
                    rateInput = "",
                    activeInput = ActiveInput.QUANTITY,
                    validationError = null
                )
            } else {
                state.copy(items = emptyList(), validationError = null)
            }
            recomputeDerived(nextState)
        }
        persistDraft()
    }

    fun onAddButtonPressed() {
        val state = _uiState.value
        when (state.activeInput) {
            ActiveInput.QUANTITY -> {
                if (state.rateInput.isNotBlank()) {
                    addOrUpdateCurrentItem()
                } else {
                    onEnterPressed()
                }
            }
            ActiveInput.RATE -> addOrUpdateCurrentItem()
            ActiveInput.PAYMENT -> {
                if (state.quantityInput.isNotBlank() && state.rateInput.isNotBlank()) {
                    addOrUpdateCurrentItem()
                } else {
                    selectActiveInput(ActiveInput.QUANTITY)
                }
            }
        }
    }

    fun completeSaleOrFocusPayment(currency: BillCurrency = BillCurrency.BDT) {
        val state = _uiState.value
        if (state.activeInput == ActiveInput.PAYMENT) {
            completeSale(currency)
            return
        }
        if (state.items.isEmpty()) {
            onEnterPressed()
            return
        }
        if (state.canCompleteSale) {
            completeSale(currency)
        } else {
            savedStateHandle["activeInput"] = ActiveInput.PAYMENT.name
            savedStateHandle["mode"] = CalculatorMode.PAYMENT.name
            _uiState.update {
                it.copy(
                    activeInput = ActiveInput.PAYMENT,
                    mode = CalculatorMode.PAYMENT,
                    validationError = if (state.paidInput.isBlank()) null else ValidationError.INSUFFICIENT_PAYMENT
                )
            }
        }
    }

    fun dismissCreditForm() {
        _uiState.update { if (it.isSavingSale) it else it.copy(awaitingCreditName = false, databaseError = false) }
    }

    fun completeSale(currency: BillCurrency = BillCurrency.BDT, customerName: String? = null) {
        val state = _uiState.value
        if (state.isSavingSale || state.items.isEmpty()) return
        if (state.paidInput.isBlank()) {
            _uiState.update { it.copy(validationError = ValidationError.EMPTY_PAYMENT) }
            return
        }
        val eval = state.paymentEvaluation
        val name = customerName?.let(CustomerNames::clean)
        if (customerName != null && (!state.awaitingCreditName || !state.isCreditPayment || name.isNullOrEmpty())) return
        if (state.isCreditPayment && name == null) {
            _uiState.update { it.copy(awaitingCreditName = true, validationError = null, databaseError = false) }
            return
        }
        if (!eval.isSufficient && !state.isCreditPayment) {
            _uiState.update { it.copy(validationError = ValidationError.INSUFFICIENT_PAYMENT) }
            return
        }

        _uiState.update { it.copy(isSavingSale = true, databaseError = false) }
        viewModelScope.launch {
            val saved = storage.saveCompletedSale(
                items = state.items,
                totalAmount = eval.totalAmount,
                paidAmount = eval.paidAmount,
                changeAmount = eval.changeAmount,
                currency = currency,
                customerName = name,
                status = if (name == null) eval.status else PaymentStatus.ON_CREDIT
            )
            if (saved.isSuccess) {
                savedStateHandle["qty"] = ""
                savedStateHandle["rate"] = ""
                savedStateHandle["paid"] = ""
                savedStateHandle["unit"] = UnitType.KG.name
                savedStateHandle["activeInput"] = ActiveInput.QUANTITY.name
                savedStateHandle["mode"] = CalculatorMode.ADD_ITEMS.name
                _uiState.value = CalculatorUiState(
                    saleSavedEvent = true,
                    savedCreditCustomer = name,
                    savedCreditDue = name?.let { eval.remainingDue }
                )
            } else {
                _uiState.update { it.copy(isSavingSale = false, databaseError = true) }
            }
        }
    }

    fun consumeSaleSavedEvent() {
        _uiState.update { it.copy(saleSavedEvent = false, savedCreditCustomer = null, savedCreditDue = null) }
    }

    fun resetNewBill() {
        if (_uiState.value.isSavingSale) return
        savedStateHandle["qty"] = ""
        savedStateHandle["rate"] = ""
        savedStateHandle["paid"] = ""
        savedStateHandle["unit"] = UnitType.KG.name
        savedStateHandle["activeInput"] = ActiveInput.QUANTITY.name
        savedStateHandle["mode"] = CalculatorMode.ADD_ITEMS.name
        _uiState.value = CalculatorUiState(
            unit = UnitType.KG,
            activeInput = ActiveInput.QUANTITY,
            mode = CalculatorMode.ADD_ITEMS
        )
        writeDraft { storage.clearDraft() }
    }

    private fun persistDraft() {
        val s = _uiState.value
        if (s.isSavingSale) return
        writeDraft {
            storage.saveDraft(
                DraftBillSnapshot(
                    items = s.items,
                    quantityInput = s.quantityInput,
                    rateInput = s.rateInput,
                    unit = s.unit,
                    paidInput = s.paidInput,
                    editingItemId = s.editingItemId,
                    editingProductName = s.editingItemId?.let { s.editingProductName },
                    mode = s.mode
                )
            )
        }
    }

    private fun writeDraft(write: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                write()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(databaseError = true) }
            }
        }
    }

    private fun recomputeDerived(state: CalculatorUiState): CalculatorUiState {
        val preview = when (val res = HisabCalculator.calculateItemTotal(state.quantityInput, state.unit, state.rateInput)) {
            is CalculationOutcome.Success -> res.amount
            is CalculationOutcome.Failure -> null
        }
        val total = HisabCalculator.calculateBillTotal(state.items)
        val evaluation = HisabCalculator.evaluatePayment(total, state.paidInput)
        return state.copy(
            currentItemPreview = preview,
            totalBill = total,
            paymentEvaluation = evaluation
        )
    }
}
