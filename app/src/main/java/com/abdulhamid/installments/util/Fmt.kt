package com.abdulhamid.installments.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

object Fmt {
    val months = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    fun ar(value: Int): String = arDigits(value.toString())

    fun arDigits(s: String): String {
        val sb = StringBuilder()
        for (c in s) {
            if (c in '0'..'9') sb.append(('٠'.code + (c - '0')).toChar()) else sb.append(c)
        }
        return sb.toString()
    }

    fun money(v: Double): String {
        val df = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))
        return df.format(v)
    }

    fun amount(v: Double): String = money(v) + " ج.م"

    fun date(d: LocalDate): String = ar(d.dayOfMonth) + " " + months[d.monthValue - 1] + " " + ar(d.year)

    fun monthName(m: Int): String = months[m - 1]

    fun daysUntil(d: LocalDate): Long = ChronoUnit.DAYS.between(LocalDate.now(), d)

    fun left(days: Long): String = when {
        days < 0 -> "متأخر " + ar((-days).toInt()) + " أيام"
        days == 0L -> "النهاردة"
        days == 1L -> "فاضل يوم"
        days == 2L -> "فاضل يومين"
        days <= 10 -> "فاضل " + ar(days.toInt()) + " أيام"
        else -> "فاضل " + ar(days.toInt()) + " يوم"
    }

    fun count(n: Int, one: String, two: String, many: String): String = when (n) {
        1 -> one
        2 -> two
        else -> ar(n) + " " + many
    }

    fun cadence(freq: Int): String = when (freq) {
        1 -> "كل شهر"
        2 -> "كل شهرين"
        else -> "كل " + ar(freq) + " شهور"
    }

    fun leadLabel(days: Int): String = when (days) {
        1 -> "يوم"
        2 -> "يومين"
        else -> ar(days) + " أيام"
    }

    fun time(h: Int, m: Int): String {
        val suffix = if (h < 12) "صباحًا" else "مساءً"
        val hh = if (h % 12 == 0) 12 else h % 12
        val mm = if (m < 10) "0" + m else "" + m
        return ar(hh) + ":" + arDigits(mm) + " " + suffix
    }

    fun parse(s: String): Double {
        val cleaned = s.replace(",", "").replace(" ", "").trim()
        return cleaned.toDoubleOrNull() ?: 0.0
    }
}
