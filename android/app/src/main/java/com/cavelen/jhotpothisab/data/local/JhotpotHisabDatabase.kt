package com.cavelen.jhotpothisab.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [BillEntity::class, BillItemEntity::class, DraftBillEntity::class],
    version = 2,
    exportSchema = true
)
@TypeConverters(HisabTypeConverters::class)
abstract class JhotpotHisabDatabase : RoomDatabase() {
    abstract fun billDao(): BillDao

    companion object {
        @Volatile
        private var INSTANCE: JhotpotHisabDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_bills_createdAtEpochMillis` " +
                        "ON `bills` (`createdAtEpochMillis`)"
                )
            }
        }

        fun getInstance(context: Context): JhotpotHisabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    JhotpotHisabDatabase::class.java,
                    "smart_hisab.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
