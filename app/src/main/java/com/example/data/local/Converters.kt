package com.example.data.local

import androidx.room.TypeConverter
import com.example.domain.model.AccountType
import com.example.domain.model.LoanStatus
import com.example.domain.model.LoanType
import com.example.domain.model.TransactionType

class Converters {
  @TypeConverter
  fun fromTransactionType(type: TransactionType): String = type.name

  @TypeConverter
  fun toTransactionType(value: String): TransactionType = try {
    TransactionType.valueOf(value)
  } catch (e: Exception) {
    TransactionType.EXPENSE
  }

  @TypeConverter
  fun fromAccountType(type: AccountType): String = type.name

  @TypeConverter
  fun toAccountType(value: String): AccountType = try {
    AccountType.valueOf(value)
  } catch (e: Exception) {
    AccountType.CASH
  }

  @TypeConverter
  fun fromLoanType(type: LoanType): String = type.name

  @TypeConverter
  fun toLoanType(value: String): LoanType = try {
    LoanType.valueOf(value)
  } catch (e: Exception) {
    LoanType.GIVEN
  }

  @TypeConverter
  fun fromLoanStatus(status: LoanStatus): String = status.name

  @TypeConverter
  fun toLoanStatus(value: String): LoanStatus = try {
    LoanStatus.valueOf(value)
  } catch (e: Exception) {
    LoanStatus.ACTIVE
  }

  @TypeConverter
  fun fromSyncStatus(status: com.example.domain.model.SyncStatus): String = status.name

  @TypeConverter
  fun toSyncStatus(value: String): com.example.domain.model.SyncStatus = try {
    com.example.domain.model.SyncStatus.valueOf(value)
  } catch (e: Exception) {
    com.example.domain.model.SyncStatus.LOCAL_ONLY
  }
}
