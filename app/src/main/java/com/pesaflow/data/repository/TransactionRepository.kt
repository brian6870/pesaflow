package com.pesaflow.data.repository

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.Telephony
import com.pesaflow.data.database.AppDatabase
import com.pesaflow.data.models.ContactSummary
import com.pesaflow.data.models.Transaction
import com.pesaflow.data.models.TransactionType
import com.pesaflow.data.parser.SmsParser
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val smsParser: SmsParser
) {
    private val transactionDao = database.transactionDao()
    private val contactSummaryDao = database.contactSummaryDao()

    fun getAllTransactions(): Flow<List<Transaction>> = transactionDao.getAllTransactions()
    fun getRecentTransactions(limit: Int = 10): Flow<List<Transaction>> = transactionDao.getRecentTransactions(limit)
    suspend fun getTransactionById(id: Long): Transaction? = transactionDao.getTransactionById(id)
    fun getTransactionsByPhone(phoneNumber: String): Flow<List<Transaction>> = transactionDao.getTransactionsByPhone(phoneNumber)
    fun getTransactionsByType(type: String): Flow<List<Transaction>> = transactionDao.getTransactionsByType(type)
    fun getTransactionsByDateRange(startDate: Long, endDate: Long): Flow<List<Transaction>> = transactionDao.getTransactionsByDateRange(startDate, endDate)
    fun searchTransactions(query: String): Flow<List<Transaction>> = transactionDao.searchTransactions(query.trim())
    fun getTransactionCount(): Flow<Int> = transactionDao.getTransactionCount()
    fun getTotalReceived(): Flow<Double> = transactionDao.getTotalReceived()
    fun getTotalSent(): Flow<Double> = transactionDao.getTotalSent()
    fun getTotalFees(): Flow<Double> = transactionDao.getTotalFees()
    fun getAllContacts(): Flow<List<ContactSummary>> = contactSummaryDao.getAllContacts()
    fun searchContacts(query: String): Flow<List<ContactSummary>> = contactSummaryDao.searchContacts(query.trim())

    suspend fun getTotalInByDateRange(startDate: Long, endDate: Long): Double =
        transactionDao.getTotalInAmountByDateRange(startDate, endDate)

    suspend fun getTotalOutByDateRange(startDate: Long, endDate: Long): Double =
        transactionDao.getTotalOutAmountByDateRange(startDate, endDate)

    suspend fun getTotalFeesByDateRange(startDate: Long, endDate: Long): Double =
        transactionDao.getTotalFeesByDateRange(startDate, endDate)

    suspend fun syncSmsFromInbox(): Int = withContext(Dispatchers.IO) {
        var total = 0
        total += scanMpesaMessages("content://sms/inbox")
        total += scanMpesaMessages("content://sms/sent")
        if (total > 0) mergeDuplicateContacts()
        total
    }

    private fun normalizePhone(phone: String): String {
        if (phone.contains("*")) return phone
        if (phone.startsWith("0") && phone.length == 10) return "${phone.take(4)}***${phone.takeLast(3)}"
        return phone
    }

    private suspend fun scanMpesaMessages(uriStr: String): Int {
        val uri = Uri.parse(uriStr)
        val projection = arrayOf(Telephony.Sms._ID, Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.ADDRESS)
        val selection = "${Telephony.Sms.ADDRESS} = ?"
        val selectionArgs = arrayOf("MPESA")
        val cursor: Cursor? = try {
            context.contentResolver.query(uri, projection, selection, selectionArgs, "${Telephony.Sms.DATE} DESC")
        } catch (e: Exception) { null }

        cursor?.use { c ->
            val bodyIdx = c.getColumnIndexOrThrow(Telephony.Sms.BODY)
            val dateIdx = c.getColumnIndexOrThrow(Telephony.Sms.DATE)
            var inserted = 0
            var lastInsertedCode: String? = null

            while (c.moveToNext()) {
                val body = c.getString(bodyIdx) ?: continue
                val smsDate = c.getLong(dateIdx)

                if (smsParser.isFailedMessage(body)) continue
                if (smsParser.isBalanceCheckMessage(body)) continue

                if (smsParser.isMiniStatement(body)) {
                    val miniTxns = smsParser.parseMiniStatement(body, smsDate)
                    for (tx in miniTxns) {
                        if (transactionDao.transactionExists(tx.transactionCode) == 0) {
                            val np = normalizePhone(tx.phoneNumber)
                            val finalTx = tx.copy(phoneNumber = np)
                            val id = transactionDao.insert(finalTx)
                            if (id > 0) { updateContactSummary(finalTx); inserted++; lastInsertedCode = finalTx.transactionCode }
                        }
                    }
                    continue
                }

                if (smsParser.isFulizaNotification(body)) {
                    if (lastInsertedCode != null) {
                        val parentTx = transactionDao.getTransactionByCode(lastInsertedCode)
                        if (parentTx != null) {
                            val fulizaAmount = smsParser.extractFee(body)
                            transactionDao.update(parentTx.copy(isFulizaNotification = true, fee = parentTx.fee + fulizaAmount))
                        }
                    }
                    continue
                }

                val transaction = smsParser.parse(body, smsDate) ?: continue
                if (transactionDao.transactionExists(transaction.transactionCode) == 0) {
                    val np = normalizePhone(transaction.phoneNumber)
                    val tx = transaction.copy(phoneNumber = np)
                    val id = transactionDao.insert(tx)
                    if (id > 0) { updateContactSummary(tx); inserted++; lastInsertedCode = tx.transactionCode }
                } else {
                    lastInsertedCode = transaction.transactionCode
                }
            }
            return inserted
        }
        return 0
    }

    private suspend fun updateContactSummary(tx: Transaction) {
        var c = contactSummaryDao.getContactByPhone(tx.phoneNumber)
        val txType = TransactionType.fromLabel(tx.transactionType)
        val isOutgoing = txType in TransactionType.outgoingTypes
        val isIncoming = txType in TransactionType.incomingTypes
        val totalOutgoing = if (isOutgoing) tx.amount + tx.fee else 0.0
        val totalIncoming = if (isIncoming) tx.amount else 0.0

        if (c != null) {
            c = c.copy(
                name = if (tx.name.length > c.name.length) tx.name else c.name,
                totalSent = c.totalSent + totalOutgoing,
                totalReceived = c.totalReceived + totalIncoming,
                transactionCount = c.transactionCount + 1,
                lastTransactionDate = maxOf(tx.date, c.lastTransactionDate ?: 0L),
                firstTransactionDate = minOf(tx.date, c.firstTransactionDate ?: Long.MAX_VALUE),
                lastTransactionType = tx.transactionType
            )
            contactSummaryDao.upsert(c)
        } else {
            contactSummaryDao.upsert(ContactSummary(
                name = tx.name, phoneNumber = tx.phoneNumber,
                totalSent = totalOutgoing, totalReceived = totalIncoming,
                transactionCount = 1, lastTransactionDate = tx.date,
                firstTransactionDate = tx.date, lastTransactionType = tx.transactionType
            ))
        }
    }

    private suspend fun mergeDuplicateContacts() {
        val all = mutableListOf<ContactSummary>()
        contactSummaryDao.getAllContacts().collect { all.addAll(it); return@collect }
        all.groupBy { it.phoneNumber }.forEach { (_, list) ->
            if (list.size <= 1) return@forEach
            val best = list.maxByOrNull { it.name.length }!!
            val merged = best.copy(
                totalSent = list.sumOf { it.totalSent },
                totalReceived = list.sumOf { it.totalReceived },
                transactionCount = list.sumOf { it.transactionCount },
                lastTransactionDate = list.maxOfOrNull { it.lastTransactionDate ?: 0L },
                firstTransactionDate = list.minOfOrNull { it.firstTransactionDate ?: Long.MAX_VALUE }
            )
            list.forEach { contactSummaryDao.delete(it) }
            contactSummaryDao.upsert(merged)
        }
    }

    suspend fun deleteAllData() { transactionDao.deleteAll(); contactSummaryDao.deleteAll() }
}
