package com.pesaflow.data.models

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "contact_summaries",
    indices = [
        Index(value = ["phoneNumber"], unique = true),
        Index(value = ["name"])
    ]
)
data class ContactSummary(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val phoneNumber: String,
    val totalSent: Double = 0.0,
    val totalReceived: Double = 0.0,
    val transactionCount: Int = 0,
    val lastTransactionDate: Long? = null,
    val firstTransactionDate: Long? = null,
    val lastTransactionType: String? = null
)
