package com.pesaflow.utils

import java.text.SimpleDateFormat
import java.util.*

object DateUtils {

    private val displayDateFormat = SimpleDateFormat("dd MMM yyyy", Locale.ROOT)
    private val displayDateTimeFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ROOT)
    private val shortDateFormat = SimpleDateFormat("dd/MM/yy", Locale.ROOT)
    private val monthYearFormat = SimpleDateFormat("MMM yyyy", Locale.ROOT)
    private val dayMonthFormat = SimpleDateFormat("dd MMM", Locale.ROOT)
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale.ROOT)

    fun toDisplayDate(timestamp: Long): String {
        return displayDateFormat.format(Date(timestamp))
    }

    fun toDisplayDateTime(timestamp: Long): String {
        return displayDateTimeFormat.format(Date(timestamp))
    }

    fun toShortDate(timestamp: Long): String {
        return shortDateFormat.format(Date(timestamp))
    }

    fun toMonthYear(timestamp: Long): String {
        return monthYearFormat.format(Date(timestamp))
    }

    fun toDayMonth(timestamp: Long): String {
        return dayMonthFormat.format(Date(timestamp))
    }

    fun toTime(timestamp: Long): String {
        return timeFormat.format(Date(timestamp))
    }

    fun isToday(timestamp: Long): Boolean {
        val cal1 = Calendar.getInstance()
        val cal2 = Calendar.getInstance().apply { timeInMillis = timestamp }
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    fun isYesterday(timestamp: Long): Boolean {
        val cal1 = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val cal2 = Calendar.getInstance().apply { timeInMillis = timestamp }
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    fun getRelativeDisplay(timestamp: Long): String {
        return when {
            isToday(timestamp) -> "Today, ${toTime(timestamp)}"
            isYesterday(timestamp) -> "Yesterday, ${toTime(timestamp)}"
            else -> toDisplayDate(timestamp)
        }
    }

    fun getStartOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun getEndOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun getStartOfWeek(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun getStartOfMonth(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun getStartOfYear(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun getDateRangeMonths(months: Int): Pair<Long, Long> {
        val end = System.currentTimeMillis()
        val start = Calendar.getInstance().apply {
            add(Calendar.MONTH, -months)
        }.timeInMillis
        return start to end
    }
}
