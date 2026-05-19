package com.pesaflow.data.parser

import com.pesaflow.data.models.Transaction
import com.pesaflow.data.models.TransactionType
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SmsParser @Inject constructor() {

    fun isMpesaMessage(body: String): Boolean {
        val b = body.uppercase(Locale.ROOT)
        if (b.contains("M-PESA") || b.contains("MPESA")) return true
        if (b.contains("FULIZA M-PESA")) return true
        if (b.startsWith("CONFIRMED") && b.contains("KSH")) return true
        if (Regex("^[A-Z0-9]{9,12}\\s+Confirmed", RegexOption.IGNORE_CASE).containsMatchIn(body)) return true
        return false
    }

    fun isFailedMessage(body: String): Boolean {
        val b = body.uppercase(Locale.ROOT).trim()
        if (b.startsWith("FAILED")) return true
        if (b.contains("INSUFFICIENT FUNDS")) return true
        if (b.contains("UNABLE TO PROCESS")) return true
        if (b.contains("HAS NOT JOINED THE SERVICE")) return true
        if (b.contains("WRONG") && b.contains("TILL")) return true
        if (b.contains("WRONG") && b.contains("PAYBILL")) return true
        if (b.contains("YOU MUST BE ABLE TO PAY THE TRANSACTION FEE")) return true
        if (b.contains("TRANSACTION FAILED")) return true
        if (b.contains("M-PESA CANNOT COMPLETE")) return true
        return false
    }

    fun isBalanceCheckMessage(body: String): Boolean {
        val b = body.uppercase(Locale.ROOT).trim()
        // Detect: "Your balance was M-PESA Account Ksh 80.41"
        val hasBalance = b.contains("BALANCE WAS M-PESA ACCOUNT") ||
            b.contains("M-PESA BALANCE IS") ||
            b.contains("YOUR M-PESA BALANCE IS") ||
            b.contains("NEW M-PESA BALANCE IS")
        // If it has a transaction code like "ABC123DEF4 Confirmed", it's a real transaction
        val hasTxnCode = Regex("[A-Z0-9]{9,12}\\s+CONFIRMED").containsMatchIn(b)
        // "sdjhjsjsj confirmed" pattern: random junk + "confirmed" is a balance check
        val isJunkConfirmed = b.contains("CONFIRMED") && b.contains("BALANCE WAS") ||
            (b.contains("CONFIRMED") && !b.contains("KSH") && hasBalance)
        return (hasBalance && !hasTxnCode) || isJunkConfirmed
    }

    fun isMiniStatement(body: String): Boolean {
        val b = body.trim()
        return Regex("""^\[(\d{8});""").containsMatchIn(b)
    }

    fun isAirtimeMessage(body: String): Boolean {
        val b = body.uppercase(Locale.ROOT).trim()
        // "kkjksdk confirmed .You bought ksh 30.00 airtime"
        return b.contains("YOU BOUGHT") && b.contains("AIRTIME") ||
            b.contains("AIRTIME") && b.contains("PURCHASE") ||
            b.contains("AIRTIME TOP UP")
    }

    fun parseMiniStatement(body: String, fallbackTimestamp: Long): List<Transaction> {
        val transactions = mutableListOf<Transaction>()
        // Pattern: [20260514; ;Description; account_or_id;KshXX.XX]Completed
        val pattern = Regex("""\[(\d{8});[^;]*;([^;]*);([^;]*);Ksh([\d,]+\.\d{2})\](?:Completed)?""")
        val feePattern = Regex("""Transaction cost,?\s*Ksh\s*([\d,]+\.\d{2})""", RegexOption.IGNORE_CASE)
        val totalFee = feePattern.find(body)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0
        val entries = pattern.findAll(body).toList()
        val feePerEntry = if (entries.size > 1) totalFee / entries.size else totalFee

        pattern.findAll(body).forEach { match ->
            val dateStr = match.groupValues[1]
            val description = match.groupValues[2].trim()
            val account = match.groupValues[3].trim()
            val amount = match.groupValues[4].replace(",", "").toDoubleOrNull() ?: return@forEach

            val date = parseMiniStatementDate(dateStr, fallbackTimestamp)
            val type = classifyMiniStatementType(description, account)
            val code = "MINI_${dateStr}_${account.take(12)}_${amount.toLong()}_${transactions.size}"

            transactions.add(Transaction(
                transactionCode = code,
                name = description.ifEmpty { account }.ifEmpty { "Statement Entry" },
                phoneNumber = account.ifEmpty { "MINI:${description.take(20)}" },
                amount = amount,
                transactionType = type.label,
                date = date,
                balance = null,
                businessName = if (type == TransactionType.PAYBILL || type == TransactionType.TILL) description else null,
                paybillTill = if (type == TransactionType.PAYBILL) account else null,
                rawSms = match.value,
                createdAt = System.currentTimeMillis(),
                fee = feePerEntry
            ))
        }
        return transactions
    }

    private fun parseMiniStatementDate(dateStr: String, fallback: Long): Long {
        return try {
            SimpleDateFormat("yyyyMMdd", Locale.ROOT).parse(dateStr)?.time ?: fallback
        } catch (_: Exception) {
            fallback
        }
    }

    private fun classifyMiniStatementType(description: String, account: String): TransactionType {
        val d = description.uppercase(Locale.ROOT)
        if (d.contains("CUSTOMER PAYMENT") || d.contains("RECEIVED")) return TransactionType.MONEY_RECEIVED
        if (d.contains("PAY BILL") || d.contains("PAYBILL") || d.contains("DIRECT PAY")) return TransactionType.PAYBILL
        if (d.contains("TILL") || d.contains("BUY GOODS")) return TransactionType.TILL
        if (d.contains("WITHDRAW") || d.contains("CASH")) return TransactionType.WITHDRAWAL
        if (d.contains("AIRTIME") || d.contains("TOP UP")) return TransactionType.AIRTIME
        if (d.contains("FULIZA") || d.contains("OVERDRAW")) return TransactionType.FULIZA_REPAYMENT
        if (d.contains("LOAN") || d.contains("REPAYMENT")) return TransactionType.FULIZA_REPAYMENT
        if (d.contains("INVEST") || d.contains("UNIT TRUST") || d.contains("MMF")) return TransactionType.INVESTMENT
        if (account.matches(Regex("""^\d+$"""))) return TransactionType.PAYBILL
        return TransactionType.PAYBILL // Default for statement entries with account numbers
    }

    fun isFulizaNotification(body: String): Boolean {
        val b = body.uppercase(Locale.ROOT)
        return b.contains("FULIZA M-PESA AMOUNT IS") && !b.contains("CONFIRMED")
    }

    fun isWithdrawal(body: String): Boolean {
        val b = body.uppercase(Locale.ROOT).trim()
        return b.contains("GIVE KSH") && b.contains("CASH TO") ||
            b.contains("WITHDRAW") && b.contains("FROM") ||
            b.contains("CASH TO") && b.contains("OTC")
    }

    fun extractFee(body: String): Double {
        val feePattern = Regex("""Transaction cost,?\s*Ksh\s*([\d,]+\.\d{2})""", RegexOption.IGNORE_CASE)
        return feePattern.find(body)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0
    }

    fun parse(body: String, timestamp: Long): Transaction? {
        if (!isMpesaMessage(body)) return null
        if (isFailedMessage(body)) return null
        if (isBalanceCheckMessage(body)) return null
        if (isFulizaNotification(body)) return null
        val b = body.trim().replace(Regex("\\s+"), " ")

        val amount = extractAmount(b) ?: return null
        val code = extractCode(b, timestamp)
        val type = determineType(b)
        val name = extractName(b, type)
        val phone = extractUniqueId(b, type, name)
        val date = extractDate(b, timestamp)
        val balance = extractBalance(b)
        val businessName = if (type == TransactionType.PAYBILL || type == TransactionType.TILL) extractBusinessName(b, type) else null
        val paybillTill = if (type == TransactionType.PAYBILL || type == TransactionType.TILL) extractAccountNumber(b, type) else null
        val fee = extractFee(b)
        val isFuliza = isFulizaNotification(b)

        return Transaction(
            transactionCode = code, name = name, phoneNumber = phone,
            amount = amount, transactionType = type.label, date = date,
            balance = balance, businessName = businessName, paybillTill = paybillTill,
            rawSms = body, createdAt = System.currentTimeMillis(),
            fee = fee, isFulizaNotification = isFuliza
        )
    }

    private fun extractCode(b: String, timestamp: Long): String {
        // Try standard transaction code: ABC123DEF4
        val standard = Regex("\\b([A-Z0-9]{9,12})\\b").find(b)?.groupValues?.get(1)
        if (standard != null && !standard.matches(Regex("\\d{4,}"))) return standard
        return "TXN_${timestamp}"
    }

    private fun extractAmount(b: String): Double? {
        val u = b.uppercase(Locale.ROOT)
        // Match Ksh followed by amount: Ksh30.00, Ksh 30.00, Ksh1,000.00
        val m = Regex("""Ksh\s*([\d,]+\.\d{2})""", RegexOption.IGNORE_CASE).find(u)
            ?: Regex("""Ksh\s*([\d,]+\.\d{1,2})""", RegexOption.IGNORE_CASE).find(u)
            ?: return null
        return m.groupValues[1].replace(",", "").toDoubleOrNull()
    }

    private fun determineType(b: String): TransactionType {
        val u = b.uppercase(Locale.ROOT)
        // Airtime
        if (u.contains("YOU BOUGHT") && (u.contains("AIRTIME") || u.contains("BUNDLE"))) return TransactionType.AIRTIME
        if (u.contains("AIRTIME") && u.contains("PURCHASE")) return TransactionType.AIRTIME
        // Withdrawal
        if (u.contains("GIVE KSH") && u.contains("CASH TO")) return TransactionType.WITHDRAWAL
        if (u.contains("WITHDRAW") && u.contains("FROM")) return TransactionType.WITHDRAWAL
        // Fuliza
        if (u.contains("FULIZA M-PESA AMOUNT IS")) return TransactionType.FULIZA
        if (u.contains("FULIZA M-PESA") && u.contains("OUTSTANDING")) return TransactionType.FULIZA
        if (u.contains("HAS BEEN USED TO FULLY PAY YOUR OUTSTANDING FULIZA")) return TransactionType.FULIZA_REPAYMENT
        if (u.contains("HAS BEEN USED TO PARTIALLY PAY YOUR OUTSTANDING FULIZA")) return TransactionType.FULIZA_REPAYMENT
        // Payments
        if (u.contains("PAID TO")) return TransactionType.TILL
        if (u.contains("SENT TO") && u.contains("FOR ACCOUNT")) return TransactionType.PAYBILL
        if (u.contains("SENT TO") && u.contains("AIRTEL MONEY")) return TransactionType.PAYBILL
        if (u.contains("SENT TO") && u.contains("BUY GOODS")) return TransactionType.TILL
        if (u.contains("SENT TO")) return TransactionType.MONEY_SENT
        // Received
        if (u.contains("YOU HAVE RECEIVED") || (u.contains("RECEIVED") && u.contains("FROM"))) return TransactionType.MONEY_RECEIVED
        // Buy Goods
        if (u.contains("BUY GOODS") || u.contains("BUYGOODS")) return TransactionType.TILL
        // Investment / MMF
        if (u.contains("INVEST") || u.contains("MMF") || u.contains("UNIT TRUST")) return TransactionType.INVESTMENT
        // Catch-all: if amount detected but type unclear, classify by keywords
        if (u.contains("SEND") || u.contains("PAY")) return TransactionType.MONEY_SENT
        if (u.contains("RECEIVE") || u.contains("DEPOSIT")) return TransactionType.MONEY_RECEIVED
        return TransactionType.MONEY_SENT // Default outgoing
    }

    private fun extractName(b: String, type: TransactionType): String {
        if (type == TransactionType.AIRTIME) return "Airtime Purchase"
        if (type == TransactionType.FULIZA || type == TransactionType.FULIZA_REPAYMENT) return "Fuliza M-PESA"
        if (type == TransactionType.INVESTMENT) {
            val inv = Regex("""(?:Invest|Unit Trust)\s*(.+?)(?:\.| Ksh| on|$)""", RegexOption.IGNORE_CASE).find(b)
            return inv?.groupValues?.get(1)?.trim() ?: "Investment"
        }
        if (type == TransactionType.WITHDRAWAL) {
            val wPattern = Regex("""Give Ksh[\d,]+\.\d{2} cash to (.+?)(?:\.| OTC| on|$)""", RegexOption.IGNORE_CASE).find(b)
            if (wPattern != null) return wPattern.groupValues[1].trim()
            val wPattern2 = Regex("""Withdrawal Ksh[\d,]+\.\d{2} from (.+?)(?:\.| on|$)""", RegexOption.IGNORE_CASE).find(b)
            if (wPattern2 != null) return wPattern2.groupValues[1].trim()
            return "Agent Withdrawal"
        }

        if (type == TransactionType.MONEY_RECEIVED) {
            val withMasked = Regex("from\\s+(.+?)\\s+0[17]\\d{2}\\*{3}\\d{3}\\s+on", RegexOption.IGNORE_CASE).find(b)
            if (withMasked != null) return withMasked.groupValues[1].trim()
            val withFull = Regex("from\\s+(.+?)\\s+0[17]\\d{8}\\s+on", RegexOption.IGNORE_CASE).find(b)
            if (withFull != null) return withFull.groupValues[1].trim()
            val noPhone = Regex("from\\s+(.+?)\\s+on\\s+\\d", RegexOption.IGNORE_CASE).find(b)
            if (noPhone != null) return noPhone.groupValues[1].trim()
        }

        if (type == TransactionType.MONEY_SENT) {
            val withPhone = Regex("sent to\\s+(.+?)\\s+0[17]\\d{8}\\s+on", RegexOption.IGNORE_CASE).find(b)
            if (withPhone != null) return withPhone.groupValues[1].trim()
            val noPhone = Regex("sent to\\s+(.+?)\\s+on\\s+\\d", RegexOption.IGNORE_CASE).find(b)
            if (noPhone != null) return noPhone.groupValues[1].trim()
        }

        if (type == TransactionType.PAYBILL) {
            val pb = Regex("sent to\\s+(.+?)\\s+for account", RegexOption.IGNORE_CASE).find(b)
            if (pb != null) return pb.groupValues[1].trim()
            val airtel = Regex("sent to\\s+(AIRTEL MONEY)", RegexOption.IGNORE_CASE).find(b)
            if (airtel != null) {
                val acct = Regex("for account\\s+(\\d+)").find(b)
                if (acct != null) return "Airtel Money ${acct.groupValues[1]}"
                return "Airtel Money"
            }
        }

        if (type == TransactionType.TILL) {
            val till = Regex("paid to\\s+(.+?)\\.?\\s+on\\s+\\d", RegexOption.IGNORE_CASE).find(b)
            if (till != null) return till.groupValues[1].trim().removeSuffix(".")
        }

        // Last resort: try to extract any name-like pattern
        val anyName = Regex("(?:sent to|paid to|from|bought)\\s+(.+?)(?:\\s+on\\s+|\\s*\\.\\s*|\\s+for\\s+)", RegexOption.IGNORE_CASE).find(b)
        if (anyName != null) return anyName.groupValues[1].trim().take(30)

        return "M-PESA Transaction"
    }

    private fun extractUniqueId(b: String, type: TransactionType, name: String): String {
        val phone = Regex("\\b(0[17]\\d{8})\\b").find(b)
        if (phone != null) return phone.value
        val masked = Regex("\\b(0[17]\\d{2}\\*{3}\\d{3})\\b").find(b)
        if (masked != null) return masked.value

        if (type == TransactionType.PAYBILL) {
            val acct = Regex("for account\\s+(\\S+)").find(b)
            if (acct != null) return "PAYBILL:${acct.groupValues[1]}"
            val airtel = Regex("AIRTEL MONEY\\s+for account\\s+(\\d+)", RegexOption.IGNORE_CASE).find(b)
            if (airtel != null) return "AIRTEL:${airtel.groupValues[1]}"
            return "PAYBILL:$name"
        }

        if (type == TransactionType.TILL) return "TILL:$name"
        if (type == TransactionType.WITHDRAWAL) return "WITHDRAWAL:$name"
        if (type == TransactionType.AIRTIME) return "AIRTIME:$name"
        if (type == TransactionType.INVESTMENT) return "INVESTMENT:$name"

        if (type == TransactionType.MONEY_RECEIVED) {
            val numInName = Regex("\\b(\\d{4,})\\b").find(name)
            if (numInName != null) return "BIZ:${numInName.groupValues[1]}"
            return "ENTITY:$name"
        }

        if (type == TransactionType.MONEY_SENT) return "ENTITY:$name"
        if (type == TransactionType.FULIZA || type == TransactionType.FULIZA_REPAYMENT) return "FULIZA_MPESA"

        return "ID:${System.currentTimeMillis()}:${name.hashCode()}"
    }

    private fun extractDate(b: String, fallback: Long): Long {
        val dt = Regex("on\\s+(\\d{1,2}/\\d{1,2}/\\d{2,4})\\s+(?:at\\s+)?(\\d{1,2}:\\d{2}\\s*[APap][Mm])").find(b)
        if (dt != null) {
            val dateStr = dt.groupValues[1]
            val timeStr = dt.groupValues[2].trim()
            val formats = listOf("d/M/yy h:mm a", "d/M/yyyy h:mm a", "dd/MM/yy h:mm a", "dd/MM/yyyy h:mm a",
                                "d/M/yy HH:mm", "d/M/yyyy HH:mm", "dd/MM/yy HH:mm", "dd/MM/yyyy HH:mm")
            for (fmt in formats) {
                try { return SimpleDateFormat(fmt, Locale.ROOT).parse("$dateStr $timeStr")?.time ?: continue } catch (_: Exception) {}
            }
            val dateFormats = listOf("d/M/yy", "d/M/yyyy", "dd/MM/yy", "dd/MM/yyyy")
            for (fmt in dateFormats) {
                try { return SimpleDateFormat(fmt, Locale.ROOT).parse(dateStr)?.time ?: continue } catch (_: Exception) {}
            }
        }
        return fallback
    }

    private fun extractBalance(b: String): Double? {
        val m = Regex("(?:New\\s+)?M-PESA balance is Ksh\\s*([\\d,]+\\.?\\d{0,2})", RegexOption.IGNORE_CASE).find(b)
            ?: Regex("Your M-PESA balance is\\s*([\\d,]+\\.?\\d{0,2})", RegexOption.IGNORE_CASE).find(b)
            ?: Regex("balance was M-PESA Account Ksh\\s*([\\d,]+\\.?\\d{0,2})", RegexOption.IGNORE_CASE).find(b)
            ?: Regex("M-PESA Account Ksh\\s*([\\d,]+\\.?\\d{0,2})", RegexOption.IGNORE_CASE).find(b)
            ?: return null
        return m.groupValues[1].replace(",", "").toDoubleOrNull()
    }

    private fun extractBusinessName(b: String, type: TransactionType): String? {
        if (type == TransactionType.PAYBILL) {
            val m = Regex("sent to\\s+(.+?)\\s+for account", RegexOption.IGNORE_CASE).find(b)
            return m?.groupValues?.get(1)?.trim()
        }
        if (type == TransactionType.TILL) {
            val m = Regex("paid to\\s+(.+?)\\.?\\s+on\\s+\\d", RegexOption.IGNORE_CASE).find(b)
            return m?.groupValues?.get(1)?.trim()?.removeSuffix(".")
        }
        return null
    }

    private fun extractAccountNumber(b: String, type: TransactionType): String? {
        if (type == TransactionType.PAYBILL) {
            val m = Regex("for account\\s+(\\S+)").find(b)
            return m?.groupValues?.get(1)
        }
        return null
    }
}
