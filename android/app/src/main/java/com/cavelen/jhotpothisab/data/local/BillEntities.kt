package com.cavelen.jhotpothisab.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import androidx.room.TypeConverter
import com.cavelen.jhotpothisab.domain.model.BillCurrency
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.UnitType
import java.math.BigDecimal

@Entity(
    tableName = "bills",
    indices = [Index("createdAtEpochMillis")]
)
data class BillEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val createdAtEpochMillis: Long,
    val totalAmount: BigDecimal,
    val paidAmount: BigDecimal,
    val changeAmount: BigDecimal,
    val paymentStatus: PaymentStatus,
    @ColumnInfo(defaultValue = "'BDT'") val currency: BillCurrency = BillCurrency.BDT,
    val customerName: String? = null
)

@Entity(
    tableName = "bill_items",
    foreignKeys = [
        ForeignKey(
            entity = BillEntity::class,
            parentColumns = ["id"],
            childColumns = ["billId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("billId")]
)
data class BillItemEntity(
    @PrimaryKey(autoGenerate = true)
    val itemId: Long = 0L,
    val billId: Long,
    val clientItemId: String,
    val quantity: BigDecimal,
    val quantityDisplay: String,
    val unit: UnitType,
    val rate: BigDecimal,
    val rateDisplay: String,
    val itemTotal: BigDecimal,
    @ColumnInfo(defaultValue = "''") val productName: String = ""
)

data class BillWithItems(
    @Embedded val bill: BillEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "billId"
    )
    val items: List<BillItemEntity>
)

@Entity(tableName = "draft_bill")
data class DraftBillEntity(
    @PrimaryKey val id: Int = 1,
    val itemsJson: String,
    val quantityInput: String,
    val rateInput: String,
    val unit: UnitType,
    val paidInput: String,
    val mode: String,
    val editingItemId: String? = null,
    val editingProductName: String? = null
)

class HisabTypeConverters {
    @TypeConverter
    fun fromBigDecimal(value: BigDecimal?): String? = value?.toPlainString()

    @TypeConverter
    fun toBigDecimal(value: String?): BigDecimal? = value?.let { raw ->
        runCatching { BigDecimal(raw) }.getOrDefault(BigDecimal.ZERO)
    }

    @TypeConverter
    fun fromUnitType(unit: UnitType): String = unit.name

    @TypeConverter
    fun toUnitType(value: String): UnitType = when (value.uppercase()) {
        "KG" -> UnitType.KG
        "G", "GRAM" -> UnitType.G
        "L", "LITRE" -> UnitType.L
        "PCS", "PIECES" -> UnitType.PCS
        else -> UnitType.KG
    }

    @TypeConverter
    fun fromPaymentStatus(status: PaymentStatus): String = status.name

    @TypeConverter
    fun toPaymentStatus(value: String): PaymentStatus =
        PaymentStatus.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
            ?: PaymentStatus.EXACT
}
