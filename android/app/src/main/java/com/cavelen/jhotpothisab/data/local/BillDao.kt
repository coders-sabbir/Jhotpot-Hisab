package com.cavelen.jhotpothisab.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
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
            "ORDER BY createdAtEpochMillis DESC, id DESC"
    )
    fun observeBillsInRange(
        startEpochMillis: Long,
        endEpochMillis: Long
    ): Flow<List<BillWithItems>>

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

    @Query("DELETE FROM bills WHERE id = :billId")
    suspend fun deleteBillById(billId: Long)

    @Query("SELECT * FROM draft_bill WHERE id = 1 LIMIT 1")
    suspend fun getDraftBill(): DraftBillEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraftBill(draft: DraftBillEntity)

    @Query("DELETE FROM draft_bill WHERE id = 1")
    suspend fun clearDraftBill()
}
