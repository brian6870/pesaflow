package com.pesaflow.data.models

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["transactionCode"], unique = true),
        Index(value = ["phoneNumber"]),
        Index(value = ["name"]),
        Index(value = ["date"]),
        Index(value = ["transactionType"])
    ]
)
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val transactionCode: String,
    val name: String,
    val phoneNumber: String,
    val amount: Double,
    val transactionType: String,
    val date: Long,
    val balance: Double?,
    val businessName: String?,
    val paybillTill: String?,
    val rawSms: String,
    val createdAt: Long = System.currentTimeMillis(),
    val fee: Double = 0.0,
    val fulizaParentCode: String? = null,
    val isFulizaNotification: Boolean = false
)

enum class TransactionType(val label: String, val displayName: String) {
    MONEY_SENT("sent", "Money Sent"),
    MONEY_RECEIVED("received", "Money Received"),
    PAYBILL("paybill", "Paybill Payment"),
    TILL("till", "Till Payment"),
    BUYGOODS("buygoods", "Buy Goods"),
    AIRTIME("airtime", "Airtime Purchase"),
    WITHDRAWAL("withdrawal", "Withdrawal"),
    DEPOSIT("deposit", "Deposit"),
    FULIZA("fuliza", "Fuliza"),
    FULIZA_REPAYMENT("fuliza_repayment", "Fuliza Repayment"),
    FULIZA_DISBURSEMENT("fuliza_disbursement", "Fuliza Disbursement"),
    INVESTMENT("investment", "Investment"),
    REVERSAL("reversal", "Reversal");

    companion object {
        fun fromLabel(label: String): TransactionType =
            entries.find { it.label == label } ?: MONEY_SENT

        // Types where money LEAVES the account
        val outgoingTypes: Set<TransactionType> = setOf(
            MONEY_SENT, PAYBILL, TILL, BUYGOODS, AIRTIME, WITHDRAWAL, FULIZA_REPAYMENT, INVESTMENT
        )

        // Types where money ENTERS the account
        val incomingTypes: Set<TransactionType> = setOf(
            MONEY_RECEIVED, DEPOSIT, FULIZA_DISBURSEMENT, REVERSAL
        )
    }
}
