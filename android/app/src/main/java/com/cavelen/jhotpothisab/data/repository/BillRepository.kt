package com.cavelen.jhotpothisab.data.repository

import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.data.local.BillDao
import com.cavelen.jhotpothisab.data.local.BillEntity
import com.cavelen.jhotpothisab.data.local.BillItemEntity
import com.cavelen.jhotpothisab.data.local.BillPaymentUpdate
import com.cavelen.jhotpothisab.data.local.BillWithItems
import com.cavelen.jhotpothisab.data.local.DraftBillEntity
import com.cavelen.jhotpothisab.domain.credit.CustomerLedger
import com.cavelen.jhotpothisab.domain.history.SalesReport
import com.cavelen.jhotpothisab.domain.history.SalesReportCalculator
import com.cavelen.jhotpothisab.domain.model.BillItem
import com.cavelen.jhotpothisab.domain.model.CalculatorMode
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import com.cavelen.jhotpothisab.domain.model.CustomerNames
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.UnitType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

data class DraftBillSnapshot(
    val items: List<BillItem>,
    val quantityInput: String,
    val rateInput: String,
    val unit: UnitType,
    val paidInput: String,
    val mode: CalculatorMode,
    val editingItemId: String? = null,
    val editingProductName: String? = null
)

interface BillStorage {
    fun observeCompletedBills(): Flow<List<CompletedBill>>

    /** Bills that carry a customer name: every credit sale, including ones paid off later. */
    fun observeNamedBills(): Flow<List<CompletedBill>> =
        observeCompletedBills().map { bills -> bills.filter { !it.customerName.isNullOrBlank() } }

    fun observeSalesReport(startEpochMillis: Long, endEpochMillis: Long, currency: BillCurrency = BillCurrency.BDT): Flow<SalesReport>
    suspend fun saveCompletedSale(
        items: List<BillItem>,
        totalAmount: BigDecimal,
        paidAmount: BigDecimal,
        changeAmount: BigDecimal,
        status: PaymentStatus,
        currency: BillCurrency,
        customerName: String?
    ): Result<Long>
    suspend fun updatePayment(bill: CompletedBill, paid: Boolean, name: String): Boolean

    /** Records money a customer paid later against [dueBills], oldest bill first. */
    suspend fun receiveCustomerPayment(dueBills: List<CompletedBill>, amount: BigDecimal): Boolean
    suspend fun deleteCompletedBill(billId: Long): Result<Unit>
    suspend fun saveDraft(snapshot: DraftBillSnapshot)
    suspend fun loadDraft(): DraftBillSnapshot?
    suspend fun clearDraft()
}

class InMemoryBillStorage : BillStorage {
    private val bills = MutableStateFlow<List<CompletedBill>>(emptyList())
    private var nextId = 1L
    private var draft: DraftBillSnapshot? = null

    override fun observeCompletedBills(): Flow<List<CompletedBill>> = bills

    override fun observeSalesReport(startEpochMillis: Long, endEpochMillis: Long, currency: BillCurrency): Flow<SalesReport> {
        return bills.map { list ->
            SalesReportCalculator.buildReport(list, startEpochMillis, endEpochMillis, currency)
        }
    }

    suspend fun insertForTest(bill: CompletedBill): Long {
        val assignedId = if (bill.id > 0L) bill.id else nextId++
        val saved = bill.copy(id = assignedId)
        bills.value = listOf(saved) + bills.value
        return assignedId
    }

    override suspend fun saveCompletedSale(
        items: List<BillItem>,
        totalAmount: BigDecimal,
        paidAmount: BigDecimal,
        changeAmount: BigDecimal,
        status: PaymentStatus,
        currency: BillCurrency,
        customerName: String?
    ): Result<Long> {
        val id = nextId++
        val bill = CompletedBill(
            id = id,
            createdAtEpochMillis = System.currentTimeMillis(),
            items = items,
            totalAmount = totalAmount,
            paidAmount = paidAmount,
            changeAmount = changeAmount,
            status = status,
            currency = currency,
            customerName = customerName
        )
        bills.value = listOf(bill) + bills.value
        draft = null
        return Result.success(id)
    }

    override suspend fun updatePayment(bill: CompletedBill, paid: Boolean, name: String): Boolean {
        val current = bills.value
        if (current.none { it == bill }) return false
        val edited = bill.editPayment(paid, name)
        return bills.compareAndSet(current, current.map { if (it.id == bill.id) edited else it })
    }

    override suspend fun receiveCustomerPayment(dueBills: List<CompletedBill>, amount: BigDecimal): Boolean {
        val updates = CustomerLedger.allocatePayment(dueBills, amount) ?: return false
        val current = bills.value
        if (updates.any { (old, _) -> old !in current }) return false
        val updated = updates.associate { (old, new) -> old.id to new }
        return bills.compareAndSet(current, current.map { updated[it.id] ?: it })
    }

    override suspend fun deleteCompletedBill(billId: Long): Result<Unit> {
        bills.value = bills.value.filterNot { it.id == billId }
        return Result.success(Unit)
    }

    override suspend fun saveDraft(snapshot: DraftBillSnapshot) {
        draft = snapshot
    }

    override suspend fun loadDraft(): DraftBillSnapshot? = draft

    override suspend fun clearDraft() {
        draft = null
    }
}

class BillRepository(private val billDao: BillDao) : BillStorage {
    private val draftWrites = Mutex()

    override fun observeCompletedBills(): Flow<List<CompletedBill>> {
        return billDao.observeAllBills().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observeNamedBills(): Flow<List<CompletedBill>> {
        return billDao.observeNamedBills()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)
    }

    override fun observeSalesReport(startEpochMillis: Long, endEpochMillis: Long, currency: BillCurrency): Flow<SalesReport> {
        return billDao.observeBillsInRange(startEpochMillis, endEpochMillis, currency)
            .map { list ->
                val domainBills = list.map { it.toDomain() }
                SalesReportCalculator.buildReport(domainBills, startEpochMillis, endEpochMillis, currency)
            }
            .flowOn(Dispatchers.Default)
    }

    override suspend fun saveCompletedSale(
        items: List<BillItem>,
        totalAmount: BigDecimal,
        paidAmount: BigDecimal,
        changeAmount: BigDecimal,
        status: PaymentStatus,
        currency: BillCurrency,
        customerName: String?
    ): Result<Long> = runCatching {
        require(items.isNotEmpty()) { "Cannot save an empty bill" }
        require(totalAmount >= BigDecimal.ZERO) { "Total amount cannot be negative" }
        if (status == PaymentStatus.ON_CREDIT) {
            require(!customerName.isNullOrBlank() && totalAmount.signum() > 0)
            // Part payment: the customer may pay some now and owe the rest.
            require(paidAmount.signum() >= 0 && paidAmount < totalAmount && changeAmount.signum() == 0)
        } else {
            require(customerName == null && paidAmount >= totalAmount)
        }
        require(changeAmount >= BigDecimal.ZERO) { "Change amount cannot be negative" }

        val billEntity = BillEntity(
            createdAtEpochMillis = System.currentTimeMillis(),
            totalAmount = totalAmount,
            paidAmount = paidAmount,
            changeAmount = changeAmount,
            paymentStatus = status,
            currency = currency,
            customerName = customerName?.let(CustomerNames::clean)
        )
        val itemEntities = items.map { item ->
            BillItemEntity(
                billId = 0L,
                clientItemId = item.id,
                quantity = item.quantity,
                quantityDisplay = item.quantityDisplay,
                unit = item.unit,
                rate = item.rate,
                rateDisplay = item.rateDisplay,
                productName = item.productName,
                itemTotal = item.total
            )
        }
        draftWrites.withLock { billDao.insertCompleteBillAndClearDraft(billEntity, itemEntities) }
    }

    override suspend fun updatePayment(bill: CompletedBill, paid: Boolean, name: String): Boolean {
        val edited = bill.editPayment(paid, name)
        return billDao.updatePayment(
            bill.id, bill.status, bill.customerName, edited.status,
            edited.paidAmount, edited.changeAmount, edited.customerName
        ) == 1
    }

    override suspend fun receiveCustomerPayment(dueBills: List<CompletedBill>, amount: BigDecimal): Boolean {
        val updates = CustomerLedger.allocatePayment(dueBills, amount) ?: return false
        return try {
            billDao.applyCollectedPayments(
                updates.map { (old, new) ->
                    BillPaymentUpdate(
                        id = old.id,
                        previousStatus = old.status,
                        previousPaid = old.paidAmount,
                        status = new.status,
                        paid = new.paidAmount,
                        change = new.changeAmount
                    )
                }
            )
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun deleteCompletedBill(billId: Long): Result<Unit> = runCatching {
        billDao.deleteBillById(billId)
    }

    override suspend fun saveDraft(snapshot: DraftBillSnapshot) {
        // Serialize writes in input order, including reset and checkout, while encoding off the UI thread.
        draftWrites.withLock {
            val itemsJson = withContext(Dispatchers.Default) {
                JSONArray().apply {
                    snapshot.items.forEach { item ->
                        put(JSONObject().apply {
                            put("id", item.id)
                            put("productName", item.productName)
                            put("qty", item.quantity.toPlainString())
                            put("qtyDisplay", item.quantityDisplay)
                            put("unit", item.unit.name)
                            put("rate", item.rate.toPlainString())
                            put("rateDisplay", item.rateDisplay)
                            put("total", item.total.toPlainString())
                        })
                    }
                }.toString()
            }
            billDao.upsertDraftBill(
                DraftBillEntity(
                    id = 1,
                    itemsJson = itemsJson,
                    quantityInput = snapshot.quantityInput,
                    rateInput = snapshot.rateInput,
                    unit = snapshot.unit,
                    paidInput = snapshot.paidInput,
                    editingItemId = snapshot.editingItemId,
                    editingProductName = snapshot.editingProductName,
                    mode = snapshot.mode.name
                )
            )
        }
    }

    override suspend fun loadDraft(): DraftBillSnapshot? = withContext(Dispatchers.Default) {
        runCatching {
            val draft = billDao.getDraftBill() ?: return@runCatching null
            val jsonArray = JSONArray(draft.itemsJson)
            val items = buildList(jsonArray.length()) {
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val unitName = obj.getString("unit").uppercase()
                    val unit = when (unitName) {
                        "G", "GRAM" -> UnitType.G
                        "L", "LITRE" -> UnitType.L
                        "PCS", "PIECES" -> UnitType.PCS
                        else -> UnitType.KG
                    }
                    val qty = BigDecimal(obj.getString("qty"))
                    val rate = BigDecimal(obj.getString("rate"))
                    val total = BigDecimal(obj.getString("total"))
                    if (qty <= BigDecimal.ZERO || rate < BigDecimal.ZERO || total < BigDecimal.ZERO) {
                        continue
                    }
                    add(
                        BillItem(
                            id = obj.getString("id"),
                            productName = obj.optString("productName", ""),
                            quantity = qty,
                            quantityDisplay = obj.getString("qtyDisplay"),
                            unit = unit,
                            rate = rate,
                            rateDisplay = obj.getString("rateDisplay"),
                            total = total
                        )
                    )
                }
            }
            DraftBillSnapshot(
                items = items,
                quantityInput = draft.quantityInput,
                rateInput = draft.rateInput,
                unit = draft.unit,
                paidInput = draft.paidInput,
                editingItemId = draft.editingItemId,
                editingProductName = draft.editingProductName,
                mode = runCatching { CalculatorMode.valueOf(draft.mode) }.getOrDefault(CalculatorMode.ADD_ITEMS)
            )
        }.getOrNull()
    }

    override suspend fun clearDraft() {
        draftWrites.withLock { billDao.clearDraftBill() }
    }

    private fun BillWithItems.toDomain(): CompletedBill {
        return CompletedBill(
            id = bill.id,
            createdAtEpochMillis = bill.createdAtEpochMillis,
            items = items.map { entity ->
                BillItem(
                    id = entity.clientItemId,
                    productName = entity.productName,
                    quantity = entity.quantity,
                    quantityDisplay = entity.quantityDisplay,
                    unit = entity.unit,
                    rate = entity.rate,
                    rateDisplay = entity.rateDisplay,
                    total = entity.itemTotal
                )
            },
            totalAmount = bill.totalAmount,
            paidAmount = bill.paidAmount,
            changeAmount = bill.changeAmount,
            currency = bill.currency,
            customerName = bill.customerName,
            status = bill.paymentStatus
        )
    }
}
