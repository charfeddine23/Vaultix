package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // Transactions
    @Query("SELECT * FROM transactions ORDER BY dateMillis DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long): Int

    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()

    // Debts
    @Query("SELECT * FROM debts ORDER BY dueDateMillis ASC")
    fun getAllDebts(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts WHERE isPaid = 0 AND autoPayOnDueDate = 1")
    suspend fun getPendingAutoPayDebts(): List<DebtEntity>

    @Query("SELECT * FROM debts WHERE id = :id LIMIT 1")
    suspend fun getDebtById(id: Long): DebtEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebt(debt: DebtEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebts(debts: List<DebtEntity>)

    @Update
    suspend fun updateDebt(debt: DebtEntity)

    @Delete
    suspend fun deleteDebt(debt: DebtEntity)

    @Query("DELETE FROM debts WHERE isPaid = 1")
    suspend fun clearSettledDebts(): Int

    @Query("DELETE FROM debts")
    suspend fun clearAllDebts()

    // Backup queries
    @Query("SELECT * FROM transactions ORDER BY id ASC")
    suspend fun getAllTransactionsList(): List<TransactionEntity>

    @Query("SELECT sourceSmsId FROM transactions WHERE sourceSmsId != ''")
    suspend fun getAllSourceSmsIds(): List<String>

    @Query("SELECT * FROM debts ORDER BY id ASC")
    suspend fun getAllDebtsList(): List<DebtEntity>

    // Permanent Non-Deletable ALG Poste SMS Archive (Append-Only & Study Re-Evaluation)
    @Query("SELECT * FROM archived_alg_post_sms ORDER BY receivedAtMillis DESC")
    fun getAllArchivedAlgPosteSms(): Flow<List<ArchivedAlgPosteSmsEntity>>

    @Query("SELECT * FROM archived_alg_post_sms ORDER BY receivedAtMillis ASC")
    suspend fun getAllArchivedAlgPosteSmsList(): List<ArchivedAlgPosteSmsEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertArchivedSmsIfMissing(items: List<ArchivedAlgPosteSmsEntity>)

    @Update
    suspend fun updateArchivedSmsAnalysis(items: List<ArchivedAlgPosteSmsEntity>)

    @Query("DELETE FROM archived_alg_post_sms")
    suspend fun clearAllArchivedAlgPosteSms()
}
