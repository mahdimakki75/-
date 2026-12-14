package com.example.util

import java.util.Calendar
import java.util.Locale

data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int,
)

data class GregorianDate(
    val year: Int,
    val month: Int,
    val day: Int,
) {
    fun toIsoDateString(): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun toStartOfDayMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(year, month - 1, day, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun plusDays(offset: Int): GregorianDate {
        val cal = Calendar.getInstance()
        cal.set(year, month - 1, day, 12, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_MONTH, offset)
        return GregorianDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
        )
    }
}

data class HabitCycleStatus(
    val totalDays: Int,
    val cycle: Int,
    val dayInCycle: Int,
)

object JalaliCalendar {

    val MONTH_NAMES = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
    )

    fun todayGregorian(): GregorianDate {
        val cal = Calendar.getInstance()
        return GregorianDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun todayIso(): String = todayGregorian().toIsoDateString()

    fun parseIsoDate(iso: String): GregorianDate? {
        val datePart = iso.take(10)
        val parts = datePart.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return GregorianDate(y, m, d)
    }

    fun j2g(jyInput: Int, jm: Int, jd: Int): GregorianDate {
        var jy = jyInput
        var gy = if (jy <= 979) 621 else 1600
        jy -= if (jy <= 979) 0 else 979
        var days = (365 * jy) +
            (jy / 33) * 8 +
            ((jy % 33 + 3) / 4) +
            78 + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
        gy += 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        gy += (days - 1) / 365
        if (days > 365) days = (days - 1) % 365
        var gd = days + 1
        val isLeap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
        val salA = intArrayOf(0, 31, if (isLeap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 0
        for (i in 1..12) {
            val v = salA[i]
            if (gd <= v) {
                gm = i
                break
            }
            gd -= v
        }
        return GregorianDate(gy, gm, gd)
    }

    fun g2j(gyInput: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        var gy = gyInput
        var jy = if (gy <= 1600) 0 else 979
        gy -= if (gy <= 1600) 621 else 1600
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = (365 * gy) +
            ((gy2 + 3) / 4) -
            ((gy2 + 99) / 100) +
            ((gy2 + 399) / 400) -
            80 + gd + gdm[gm - 1]
        jy += 33 * (days / 12053)
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        jy += (days - 1) / 365
        if (days > 365) days = (days - 1) % 365
        val jm = if (days < 186) 1 + (days / 31) else 7 + ((days - 186) / 30)
        val jd = 1 + if (days < 186) (days % 31) else ((days - 186) % 30)
        return JalaliDate(jy, jm, jd)
    }

    fun formatPersianDate(g: GregorianDate): String {
        val j = g2j(g.year, g.month, g.day)
        return "${j.day} ${MONTH_NAMES[j.month - 1]} ${j.year}"
    }

    fun formatPersianDateFromIso(iso: String): String {
        val g = parseIsoDate(iso) ?: todayGregorian()
        return formatPersianDate(g)
    }

    fun daysInJalaliMonth(month: Int): Int = when {
        month <= 6 -> 31
        month <= 11 -> 30
        else -> 29
    }

    fun diffDays(startIso: String, targetIso: String): Int? {
        val start = parseIsoDate(startIso) ?: return null
        val target = parseIsoDate(targetIso) ?: return null
        val startCal = Calendar.getInstance().apply {
            set(start.year, start.month - 1, start.day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val targetCal = Calendar.getInstance().apply {
            set(target.year, target.month - 1, target.day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMs = targetCal.timeInMillis - startCal.timeInMillis
        return kotlin.math.round(diffMs / 86_400_000.0).toInt()
    }

    fun getHabitStatus(startDateIso: String, targetDateIso: String): HabitCycleStatus? {
        val diff = diffDays(startDateIso, targetDateIso) ?: return null
        val totalDays = diff + 1
        if (totalDays < 1) return null
        val cycle = ((totalDays - 1) / 40) + 1
        val dayInCycle = ((totalDays - 1) % 40) + 1
        return HabitCycleStatus(totalDays = totalDays, cycle = cycle, dayInCycle = dayInCycle)
    }
}
