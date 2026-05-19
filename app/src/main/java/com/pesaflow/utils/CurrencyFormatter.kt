package com.pesaflow.utils

import java.text.NumberFormat
import java.util.Locale

object CurrencyFormatter {

    private val formatter = NumberFormat.getNumberInstance(Locale.ROOT).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }

    fun format(amount: Double): String {
        return "KES ${formatter.format(amount)}"
    }

    fun formatCompact(amount: Double): String {
        return when {
            amount >= 1_000_000 -> "KES ${"%.1f".format(amount / 1_000_000)}M"
            amount >= 1_000 -> "KES ${"%.1f".format(amount / 1_000)}K"
            else -> format(amount)
        }
    }

    fun formatAmount(amount: Double): String {
        return formatter.format(amount)
    }

    fun parseCurrency(amountStr: String): Double? {
        return amountStr.replace(Regex("[^\\d.]"), "").toDoubleOrNull()
    }
}
