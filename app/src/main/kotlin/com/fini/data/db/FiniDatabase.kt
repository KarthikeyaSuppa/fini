package com.fini.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fini.data.db.dao.*
import com.fini.data.db.entity.*
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        BudgetEntity::class,
        SmsLogEntity::class,
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        PasswordEntity::class,
        LendEntity::class,
        SavingsPotEntity::class,
        UserSubscriptionEntity::class,
    ],
    version = 7,
    exportSchema = true,
)
abstract class FiniDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun smsLogDao(): SmsLogDao
    abstract fun chatSessionDao(): ChatSessionDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun passwordDao(): PasswordDao
    abstract fun lendDao(): LendDao
    abstract fun savingsPotDao(): SavingsPotDao
    abstract fun userSubscriptionDao(): UserSubscriptionDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN color INTEGER")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS chat_sessions (
                        id TEXT NOT NULL PRIMARY KEY,
                        startedAt INTEGER NOT NULL,
                        endedAt INTEGER,
                        messageCount INTEGER NOT NULL DEFAULT 0,
                        title TEXT NOT NULL DEFAULT ''
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS chat_messages (
                        id TEXT NOT NULL PRIMARY KEY,
                        sessionId TEXT NOT NULL,
                        role TEXT NOT NULL,
                        text TEXT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        FOREIGN KEY(sessionId) REFERENCES chat_sessions(id) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_chat_messages_sessionId ON chat_messages(sessionId)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS idx_chat_messages_session")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_chat_messages_sessionId ON chat_messages(sessionId)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS passwords (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        username TEXT NOT NULL,
                        email TEXT NOT NULL,
                        password TEXT NOT NULL,
                        url TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        imagePaths TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS lend_records (
                        id TEXT NOT NULL PRIMARY KEY,
                        friendName TEXT NOT NULL,
                        description TEXT NOT NULL,
                        amount REAL NOT NULL,
                        date INTEGER NOT NULL,
                        reminderDate INTEGER,
                        isRepaid INTEGER NOT NULL DEFAULT 0,
                        repaidAmount REAL NOT NULL DEFAULT 0.0,
                        referenceId TEXT NOT NULL DEFAULT '',
                        notes TEXT NOT NULL DEFAULT ''
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_lend_records_friendName ON lend_records(friendName)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Transactions: dedup merge data + investment platform
                db.execSQL("ALTER TABLE transactions ADD COLUMN additionalSmsData TEXT")
                db.execSQL("ALTER TABLE transactions ADD COLUMN investmentPlatform TEXT NOT NULL DEFAULT ''")

                // Lend records: full lifecycle fields
                db.execSQL("ALTER TABLE lend_records ADD COLUMN isOnline INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE lend_records ADD COLUMN linkedTransactionId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE lend_records ADD COLUMN repaidTransactionId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE lend_records ADD COLUMN repaidDate INTEGER")
                db.execSQL("ALTER TABLE lend_records ADD COLUMN repaidOnline INTEGER NOT NULL DEFAULT 0")

                // Savings pots table
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS savings_pots (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        amount REAL NOT NULL,
                        note TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL,
                        status TEXT NOT NULL DEFAULT 'ACTIVE',
                        resolvedAt INTEGER
                    )
                """.trimIndent())

                // User-managed subscriptions
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS user_subscriptions (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        amount REAL NOT NULL,
                        category TEXT NOT NULL DEFAULT 'other',
                        billingCycle TEXT NOT NULL DEFAULT 'monthly',
                        nextDueDate INTEGER NOT NULL,
                        linkedTransactionId TEXT NOT NULL DEFAULT '',
                        colorHex TEXT NOT NULL DEFAULT '#607D8B'
                    )
                """.trimIndent())
            }
        }

        fun build(context: Context, passphrase: ByteArray): FiniDatabase {
            System.loadLibrary("sqlcipher")
            val factory = SupportOpenHelperFactory(passphrase)
            return Room.databaseBuilder(context, FiniDatabase::class.java, "fini.db")
                .openHelperFactory(factory)
                .addMigrations(
                    MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4,
                    MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7,
                )
                .build()
                .also { passphrase.fill(0) }
        }
    }
}
