package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class Converters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = runCatching {
        TransactionType.valueOf(value)
    }.getOrDefault(TransactionType.EXPENSE)

    @TypeConverter
    fun fromDebtType(value: DebtType): String = value.name

    @TypeConverter
    fun toDebtType(value: String): DebtType = runCatching {
        DebtType.valueOf(value)
    }.getOrDefault(DebtType.OWED_BY_ME)
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        var hasColumn = false
        db.query("PRAGMA table_info(transactions)").use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (nameIdx >= 0 && cursor.getString(nameIdx) == "isPaidFromSavings") {
                    hasColumn = true
                    break
                }
            }
        }
        if (!hasColumn) {
            db.execSQL("ALTER TABLE transactions ADD COLUMN isPaidFromSavings INTEGER NOT NULL DEFAULT 0")
        }
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `archived_alg_post_sms` (
                `id` TEXT NOT NULL,
                `sender` TEXT NOT NULL,
                `rawBody` TEXT NOT NULL,
                `receivedAtMillis` INTEGER NOT NULL,
                `capturedAtMillis` INTEGER NOT NULL,
                `captureSource` TEXT NOT NULL,
                `extractedBalance` REAL,
                `extractedTxAmount` REAL,
                `extractedIsExpense` INTEGER,
                `hasExplicitFeeKeyword` INTEGER NOT NULL,
                `matchedRule` TEXT NOT NULL,
                `studyStatus` TEXT NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val existingCols = HashSet<String>()
        db.query("PRAGMA table_info(transactions)").use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (nameIdx >= 0) {
                    existingCols.add(cursor.getString(nameIdx))
                }
            }
        }
        if ("isAutoAlgPoste" !in existingCols) {
            db.execSQL("ALTER TABLE transactions ADD COLUMN isAutoAlgPoste INTEGER NOT NULL DEFAULT 0")
        }
        if ("smsKey" !in existingCols) {
            db.execSQL("ALTER TABLE transactions ADD COLUMN smsKey TEXT NOT NULL DEFAULT ''")
        }
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `transactions_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `type` TEXT NOT NULL,
                `amount` REAL NOT NULL,
                `category` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                `dateMillis` INTEGER NOT NULL,
                `isSalaryCredit` INTEGER NOT NULL,
                `isPaidFromSavings` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO `transactions_new` (`id`, `type`, `amount`, `category`, `title`, `note`, `dateMillis`, `isSalaryCredit`, `isPaidFromSavings`)
            SELECT `id`, `type`, `amount`, `category`, `title`, `note`, `dateMillis`, `isSalaryCredit`, `isPaidFromSavings` FROM `transactions`
            """.trimIndent()
        )
        db.execSQL("DROP TABLE `transactions`")
        db.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        var hasColumn = false
        db.query("PRAGMA table_info(transactions)").use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (nameIdx >= 0 && cursor.getString(nameIdx) == "sourceSmsId") {
                    hasColumn = true
                    break
                }
            }
        }
        if (!hasColumn) {
            db.execSQL("ALTER TABLE transactions ADD COLUMN sourceSmsId TEXT NOT NULL DEFAULT ''")
        }
    }
}

@Database(
    entities = [TransactionEntity::class, DebtEntity::class, ArchivedAlgPosteSmsEntity::class],
    version = 7,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        private const val GUEST_DB_NAME = "vaultix_guest_database"
        private const val LEGACY_SHARED_DB_NAME = "salerypelse_database"

        @Volatile
        private var GUEST_INSTANCE: AppDatabase? = null

        @Volatile
        private var CLOUD_SESSION_INSTANCE: AppDatabase? = null

        /**
         * Persistent on-device Room database reserved strictly for Guest Mode.
         */
        fun getDatabase(context: Context): AppDatabase {
            return GUEST_INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    GUEST_DB_NAME
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .fallbackToDestructiveMigration(false)
                    .build()
                GUEST_INSTANCE = instance
                instance
            }
        }

        /**
         * Ephemeral in-RAM Room database used exclusively for Cloud-synced sessions so zero
         * cloud account records are persisted locally on disk.
         */
        fun getCloudSessionDatabase(context: Context): AppDatabase {
            return CLOUD_SESSION_INSTANCE ?: synchronized(this) {
                val instance = Room.inMemoryDatabaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java
                )
                    .fallbackToDestructiveMigration(false)
                    .build()
                CLOUD_SESSION_INSTANCE = instance
                instance
            }
        }

        fun deleteLegacySharedDatabaseIfPresent(context: Context) {
            runCatching {
                context.applicationContext.deleteDatabase(LEGACY_SHARED_DB_NAME)
            }
        }
    }
}
