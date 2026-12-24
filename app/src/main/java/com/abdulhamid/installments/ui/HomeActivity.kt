package com.abdulhamid.installments.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.abdulhamid.installments.R
import com.abdulhamid.installments.data.Installment
import com.abdulhamid.installments.data.Plan
import com.abdulhamid.installments.data.Store
import com.abdulhamid.installments.util.Fmt
import com.abdulhamid.installments.util.Reminders
import java.time.LocalDate

class HomeActivity : AppCompatActivity() {

    private class Row(val plan: Plan, val inst: Installment)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        findViewById<ImageButton>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.btnAdd).setOnClickListener {
            startActivity(Intent(this, AddPlanActivity::class.java))
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 10)
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            render()
        } catch (e: Throwable) {
            // never let a data problem take the app down on launch
        }
        try {
            Reminders.rescheduleAll(this)
        } catch (e: Throwable) {
        }
    }

    private fun render() {
        val plans = Store.load(this)
        val today = LocalDate.now()

        val unpaid = mutableListOf<Row>()
        for (p in plans) {
            for (i in p.installments) {
                if (!i.isPaid) unpaid.add(Row(p, i))
            }
        }

        val thisMonth = unpaid.filter { it.inst.dueDate.year == today.year && it.inst.dueDate.monthValue == today.monthValue }
        val target: List<Row> = if (thisMonth.isNotEmpty()) thisMonth else unpaid.sortedBy { it.inst.dueDate }.take(1)

        val monthValue = if (target.isNotEmpty()) target[0].inst.dueDate.monthValue else today.monthValue
        findViewById<TextView>(R.id.tvMonthLabel).text = "المطلوب منك في " + Fmt.monthName(monthValue)

        var sum = 0.0
        for (r in target) sum += r.inst.remaining
        findViewById<TextView>(R.id.tvMonthAmount).text = Fmt.money(sum)

        if (target.isEmpty()) {
            findViewById<TextView>(R.id.tvMonthMeta).text = "مفيش أقساط مستحقة"
        } else {
            val nearest = target.minOf { it.inst.dueDate }
            val countText = Fmt.count(target.size, "قسط واحد", "قسطين", "أقساط")
            findViewById<TextView>(R.id.tvMonthMeta).text =
                countText + " · أقربها " + Fmt.date(nearest) + " · " + Fmt.left(Fmt.daysUntil(nearest))
        }

        var total = 0.0
        for (p in plans) total += p.remainingTotal
        findViewById<TextView>(R.id.tvTotalRemaining).text = Fmt.amount(total)
        findViewById<TextView>(R.id.tvPlanCount).text = Fmt.count(plans.size, "خطة واحدة", "خطتين", "خطط")

        val container = findViewById<LinearLayout>(R.id.plansContainer)
        container.removeAllViews()
        findViewById<View>(R.id.tvEmpty).visibility = if (plans.isEmpty()) View.VISIBLE else View.GONE

        val inflater = LayoutInflater.from(this)
        for (p in plans) {
            val card = inflater.inflate(R.layout.item_plan_card, container, false)
            card.findViewById<TextView>(R.id.tvName).text = p.name

            val chip = card.findViewById<TextView>(R.id.tvChip)
            val next = p.next
            if (next == null) {
                chip.text = "خلصت"
                chip.setBackgroundResource(R.drawable.bg_chip_green)
                chip.setTextColor(ContextCompat.getColor(this, R.color.green))
            } else {
                chip.text = Fmt.date(next.dueDate)
                chip.setBackgroundResource(R.drawable.bg_chip_gray)
                chip.setTextColor(ContextCompat.getColor(this, R.color.text2))
            }

            card.findViewById<TextView>(R.id.tvMonthly).text = Fmt.amount(p.monthly) + " في الشهر"
            val leftCount = p.installments.count { !it.isPaid }
            card.findViewById<TextView>(R.id.tvRemaining).text = "فاضل " + Fmt.ar(leftCount) + " أقساط"

            val fill = card.findViewById<View>(R.id.progressFill)
            val space = card.findViewById<View>(R.id.progressSpace)
            val paid = p.paidCount
            val totalN = if (p.installments.isEmpty()) 1 else p.installments.size
            (fill.layoutParams as LinearLayout.LayoutParams).weight = paid.toFloat()
            (space.layoutParams as LinearLayout.LayoutParams).weight = (totalN - paid).toFloat()
            fill.requestLayout()
            space.requestLayout()

            card.setOnClickListener {
                val i = Intent(this, PlanDetailActivity::class.java)
                i.putExtra("planId", p.id)
                startActivity(i)
            }
            container.addView(card)
        }
    }
}
