package com.example.util

import com.example.data.model.BarberCatalog
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DayOption(
    val dateIso: String,
    val shortDayLabel: String,
    val dateLabel: String
)

object DateTimeUtils {
    private val turkishLocale = Locale("tr", "TR")

    fun todayIso(): String {
        val cal = Calendar.getInstance()
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun currentMonthPrefix(): String {
        val cal = Calendar.getInstance()
        return SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
    }

    fun upcomingDays(count: Int = 7): List<DayOption> {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val weekdayFormat = SimpleDateFormat("EEE", turkishLocale)
        val dayMonthFormat = SimpleDateFormat("d MMM", turkishLocale)

        val result = mutableListOf<DayOption>()
        val cal = Calendar.getInstance()
        for (i in 0 until count) {
            val iso = isoFormat.format(cal.time)
            val shortLabel = when (i) {
                0 -> "Bugün"
                1 -> "Yarın"
                else -> weekdayFormat.format(cal.time)
                    .replace(".", "")
                    .replaceFirstChar { it.titlecase(turkishLocale) }
            }
            val dateLabel = dayMonthFormat.format(cal.time)
            result.add(DayOption(dateIso = iso, shortDayLabel = shortLabel, dateLabel = dateLabel))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return result
    }

    fun recentDays(pastDays: Int = 14, futureDays: Int = 7): List<DayOption> {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val weekdayFormat = SimpleDateFormat("EEE", turkishLocale)
        val dayMonthFormat = SimpleDateFormat("d MMM", turkishLocale)
        val today = todayIso()
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -pastDays) }
        val result = mutableListOf<DayOption>()
        for (i in -pastDays until futureDays) {
            val iso = isoFormat.format(cal.time)
            val shortLabel = when {
                iso == today -> "Bugün"
                i == -1 -> "Dün"
                i == 1 -> "Yarın"
                else -> weekdayFormat.format(cal.time)
                    .replace(".", "")
                    .replaceFirstChar { it.titlecase(turkishLocale) }
            }
            val dateLabel = dayMonthFormat.format(cal.time)
            result.add(DayOption(dateIso = iso, shortDayLabel = shortLabel, dateLabel = dateLabel))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return result
    }

    fun formatMonthYearLabel(monthPrefix: String): String {
        return try {
            val parsed = SimpleDateFormat("yyyy-MM", Locale.US).parse(monthPrefix) ?: return monthPrefix
            SimpleDateFormat("MMMM yyyy", turkishLocale)
                .format(parsed)
                .replaceFirstChar { it.titlecase(turkishLocale) }
        } catch (_: Exception) {
            monthPrefix
        }
    }

    fun slotStartEpochMillis(dateIso: String, timeSlot: String): Long {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            sdf.parse("$dateIso $timeSlot")?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    fun formatDisplayDay(dateIso: String): String {
        val today = todayIso()
        val calTomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrowIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calTomorrow.time)
        return when (dateIso) {
            today -> "Bugün"
            tomorrowIso -> "Yarın"
            else -> {
                try {
                    val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateIso)
                    if (parsed != null) {
                        SimpleDateFormat("EEE, d MMM", turkishLocale)
                            .format(parsed)
                            .replace(".", "")
                            .replaceFirstChar { it.titlecase(turkishLocale) }
                    } else {
                        dateIso
                    }
                } catch (_: Exception) {
                    dateIso
                }
            }
        }
    }

    fun formatReminderTime(startEpochMillis: Long, minutesBefore: Int): String {
        val trigger = Date(startEpochMillis - minutesBefore * 60_000L)
        return SimpleDateFormat("HH:mm", Locale.US).format(trigger)
    }

    fun isSlotPast(dateIso: String, timeSlot: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return slotStartEpochMillis(dateIso, timeSlot) <= nowMillis
    }

    fun isWithinOneHour(dateIso: String, timeSlot: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val diff = slotStartEpochMillis(dateIso, timeSlot) - nowMillis
        return diff in 1L until (60 * 60 * 1000L)
    }

    fun isWithinOneHour(startEpochMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val diff = startEpochMillis - nowMillis
        return diff < 60 * 60 * 1000L
    }

    private fun parseMinutesOfDay(hhmm: String, isEndTime: Boolean = false): Int? {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        val mins = h * 60 + m
        return if (isEndTime && mins <= 3 * 60) mins + 24 * 60 else mins
    }

    private fun weekdayShortTr(dateIso: String): String? {
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateIso) ?: return null
            val cal = Calendar.getInstance().apply { time = parsed }
            when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "Pzt"
                Calendar.TUESDAY -> "Sal"
                Calendar.WEDNESDAY -> "Çar"
                Calendar.THURSDAY -> "Per"
                Calendar.FRIDAY -> "Cum"
                Calendar.SATURDAY -> "Cmt"
                Calendar.SUNDAY -> "Paz"
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun isShopOpenOnDate(workingDays: String?, dateIso: String): Boolean {
        val clean = workingDays?.trim().orEmpty()
        if (clean.isEmpty()) return true
        return isStaffWorkingOnDate(clean, dateIso)
    }

    fun isSlotWithinShopHours(openTime: String?, closeTime: String?, timeSlot: String): Boolean {
        val openMins = parseMinutesOfDay(openTime ?: "09:00", isEndTime = false) ?: (9 * 60)
        val closeMins = parseMinutesOfDay(closeTime ?: "23:00", isEndTime = true) ?: (23 * 60)
        val slotMins = parseMinutesOfDay(timeSlot, isEndTime = false) ?: return false
        return slotMins in openMins..closeMins
    }

    fun formatShopHoursLabel(shopSettings: com.example.data.remote.ShopSettingsModel?): String {
        val open = shopSettings?.openTime?.takeIf { it.isNotBlank() } ?: "09:00"
        val close = shopSettings?.closeTime?.takeIf { it.isNotBlank() } ?: "23:00"
        val days = shopSettings?.workingDays?.takeIf { it.isNotBlank() } ?: "Her Gün"
        return "$days · $open - $close"
    }

    fun isStaffWorkingOnDate(workingHours: String, dateIso: String): Boolean {
        val schedule = workingHours.trim()
        if (schedule.isEmpty() || schedule.contains("Her Gün", ignoreCase = true)) return true
        val dayShort = weekdayShortTr(dateIso) ?: return true
        return when {
            schedule.contains("Pzt-Cmt", ignoreCase = true) -> dayShort != "Paz"
            schedule.contains("Hafta İçi", ignoreCase = true) -> dayShort != "Cmt" && dayShort != "Paz"
            else -> {
                val allDays = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
                val hasExplicitDays = allDays.any { schedule.contains(it, ignoreCase = true) }
                if (!hasExplicitDays) true else schedule.contains(dayShort, ignoreCase = true)
            }
        }
    }

    fun visibleSlotsForShop(openTime: String?, closeTime: String?): List<String> {
        val openMins = parseMinutesOfDay(openTime ?: "09:00", isEndTime = false) ?: (9 * 60)
        val closeMins = parseMinutesOfDay(closeTime ?: "23:00", isEndTime = true) ?: (23 * 60)
        val filtered = BarberCatalog.timeSlots.filter { slot ->
            val slotMins = parseMinutesOfDay(slot, isEndTime = false) ?: return@filter false
            slotMins in openMins..closeMins
        }
        return filtered.ifEmpty { BarberCatalog.timeSlots }
    }

    fun isSlotWithinStaffSchedule(workingHours: String, dateIso: String, timeSlot: String): Boolean {
        if (!isStaffWorkingOnDate(workingHours, dateIso)) return false
        val match = Regex("""(\d{2}:\d{2})\s*-\s*(\d{2}:\d{2})""").find(workingHours) ?: return true
        val startMins = parseMinutesOfDay(match.groupValues[1], isEndTime = false) ?: return true
        val endMins = parseMinutesOfDay(match.groupValues[2], isEndTime = true) ?: return true
        val slotMins = parseMinutesOfDay(timeSlot, isEndTime = false) ?: return true
        return slotMins in startMins..endMins
    }

    fun shiftMonth(monthPrefix: String, deltaMonths: Int): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
            val parsed = sdf.parse(monthPrefix) ?: Date()
            val cal = Calendar.getInstance().apply {
                time = parsed
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, deltaMonths)
            }
            sdf.format(cal.time)
        } catch (_: Exception) {
            currentMonthPrefix()
        }
    }

    fun shiftDay(dateIso: String, deltaDays: Int): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = sdf.parse(dateIso) ?: Date()
            val cal = Calendar.getInstance().apply {
                time = parsed
                add(Calendar.DAY_OF_YEAR, deltaDays)
            }
            sdf.format(cal.time)
        } catch (_: Exception) {
            todayIso()
        }
    }

    fun monthGridCells(monthPrefix: String): List<String?> {
        return try {
            val monthSdf = SimpleDateFormat("yyyy-MM", Locale.US)
            val daySdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = monthSdf.parse(monthPrefix) ?: return emptyList()
            val cal = Calendar.getInstance().apply {
                time = parsed
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
            // Monday = 0, Tuesday = 1, ..., Sunday = 6
            val leadingEmpty = (firstDayOfWeek + 5) % 7
            val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

            val cells = mutableListOf<String?>()
            repeat(leadingEmpty) { cells.add(null) }
            for (d in 1..maxDays) {
                cal.set(Calendar.DAY_OF_MONTH, d)
                cells.add(daySdf.format(cal.time))
            }
            while (cells.size % 7 != 0) {
                cells.add(null)
            }
            cells
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun formatShortDayHeader(dateIso: String): String {
        val today = todayIso()
        val yesterday = shiftDay(today, -1)
        val tomorrow = shiftDay(today, 1)
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateIso) ?: return dateIso
            val formatted = SimpleDateFormat("d MMMM EEEE", turkishLocale)
                .format(parsed)
                .replaceFirstChar { it.titlecase(turkishLocale) }
            when (dateIso) {
                today -> "Bugün · $formatted"
                yesterday -> "Dün · $formatted"
                tomorrow -> "Yarın · $formatted"
                else -> formatted
            }
        } catch (_: Exception) {
            dateIso
        }
    }
}
