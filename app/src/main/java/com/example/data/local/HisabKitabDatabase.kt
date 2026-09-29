package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.HisabKitabDao
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.AssetLiabilityEntity
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.PersonEntity
import com.example.data.local.entity.RecordSheetEntity
import com.example.data.local.entity.RecurringTransactionEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.SyncQueueEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.ZakatCalculationEntity
import com.example.domain.model.AccountType
import com.example.domain.model.SyncStatus
import com.example.domain.model.TransactionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

@Database(
  entities = [
    AccountEntity::class,
    TransactionEntity::class,
    RecordSheetEntity::class,
    PersonEntity::class,
    LoanEntity::class,
    BudgetEntity::class,
    SavingsGoalEntity::class,
    RecurringTransactionEntity::class,
    ZakatCalculationEntity::class,
    AssetLiabilityEntity::class,
    AttachmentEntity::class,
    SyncQueueEntity::class
  ],
  version = 3,
  exportSchema = false
)
@TypeConverters(Converters::class)
abstract class HisabKitabDatabase : RoomDatabase() {

  abstract fun dao(): HisabKitabDao

  companion object {
    @Volatile
    private var INSTANCE: HisabKitabDatabase? = null

    val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Create record_sheets table
        db.execSQL("""
          CREATE TABLE IF NOT EXISTS `record_sheets` (
            `id` TEXT NOT NULL PRIMARY KEY,
            `userId` TEXT NOT NULL,
            `name` TEXT NOT NULL,
            `description` TEXT NOT NULL,
            `iconName` TEXT NOT NULL,
            `colorHex` TEXT NOT NULL,
            `createdAt` INTEGER NOT NULL,
            `updatedAt` INTEGER NOT NULL,
            `isArchived` INTEGER NOT NULL,
            `isDeleted` INTEGER NOT NULL,
            `syncStatus` TEXT NOT NULL
          )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_record_sheets_userId` ON `record_sheets` (`userId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_record_sheets_isArchived` ON `record_sheets` (`isArchived`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_record_sheets_isDeleted` ON `record_sheets` (`isDeleted`)")

        // 2. Add sheetId to transactions table
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `sheetId` TEXT DEFAULT NULL")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_sheetId` ON `transactions` (`sheetId`)")
      }
    }

    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Accounts
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `lastModifiedMillis` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `syncStatus` TEXT NOT NULL DEFAULT 'LOCAL_ONLY'")
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_accounts_syncId` ON `accounts` (`syncId`)")
        db.execSQL("UPDATE `accounts` SET `syncId` = 'acc_' || `id` || '_' || `createdAt` WHERE `syncId` = ''")

        // 2. Transactions
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `syncStatus` TEXT NOT NULL DEFAULT 'LOCAL_ONLY'")
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `conflictReason` TEXT DEFAULT NULL")

        // 3. People
        db.execSQL("ALTER TABLE `people` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `people` ADD COLUMN `lastModifiedMillis` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `people` ADD COLUMN `syncStatus` TEXT NOT NULL DEFAULT 'LOCAL_ONLY'")
        db.execSQL("ALTER TABLE `people` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_people_syncId` ON `people` (`syncId`)")
        db.execSQL("UPDATE `people` SET `syncId` = 'person_' || `id` || '_' || `createdAt` WHERE `syncId` = ''")

        // 4. Loans
        db.execSQL("ALTER TABLE `loans` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `loans` ADD COLUMN `lastModifiedMillis` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `loans` ADD COLUMN `syncStatus` TEXT NOT NULL DEFAULT 'LOCAL_ONLY'")
        db.execSQL("ALTER TABLE `loans` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_loans_syncId` ON `loans` (`syncId`)")
        db.execSQL("UPDATE `loans` SET `syncId` = 'loan_' || `id` || '_' || `createdAt` WHERE `syncId` = ''")

        // 5. Budgets
        db.execSQL("ALTER TABLE `budgets` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `budgets` ADD COLUMN `lastModifiedMillis` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `budgets` ADD COLUMN `syncStatus` TEXT NOT NULL DEFAULT 'LOCAL_ONLY'")
        db.execSQL("ALTER TABLE `budgets` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_syncId` ON `budgets` (`syncId`)")
        db.execSQL("UPDATE `budgets` SET `syncId` = 'budget_' || `id` WHERE `syncId` = ''")

        // 6. Savings Goals
        db.execSQL("ALTER TABLE `savings_goals` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `savings_goals` ADD COLUMN `lastModifiedMillis` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `savings_goals` ADD COLUMN `syncStatus` TEXT NOT NULL DEFAULT 'LOCAL_ONLY'")
        db.execSQL("ALTER TABLE `savings_goals` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_savings_goals_syncId` ON `savings_goals` (`syncId`)")
        db.execSQL("UPDATE `savings_goals` SET `syncId` = 'goal_' || `id` WHERE `syncId` = ''")

        // 7. Recurring Transactions
        db.execSQL("ALTER TABLE `recurring_transactions` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `recurring_transactions` ADD COLUMN `lastModifiedMillis` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `recurring_transactions` ADD COLUMN `syncStatus` TEXT NOT NULL DEFAULT 'LOCAL_ONLY'")
        db.execSQL("ALTER TABLE `recurring_transactions` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_recurring_transactions_syncId` ON `recurring_transactions` (`syncId`)")
        db.execSQL("UPDATE `recurring_transactions` SET `syncId` = 'recurring_' || `id` WHERE `syncId` = ''")

        // 8. Zakat Calculations
        db.execSQL("ALTER TABLE `zakat_calculations` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `zakat_calculations` ADD COLUMN `lastModifiedMillis` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `zakat_calculations` ADD COLUMN `syncStatus` TEXT NOT NULL DEFAULT 'LOCAL_ONLY'")
        db.execSQL("ALTER TABLE `zakat_calculations` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_zakat_calculations_syncId` ON `zakat_calculations` (`syncId`)")
        db.execSQL("UPDATE `zakat_calculations` SET `syncId` = 'zakat_' || `id` WHERE `syncId` = ''")

        // 9. Assets & Liabilities
        db.execSQL("ALTER TABLE `assets_liabilities` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `assets_liabilities` ADD COLUMN `lastModifiedMillis` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `assets_liabilities` ADD COLUMN `syncStatus` TEXT NOT NULL DEFAULT 'LOCAL_ONLY'")
        db.execSQL("ALTER TABLE `assets_liabilities` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_assets_liabilities_syncId` ON `assets_liabilities` (`syncId`)")
        db.execSQL("UPDATE `assets_liabilities` SET `syncId` = 'asset_' || `id` WHERE `syncId` = ''")

        // 10. Attachments table
        db.execSQL("""
          CREATE TABLE IF NOT EXISTS `attachments` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `syncId` TEXT NOT NULL,
            `recordId` TEXT NOT NULL,
            `recordType` TEXT NOT NULL,
            `fileName` TEXT NOT NULL,
            `fileType` TEXT NOT NULL,
            `fileSize` INTEGER NOT NULL,
            `localPath` TEXT NOT NULL,
            `cloudPath` TEXT,
            `downloadUrl` TEXT,
            `syncStatus` TEXT NOT NULL,
            `createdAt` INTEGER NOT NULL,
            `updatedAt` INTEGER NOT NULL,
            `isDeleted` INTEGER NOT NULL
          )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_attachments_recordId` ON `attachments` (`recordId`)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_attachments_syncId` ON `attachments` (`syncId`)")

        // 11. Sync Queue table
        db.execSQL("""
          CREATE TABLE IF NOT EXISTS `sync_queue` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `entityType` TEXT NOT NULL,
            `entitySyncId` TEXT NOT NULL,
            `action` TEXT NOT NULL,
            `timestamp` INTEGER NOT NULL,
            `retryCount` INTEGER NOT NULL,
            `lastError` TEXT
          )
        """.trimIndent())
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_sync_queue_entityType_entitySyncId` ON `sync_queue` (`entityType`, `entitySyncId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_queue_timestamp` ON `sync_queue` (`timestamp`)")
      }
    }

    fun getDatabase(context: Context, scope: CoroutineScope): HisabKitabDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          HisabKitabDatabase::class.java,
          "hisabkitab_database.db"
        )
          .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
          .addCallback(DatabaseCallback(scope))
          .fallbackToDestructiveMigration()
          .build()
        INSTANCE = instance
        instance
      }
    }

    fun getInstance(context: Context): HisabKitabDatabase {
      return INSTANCE ?: getDatabase(context, CoroutineScope(Dispatchers.IO))
    }

    private class DatabaseCallback(
      private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
      override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        INSTANCE?.let { database ->
          scope.launch(Dispatchers.IO) {
            populateInitialData(database.dao())
          }
        }
      }

      private suspend fun populateInitialData(dao: HisabKitabDao) {
        // Create 3 starter accounts
        val cashAccId = dao.insertAccount(
          AccountEntity(
            name = "Cash in Hand",
            type = AccountType.CASH,
            openingBalancePaisa = 2500000L, // Rs. 25,000
            currentBalancePaisa = 2500000L,
            colorHex = "#0D654D",
            iconName = "payments",
            syncStatus = SyncStatus.LOCAL_ONLY
          )
        )

        val bankAccId = dao.insertAccount(
          AccountEntity(
            name = "HBL Current Account",
            type = AccountType.BANK,
            bankName = "Habib Bank Limited",
            accountNumber = "0142-88741203",
            openingBalancePaisa = 18500000L, // Rs. 185,000
            currentBalancePaisa = 18500000L,
            colorHex = "#2563EB",
            iconName = "account_balance",
            syncStatus = SyncStatus.LOCAL_ONLY
          )
        )

        val walletAccId = dao.insertAccount(
          AccountEntity(
            name = "EasyPaisa Wallet",
            type = AccountType.MOBILE_WALLET,
            bankName = "Telenor Microfinance Bank",
            accountNumber = "0300-1234567",
            openingBalancePaisa = 1200000L, // Rs. 12,000
            currentBalancePaisa = 1200000L,
            colorHex = "#059669",
            iconName = "wallet",
            syncStatus = SyncStatus.LOCAL_ONLY
          )
        )

        // Seed initial person for ledger
        val personId = dao.insertPerson(
          PersonEntity(
            name = "Tariq Mahmood (Colleague)",
            phone = "+92 300 9876543",
            receivablePaisa = 500000L, // Lent 5,000
            notes = "Short-term office assistance",
            syncStatus = SyncStatus.LOCAL_ONLY
          )
        )

        // Seed a sample transaction (Salary)
        dao.insertTransaction(
          TransactionEntity(
            id = UUID.randomUUID().toString(),
            type = TransactionType.INCOME,
            amountPaisa = 12000000L, // Rs. 120,000
            destinationAccountId = bankAccId,
            category = "Salary",
            description = "Monthly Company Salary Deposit",
            dateMillis = System.currentTimeMillis() - (3L * 24 * 3600 * 1000),
            syncStatus = SyncStatus.LOCAL_ONLY
          )
        )

        // Seed a sample grocery expense
        dao.insertTransaction(
          TransactionEntity(
            id = UUID.randomUUID().toString(),
            type = TransactionType.EXPENSE,
            amountPaisa = 850000L, // Rs. 8,500
            sourceAccountId = cashAccId,
            category = "Groceries",
            description = "Weekly household supplies & vegetables",
            dateMillis = System.currentTimeMillis() - (1L * 24 * 3600 * 1000),
            syncStatus = SyncStatus.LOCAL_ONLY
          )
        )

        // Seed budget
        dao.insertBudget(
          BudgetEntity(
            name = "Monthly Groceries",
            category = "Groceries",
            amountPaisa = 3500000L, // Rs. 35,000
            monthYear = "2026-09",
            alertThresholdPercent = 80,
            syncStatus = SyncStatus.LOCAL_ONLY
          )
        )

        // Seed savings goal
        dao.insertSavingsGoal(
          SavingsGoalEntity(
            title = "Emergency Fund",
            targetAmountPaisa = 30000000L, // Rs. 300,000
            currentSavedPaisa = 8500000L, // Rs. 85,000
            category = "Savings",
            syncStatus = SyncStatus.LOCAL_ONLY
          )
        )
      }
    }
  }
}
