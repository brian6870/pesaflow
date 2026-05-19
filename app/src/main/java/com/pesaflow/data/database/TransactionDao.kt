package com.pesaflow.data.database

import androidx.room.*
import com.pesaflow.data.models.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(transaction: Transaction): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(transactions: List<Transaction>): List<Long>

    @Update
    suspend fun update(transaction: Transaction)

    @Delete
    suspend fun delete(transaction: Transaction)

    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions ORDER BY date DESC LIMIT :limit")
    fun getRecentTransactions(limit: Int = 10): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): Transaction?

    @Query("SELECT * FROM transactions WHERE transactionCode = :code LIMIT 1")
    suspend fun getTransactionByCode(code: String): Transaction?

    @Query("SELECT * FROM transactions WHERE phoneNumber = :phoneNumber ORDER BY date DESC")
    fun getTransactionsByPhone(phoneNumber: String): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE name = :name ORDER BY date DESC")
    fun getTransactionsByName(name: String): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE transactionType = :type ORDER BY date DESC")
    fun getTransactionsByType(type: String): Flow<List<Transaction>>

    @Query("""SELECT * FROM transactions WHERE date BETWEEN :startDate AND :endDate ORDER BY date DESC""")
    fun getTransactionsByDateRange(startDate: Long, endDate: Long): Flow<List<Transaction>>

    @Query("""SELECT * FROM transactions WHERE name LIKE '%' || :query || '%' OR phoneNumber LIKE '%' || :query || '%' OR transactionCode LIKE '%' || :query || '%' OR businessName LIKE '%' || :query || '%' OR paybillTill LIKE '%' || :query || '%' ORDER BY date DESC""")
    fun searchTransactions(query: String): Flow<List<Transaction>>

    @Query("""SELECT * FROM transactions WHERE phoneNumber = :phoneNumber AND name LIKE '%' || :query || '%' ORDER BY date DESC""")
    fun searchTransactionsByContact(phoneNumber: String, query: String): Flow<List<Transaction>>

    @Query("SELECT COUNT(*) FROM transactions")
    fun getTransactionCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM transactions WHERE transactionCode = :code")
    suspend fun transactionExists(code: String): Int

    // All Money In: received + deposit + fuliza_disbursement + reversal
    @Query("""SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE transactionType IN ('received', 'deposit', 'fuliza_disbursement', 'reversal')""")
    fun getTotalReceived(): Flow<Double>

    // All Money Out (amount only): sent + paybill + till + buygoods + airtime + withdrawal + fuliza_repayment + investment
    @Query("""SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE transactionType IN ('sent', 'paybill', 'till', 'buygoods', 'airtime', 'withdrawal', 'fuliza_repayment', 'investment')""")
    fun getTotalSent(): Flow<Double>

    // Total fees (all transaction costs)
    @Query("""SELECT COALESCE(SUM(fee), 0) FROM transactions""")
    fun getTotalFees(): Flow<Double>

    // Money In by type and date range
    @Query("""SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE transactionType = :type AND date BETWEEN :startDate AND :endDate""")
    suspend fun getTotalByTypeAndDateRange(type: String, startDate: Long, endDate: Long): Double

    // Money Out (amount + fee) grouped by date range for ALL outgoing types
    @Query("""SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE transactionType IN ('sent', 'paybill', 'till', 'buygoods', 'airtime', 'withdrawal', 'fuliza_repayment', 'investment') AND date BETWEEN :startDate AND :endDate""")
    suspend fun getTotalOutAmountByDateRange(startDate: Long, endDate: Long): Double

    // Money In grouped by date range for ALL incoming types
    @Query("""SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE transactionType IN ('received', 'deposit', 'fuliza_disbursement', 'reversal') AND date BETWEEN :startDate AND :endDate""")
    suspend fun getTotalInAmountByDateRange(startDate: Long, endDate: Long): Double

    // Fees by date range
    @Query("""SELECT COALESCE(SUM(fee), 0) FROM transactions WHERE date BETWEEN :startDate AND :endDate""")
    suspend fun getTotalFeesByDateRange(startDate: Long, endDate: Long): Double

    @Query("""SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE transactionType IN ('sent', 'paybill', 'till', 'buygoods', 'airtime', 'withdrawal', 'fuliza_repayment', 'investment')""")
    fun getTotalExpenses(): Flow<Double>

    @Query("""SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE transactionType IN ('received', 'deposit', 'fuliza_disbursement', 'reversal')""")
    fun getTotalIncome(): Flow<Double>

    @Query("SELECT DISTINCT name FROM transactions ORDER BY name ASC")
    fun getAllContactNames(): Flow<List<String>>

    @Query("SELECT DISTINCT phoneNumber FROM transactions ORDER BY phoneNumber ASC")
    fun getAllPhoneNumbers(): Flow<List<String>>

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}
