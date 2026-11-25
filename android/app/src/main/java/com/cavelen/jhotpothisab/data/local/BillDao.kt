package com.cavelen.jhotpothisab.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import java.math.BigDecimal
import kotlinx.coroutines.flow.Flow

@Dao
interface BillDao {
    @Transaction
    @Query("SELECT * FROM bills ORDER BY createdAtEpochMillis DESC, id DESC")
    fun observeAllBills(): Flow<List<BillWithItems>>

    @Transaction
    @Query(
        "SELECT * FROM bills " +
            "WHERE createdAtEpochMillis >= :startEpochMillis " +
            "AND createdAtEpochMillis < :endEpochMillis " +
            "AND currency = :currency " +
            "ORDER BY createdAtEpochMillis DESC, id DESC"
    )
    fun observeBillsInRange(
        startEpochMillis: Long,
        endEpochMillis: Long,
        currency: BillCurrency
    ): Flow<List<BillWithItems>>

    @Transaction
    @Query(
        "SELECT * FROM bills WHERE customerName IS NOT NULL AND customerName != '' " +
            "ORDER BY createdAtEpochMillis DESC, id DESC"
    )
    fun observeNamedBills(): Flow<List<BillWithItems>>

    @Transaction
    @Query("SELECT * FROM bills WHERE id = :billId LIMIT 1")
    suspend fun getBillById(billId: Long): BillWithItems?

    @Insert
    suspend fun insertBill(bill: BillEntity): Long

    @Insert
    suspend fun insertBillItems(items: List<BillItemEntity>)

    @Transaction
    suspend fun insertCompleteBill(bill: BillEntity, items: List<BillItemEntity>): Long {
        require(items.isNotEmpty()) { "Bill must contain at least one item" }
        val id = insertBill(bill)
        insertBillItems(items.map { it.copy(billId = id) })
        return id
    }

    @Transaction
    suspend fun insertCompleteBillAndClearDraft(bill: BillEntity, items: List<BillItemEntity>): Long {
        val id = insertCompleteBill(bill, items)
        clearDraftBill()
        return id
    }

    @Query("""
        UPDATE bills SET paymentStatus = :status, paidAmount = :paid, changeAmount = :change, customerName = :name
        WHERE id = :id AND paymentStatus = :previousStatus AND customerName IS :previousName
    """)
    suspend fun updatePayment(
        id: Long, previousStatus: PaymentStatus, previousName: String?,
        status: PaymentStatus, paid: BigDecimal, change: BigDecimal, name: String?
    ): Int

    @Query("""
        UPDATE bills SET paymentStatus = :status, paidAmount = :paid, changeAmount = :change
        WHERE id = :id AND paymentStatus = :previousStatus AND paidAmount = :previousPaid
    """)
    suspend fun updateCollectedPayment(
        id: Long, previousStatus: PaymentStatus, previousPaid: BigDecimal,
        status: PaymentStatus, paid: BigDecimal, change: BigDecimal
    ): Int

    /** Applies every part of one collected payment, or none of them if any bill changed meanwhile. */
    @Transaction
    suspend fun applyCollectedPayments(updates: List<BillPaymentUpdate>) {
        for (update in updates) {
            val changed = updateCollectedPayment(
                update.id, update.previousStatus, update.previousPaid,
                update.status, update.paid, update.change
            )
            check(changed == 1) { "Bill ${update.id} changed before the payment was saved" }
        }
    }

    @Query("DELETE FROM bills WHERE id = :billId")
    suspend fun deleteBillById(billId: Long)

    @Query("SELECT * FROM draft_bill WHERE id = 1 LIMIT 1")
    suspend fun getDraftBill(): DraftBillEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraftBill(draft: DraftBillEntity)

    @Query("DELETE FROM draft_bill WHERE id = 1")
    suspend fun clearDraftBill()
}

data class BillPaymentUpdate(
    val id: Long,
    val previousStatus: PaymentStatus,
    val previousPaid: BigDecimal,
    val status: PaymentStatus,
    val paid: BigDecimal,
    val change: BigDecimal
)
