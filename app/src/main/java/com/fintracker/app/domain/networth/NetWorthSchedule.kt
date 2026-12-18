package com.fintracker.app.domain.networth

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Calendar rules for deposit schedules; date values are stored as yyyy-MM-dd. */
object NetWorthSchedule {
    private const val DATE_PATTERN = "yyyy-MM-dd"

    fun today(): String = formatDate(Calendar.getInstance())

    fun addMonths(startDate: String, months: Int): String {
        require(months >= 0) { "Tenure cannot be negative." }
        val start = parseDate(startDate)
        val originalDay = start.get(Calendar.DAY_OF_MONTH)
        start.set(Calendar.DAY_OF_MONTH, 1)
        start.add(Calendar.MONTH, months)
        start.set(Calendar.DAY_OF_MONTH, originalDay.coerceAtMost(start.getActualMaximum(Calendar.DAY_OF_MONTH)))
        return formatDate(start)
    }

    fun installmentCount(startDate: String, tenureMonths: Int, asOfDate: String = today()): Int {
        require(tenureMonths in 1..MAX_TENURE_MONTHS) { "Tenure must be between 1 and $MAX_TENURE_MONTHS months." }
        if (asOfDate < startDate) return 0
        var count = 1 // The opening installment is deposited on the start date.
        for (month in 1 until tenureMonths) {
            if (addMonths(startDate, month) > asOfDate) break
            count++
        }
        return count
    }

    fun displayDate(isoDate: String): String = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(parseDate(isoDate).time)

    fun isValidDate(isoDate: String): Boolean = runCatching { parseDate(isoDate) }.isSuccess

    fun parseDate(isoDate: String): Calendar {
        require(isoDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) { "Enter a valid start date." }
        val parser = SimpleDateFormat(DATE_PATTERN, Locale.US).apply {
            isLenient = false
            timeZone = Calendar.getInstance().timeZone
        }
        val date: Date = parser.parse(isoDate) ?: throw IllegalArgumentException("Enter a valid start date.")
        return Calendar.getInstance().apply {
            time = date
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    private fun formatDate(calendar: Calendar): String = SimpleDateFormat(DATE_PATTERN, Locale.US).apply {
        timeZone = calendar.timeZone
    }.format(calendar.time)

    const val MAX_TENURE_MONTHS = 600
}
