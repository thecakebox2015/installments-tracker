package com.abdulhamid.installments.data

import java.time.LocalDate
import java.util.UUID

data class Installment(
    var dueDate: LocalDate,
    var amount: Double,
    var paid: Double = 0.0,
    var paidDate: LocalDate? = null,
    var extra: Double = 0.0
) {
    val isPaid: Boolean get() = paid >= amount - 0.005
    val remaining: Double get() = if (amount - paid < 0.0) 0.0 else amount - paid
}

data class Plan(
    var id: String = UUID.randomUUID().toString(),
    var name: String = "",
    var total: Double = 0.0,
    var monthly: Double = 0.0,
    var months: Int = 0,
    var firstDue: LocalDate = LocalDate.now(),
    var freqMonths: Int = 1,
    var leadDays: Int = 7,
    var installments: MutableList<Installment> = mutableListOf()
) {
    val paidCount: Int get() = installments.count { it.isPaid }
    val remainingTotal: Double
        get() {
            var s = 0.0
            for (i in installments) s += i.remaining
            return s
        }
    val next: Installment? get() = installments.firstOrNull { !it.isPaid }
    val isDone: Boolean get() = installments.isNotEmpty() && installments.none { !it.isPaid }

    fun rebuild() {
        val old = installments
        val fresh = mutableListOf<Installment>()
        if (months <= 0) {
            installments = fresh
            return
        }
        for (i in 0 until months) {
            var due = monthly
            if (i == months - 1) {
                val rest = total - monthly * (months - 1)
                if (rest > 0.0) due = rest
            }
            val date = firstDue.plusMonths(i.toLong() * freqMonths)
            val previous = old.getOrNull(i)
            if (previous != null && previous.dueDate == date && previous.amount == due) {
                fresh.add(previous)
            } else {
                fresh.add(Installment(date, due))
            }
        }
        installments = fresh
    }
}
