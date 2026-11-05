package com.cavelen.jhotpothisab.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cavelen.jhotpothisab.data.local.BillEntity
import com.cavelen.jhotpothisab.data.local.BillItemEntity
import com.cavelen.jhotpothisab.data.local.JhotpotHisabDatabase
import com.cavelen.jhotpothisab.data.repository.BillRepository
import com.cavelen.jhotpothisab.domain.model.PaymentStatus
import com.cavelen.jhotpothisab.domain.model.UnitType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal

@RunWith(AndroidJUnit4::class)
class RoomMigrationAndScaleTest {

    private lateinit var context: Context
    private val tempDbName = "qa_isolated_migration_test.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(tempDbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(tempDbName)
    }

    @Test
    fun migrateVersion1To2_preservesExistingBillsItemsDraftAndAddsTimestampIndex() = runBlocking {
        // Create authentic Room v1 SQLite schema directly in an isolated test DB file.
        val v1Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(tempDbName)
            .callback(
                object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `bills` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `createdAtEpochMillis` INTEGER NOT NULL,
                                `totalAmount` TEXT NOT NULL,
                                `paidAmount` TEXT NOT NULL,
                                `changeAmount` TEXT NOT NULL,
                                `paymentStatus` TEXT NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `bill_items` (
                                `itemId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `billId` INTEGER NOT NULL,
                                `clientItemId` TEXT NOT NULL,
                                `quantity` TEXT NOT NULL,
                                `quantityDisplay` TEXT NOT NULL,
                                `unit` TEXT NOT NULL,
                                `rate` TEXT NOT NULL,
                                `rateDisplay` TEXT NOT NULL,
                                `itemTotal` TEXT NOT NULL,
                                FOREIGN KEY(`billId`) REFERENCES `bills`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                            )
                            """.trimIndent()
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_bill_items_billId` ON `bill_items` (`billId`)")
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `draft_bill` (
                                `id` INTEGER NOT NULL,
                                `itemsJson` TEXT NOT NULL,
                                `quantityInput` TEXT NOT NULL,
                                `rateInput` TEXT NOT NULL,
                                `unit` TEXT NOT NULL,
                                `paidInput` TEXT NOT NULL,
                                `mode` TEXT NOT NULL,
                                PRIMARY KEY(`id`)
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                }
            )
            .build()

        val v1Helper = FrameworkSQLiteOpenHelperFactory().create(v1Config)
        val v1Db = v1Helper.writableDatabase
        val billValues = ContentValues().apply {
            put("id", 7L)
            put("createdAtEpochMillis", 1763800000000L)
            put("totalAmount", "275.50")
            put("paidAmount", "300.00")
            put("changeAmount", "24.50")
            put("paymentStatus", "CHANGE_DUE")
        }
        v1Db.insert("bills", SQLiteDatabase.CONFLICT_ABORT, billValues)

        val itemValues = ContentValues().apply {
            put("billId", 7L)
            put("clientItemId", "v1-item-1")
            put("quantity", "500")
            put("quantityDisplay", "500")
            put("unit", "G")
            put("rate", "551")
            put("rateDisplay", "551")
            put("itemTotal", "275.50")
        }
        v1Db.insert("bill_items", SQLiteDatabase.CONFLICT_ABORT, itemValues)

        val draftValues = ContentValues().apply {
            put("id", 1)
            put("itemsJson", "[]")
            put("quantityInput", "2.5")
            put("rateInput", "60")
            put("unit", "KG")
            put("paidInput", "150")
            put("mode", "PAYMENT")
        }
        v1Db.insert("draft_bill", SQLiteDatabase.CONFLICT_ABORT, draftValues)
        v1Db.close()
        v1Helper.close()

        // Re-open with Room v2 + MIGRATION_1_2 and verify schema integrity + preserved data.
        val migratedDb = Room.databaseBuilder(context, JhotpotHisabDatabase::class.java, tempDbName)
            .addMigrations(JhotpotHisabDatabase.MIGRATION_1_2)
            .build()

        try {
            val dao = migratedDb.billDao()
            val allBills = dao.observeAllBills().first()
            assertEquals(1, allBills.size)
            assertEquals(7L, allBills.first().bill.id)
            assertEquals(BigDecimal("275.50"), allBills.first().bill.totalAmount)
            assertEquals(1, allBills.first().items.size)
            assertEquals(UnitType.G, allBills.first().items.first().unit)

            val draft = dao.getDraftBill()
            assertNotNull(draft)
            assertEquals("2.5", draft?.quantityInput)
            assertEquals("60", draft?.rateInput)

            // Verify newly created index from MIGRATION_1_2 exists on SQLite bills table.
            val sqlite = migratedDb.openHelper.readableDatabase
            val indexNames = buildList {
                sqlite.query("PRAGMA index_list(`bills`)").use { cursor ->
                    val nameIdx = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIdx >= 0) add(cursor.getString(nameIdx))
                    }
                }
            }
            assertTrue(indexNames.contains("index_bills_createdAtEpochMillis"))

            // Post-upgrade write clears draft cleanly while preserving historical bills.
            val newId = dao.insertCompleteBillAndClearDraft(
                BillEntity(
                    createdAtEpochMillis = 1763800010000L,
                    totalAmount = BigDecimal("120.00"),
                    paidAmount = BigDecimal("120.00"),
                    changeAmount = BigDecimal.ZERO,
                    paymentStatus = PaymentStatus.EXACT
                ),
                listOf(
                    BillItemEntity(
                        billId = 0L,
                        clientItemId = "v2-item-1",
                        quantity = BigDecimal("2"),
                        quantityDisplay = "2",
                        unit = UnitType.KG,
                        rate = BigDecimal("60"),
                        rateDisplay = "60",
                        itemTotal = BigDecimal("120.00")
                    )
                )
            )
            assertTrue(newId > 7L)
            assertNull(dao.getDraftBill())
            assertEquals(2, dao.observeAllBills().first().size)
        } finally {
            migratedDb.close()
        }
    }

    @Test
    fun disposableDatabase_handlesTenThousandBillsExactReportAndCascadeDelete() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, JhotpotHisabDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val dao = db.billDao()
            val repository = BillRepository(dao)
            val baseTime = 1763800000000L
            var expectedTotalSales = BigDecimal.ZERO.setScale(2)
            var expectedTotalItems = 0

            // Batch insert 10,000 realistic bills inside one Room transaction for speed and atomicity.
            db.runInTransaction {
                for (i in 1..10_000) {
                    val itemCount = 1 + (i % 3)
                    val total = BigDecimal("${50 + (i % 500)}.00")
                    expectedTotalSales = expectedTotalSales.add(total)
                    expectedTotalItems += itemCount

                    val sqlBillId = i.toLong()
                    db.openHelper.writableDatabase.execSQL(
                        "INSERT INTO bills (id, createdAtEpochMillis, totalAmount, paidAmount, changeAmount, paymentStatus) VALUES (?, ?, ?, ?, ?, ?)",
                        arrayOf<Any>(
                            sqlBillId,
                            baseTime + i * 1_000L,
                            total.toPlainString(),
                            total.toPlainString(),
                            "0.00",
                            PaymentStatus.EXACT.name
                        )
                    )
                    for (j in 1..itemCount) {
                        db.openHelper.writableDatabase.execSQL(
                            "INSERT INTO bill_items (billId, clientItemId, quantity, quantityDisplay, unit, rate, rateDisplay, itemTotal) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                            arrayOf<Any>(
                                sqlBillId,
                                "item-$i-$j",
                                "1",
                                "1",
                                UnitType.KG.name,
                                total.toPlainString(),
                                total.toPlainString(),
                                if (j == 1) total.toPlainString() else "0.00"
                            )
                        )
                    }
                }
            }

            val report = repository.observeSalesReport(
                startEpochMillis = baseTime,
                endEpochMillis = baseTime + 20_000_000L
            ).first()

            assertEquals(10_000, report.totalBills)
            assertEquals(expectedTotalItems, report.totalItems)
            assertEquals(expectedTotalSales, report.totalSales)
            assertEquals(10_000L, report.bills.first().id)
            assertEquals(1L, report.bills.last().id)

            // Verify ON DELETE CASCADE removes child rows with zero orphans.
            val deleteResult = repository.deleteCompletedBill(5_000L)
            assertTrue(deleteResult.isSuccess)
            val orphanCount = db.openHelper.readableDatabase.query(
                "SELECT COUNT(*) FROM bill_items WHERE billId = 5000"
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else -1
            }
            assertEquals(0, orphanCount)
        } finally {
            db.close()
        }
    }
}
