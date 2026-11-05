package com.cavelen.jhotpothisab.data.repository

import com.cavelen.jhotpothisab.data.local.BillDao
import com.cavelen.jhotpothisab.data.local.BillEntity
import com.cavelen.jhotpothisab.data.local.BillItemEntity
import com.cavelen.jhotpothisab.data.local.BillWithItems
import com.cavelen.jhotpothisab.data.local.DraftBillEntity
import com.cavelen.jhotpothisab.domain.history.SalesReport
import com.cavelen.jhotpothisab.domain.history.SalesReportCalculator
import com.cavelen.jhotpothisab.domain.model.BillItem
import com.cavelen.jhotpothisab.domain.model.CalculatorMode
import com.cavelen.jhotpothisab.domain.model.CompletedBill
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.UnitType
import kotlinx.coroutines.Dispatchers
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
    val mode: CalculatorMode
)

interface BillStorage {
    fun observeCompletedBills(): Flow<List<CompletedBill>>
    fun observeSalesReport(startEpochMillis: Long, endEpochMillis: Long): Flow<SalesReport>
    suspend fun saveCompletedSale(
        items: List<BillItem>,
        totalAmount: BigDecimal,
        paidAmount: BigDecimal,
        changeAmount: BigDecimal,
        status: PaymentStatus
    ): Result<Long>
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

    override fun observeSalesReport(startEpochMillis: Long, endEpochMillis: Long): Flow<SalesReport> {
        return bills.map { list ->
            SalesReportCalculator.buildReport(list, startEpochMillis, endEpochMillis)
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
        status: PaymentStatus
    ): Result<Long> {
        val id = nextId++
        val bill = CompletedBill(
            id = id,
            createdAtEpochMillis = System.currentTimeMillis(),
            items = items,
            totalAmount = totalAmount,
            paidAmount = paidAmount,
            changeAmount = changeAmount,
            status = status
        )
        bills.value = listOf(bill) + bills.value
        draft = null
        return Result.success(id)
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

    override fun observeCompletedBills(): Flow<List<CompletedBill>> {
        return billDao.observeAllBills().map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observeSalesReport(startEpochMillis: Long, endEpochMillis: Long): Flow<SalesReport> {
        return billDao.observeBillsInRange(startEpochMillis, endEpochMillis)
            .map { list ->
                val domainBills = list.map { it.toDomain() }
                SalesReportCalculator.buildReport(domainBills, startEpochMillis, endEpochMillis)
            }
            .flowOn(Dispatchers.Default)
    }

    override suspend fun saveCompletedSale(
        items: List<BillItem>,
        totalAmount: BigDecimal,
        paidAmount: BigDecimal,
        changeAmount: BigDecimal,
        status: PaymentStatus
    ): Result<Long> = runCatching {
        require(items.isNotEmpty()) { "Cannot save an empty bill" }
        require(totalAmount >= BigDecimal.ZERO) { "Total amount cannot be negative" }
        require(paidAmount >= totalAmount) { "Paid amount cannot be less than total" }
        require(changeAmount >= BigDecimal.ZERO) { "Change amount cannot be negative" }

        val billEntity = BillEntity(
            createdAtEpochMillis = System.currentTimeMillis(),
            totalAmount = totalAmount,
            paidAmount = paidAmount,
            changeAmount = changeAmount,
            paymentStatus = status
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
                itemTotal = item.total
            )
        }
        billDao.insertCompleteBillAndClearDraft(billEntity, itemEntities)
    }

    override suspend fun deleteCompletedBill(billId: Long): Result<Unit> = runCatching {
        billDao.deleteBillById(billId)
    }

    override suspend fun saveDraft(snapshot: DraftBillSnapshot) {
        runCatching {
            val jsonArray = JSONArray()
            snapshot.items.forEach { item ->
                jsonArray.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("qty", item.quantity.toPlainString())
                        put("qtyDisplay", item.quantityDisplay)
                        put("unit", item.unit.name)
                        put("rate", item.rate.toPlainString())
                        put("rateDisplay", item.rateDisplay)
                        put("total", item.total.toPlainString())
                    }
                )
            }
            billDao.upsertDraftBill(
                DraftBillEntity(
                    id = 1,
                    itemsJson = jsonArray.toString(),
                    quantityInput = snapshot.quantityInput,
                    rateInput = snapshot.rateInput,
                    unit = snapshot.unit,
                    paidInput = snapshot.paidInput,
                    mode = snapshot.mode.name
                )
            )
        }
    }

    override suspend fun loadDraft(): DraftBillSnapshot? = runCatching {
        val draft = billDao.getDraftBill() ?: return@runCatching null
        val jsonArray = JSONArray(draft.itemsJson)
        val safeCount = jsonArray.length().coerceAtMost(500)
        val items = buildList {
            for (i in 0 until safeCount) {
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
            mode = runCatching { CalculatorMode.valueOf(draft.mode) }.getOrDefault(CalculatorMode.ADD_ITEMS)
        )
    }.getOrNull()

    override suspend fun clearDraft() {
        runCatching { billDao.clearDraftBill() }
    }

    private fun BillWithItems.toDomain(): CompletedBill {
        return CompletedBill(
            id = bill.id,
            createdAtEpochMillis = bill.createdAtEpochMillis,
            items = items.map { entity ->
                BillItem(
                    id = entity.clientItemId,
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
            status = bill.paymentStatus
        )
    }
}
