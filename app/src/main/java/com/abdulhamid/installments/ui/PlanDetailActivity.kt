package com.abdulhamid.installments.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.abdulhamid.installments.R
import com.abdulhamid.installments.data.Plan
import com.abdulhamid.installments.data.Store
import com.abdulhamid.installments.util.Fmt
import com.abdulhamid.installments.util.Reminders
import com.google.android.material.snackbar.Snackbar
import java.time.LocalDate

class PlanDetailActivity : AppCompatActivity() {

    private var planId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plan_detail)
        planId = intent.getStringExtra("planId") ?: ""

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnEdit).setOnClickListener { showEditMenu() }
        findViewById<View>(R.id.btnMarkPaid).setOnClickListener { markPaid() }
        findViewById<View>(R.id.btnDifferent).setOnClickListener {
            val plan = findPlan()
            if (plan != null) {
                val idx = plan.installments.indexOfFirst { !it.isPaid }
                if (idx >= 0) RecordPaymentSheet.newInstance(plan.id, idx).show(supportFragmentManager, "pay")
            }
        }
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    fun reload() {
        render()
    }

    private fun findPlan(): Plan? = Store.load(this).firstOrNull { it.id == planId }

    private fun savePlan(plan: Plan) {
        val plans = Store.load(this)
        for (i in plans.indices) {
            if (plans[i].id == plan.id) {
                plans[i] = plan
                break
            }
        }
        Store.save(this, plans)
        Reminders.rescheduleAll(this)
        render()
    }

    private fun render() {
        val plan = findPlan()
        if (plan == null) {
            finish()
            return
        }

        findViewById<TextView>(R.id.tvPlanName).text = plan.name
        findViewById<TextView>(R.id.tvPlanSub).text =
            "بدأت " + Fmt.date(plan.firstDue) + " · " + Fmt.count(plan.installments.size, "قسط واحد", "قسطين", "أقساط")
        findViewById<TextView>(R.id.tvBalance).text = Fmt.money(plan.remainingTotal)
        val remainingCount = plan.installments.count { !it.isPaid }
        findViewById<TextView>(R.id.tvInstallmentsMeta).text =
            Fmt.ar(remainingCount) + " أقساط × " + Fmt.amount(plan.monthly) + " · " + Fmt.cadence(plan.freqMonths)
        findViewById<TextView>(R.id.tvPaidOf).text =
            Fmt.ar(plan.paidCount) + " من " + Fmt.ar(plan.installments.size) + " مدفوع"

        val next = plan.next
        val cardNext = findViewById<View>(R.id.cardNext)
        val cardDone = findViewById<View>(R.id.cardDone)
        if (next == null) {
            cardNext.visibility = View.GONE
            cardDone.visibility = View.VISIBLE
        } else {
            cardNext.visibility = View.VISIBLE
            cardDone.visibility = View.GONE
            findViewById<TextView>(R.id.tvNextLabel).text = "القسط الجاي · " + Fmt.left(Fmt.daysUntil(next.dueDate))
            findViewById<TextView>(R.id.tvNextDate).text = Fmt.date(next.dueDate)
            findViewById<TextView>(R.id.tvNextAmount).text = Fmt.amount(next.remaining)
        }

        val unpaid = plan.installments.count { !it.isPaid }
        findViewById<TextView>(R.id.tvListMeta).text =
            Fmt.ar(unpaid) + " فاضل · " + Fmt.ar(plan.paidCount) + " مدفوع"

        val container = findViewById<LinearLayout>(R.id.installmentsContainer)
        container.removeAllViews()
        val inflater = LayoutInflater.from(this)

        for (inst in plan.installments) {
            if (inst.isPaid) continue
            container.addView(rowView(inflater, container, plan, inst))
            container.addView(divider())
        }

        val paid = plan.installments.filter { it.isPaid }.sortedByDescending { it.dueDate }
        if (paid.isNotEmpty()) {
            val header = TextView(this)
            header.text = "مدفوع"
            header.textSize = 12f
            header.setTextColor(ContextCompat.getColor(this, R.color.text2))
            header.setPadding(0, dp(10), dp(16), dp(10))
            header.setBackgroundColor(ContextCompat.getColor(this, R.color.bg))
            header.gravity = android.view.Gravity.END or android.view.Gravity.CENTER_VERTICAL
            header.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            container.addView(header)

            for ((i, inst) in paid.withIndex()) {
                container.addView(rowView(inflater, container, plan, inst))
                if (i < paid.size - 1) container.addView(divider())
            }
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun divider(): View {
        val v = View(this)
        v.setBackgroundColor(ContextCompat.getColor(this, R.color.divider))
        v.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
        return v
    }

    private fun rowView(inflater: LayoutInflater, parent: LinearLayout, plan: Plan, inst: com.abdulhamid.installments.data.Installment): View {
        val row = inflater.inflate(R.layout.item_installment, parent, false)
        val icon = row.findViewById<ImageView>(R.id.ivState)
        val date = row.findViewById<TextView>(R.id.tvDate)
        val amount = row.findViewById<TextView>(R.id.tvAmount)
        val fine = row.findViewById<TextView>(R.id.tvFine)

        if (inst.isPaid) {
            icon.setImageResource(R.drawable.ic_check_circle)
            date.setTextColor(ContextCompat.getColor(this, R.color.text2))
            amount.text = Fmt.amount(inst.amount)
        } else {
            icon.setImageResource(R.drawable.ic_circle_outline)
            date.setTextColor(ContextCompat.getColor(this, R.color.green))
            amount.text = if (inst.paid > 0.0) "باقي " + Fmt.amount(inst.remaining) else Fmt.amount(inst.amount)
            row.setOnClickListener {
                val idx = plan.installments.indexOf(inst)
                if (idx >= 0) RecordPaymentSheet.newInstance(plan.id, idx).show(supportFragmentManager, "pay")
            }
        }
        date.text = Fmt.date(inst.dueDate)

        if (inst.extra > 0.0) {
            fine.visibility = View.VISIBLE
            fine.text = "مصروف " + Fmt.amount(inst.extra)
        } else {
            fine.visibility = View.GONE
        }
        return row
    }

    private fun markPaid() {
        val plan = findPlan() ?: return
        val idx = plan.installments.indexOfFirst { !it.isPaid }
        if (idx < 0) return
        val inst = plan.installments[idx]
        val oldPaid = inst.paid
        val oldDate = inst.paidDate
        inst.paid = inst.amount
        inst.paidDate = LocalDate.now()
        savePlan(plan)

        Snackbar.make(findViewById(android.R.id.content), "تم تعليم القسط كمدفوع", Snackbar.LENGTH_LONG)
            .setAction("تراجع") {
                val p = findPlan() ?: return@setAction
                val i = p.installments.getOrNull(idx) ?: return@setAction
                i.paid = oldPaid
                i.paidDate = oldDate
                savePlan(p)
            }.show()
    }

    private fun showEditMenu() {
        val items = arrayOf("تغيير الاسم", "تغيير التذكير", "امسح الخطة")
        AlertDialog.Builder(this)
            .setItems(items) { _, which ->
                when (which) {
                    0 -> renamePlan()
                    1 -> changeLead()
                    2 -> deletePlan()
                }
            }
            .show()
    }

    private fun renamePlan() {
        val plan = findPlan() ?: return
        val box = FrameLayout(this)
        val edit = EditText(this)
        edit.setText(plan.name)
        edit.setSingleLine(true)
        val pad = dp(20)
        box.setPadding(pad, dp(8), pad, dp(8))
        box.addView(edit)
        AlertDialog.Builder(this)
            .setTitle("اسم الخطة")
            .setView(box)
            .setPositiveButton("حفظ") { _, _ ->
                val v = edit.text.toString().trim()
                if (v.isNotEmpty()) {
                    plan.name = v
                    savePlan(plan)
                }
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun changeLead() {
        val plan = findPlan() ?: return
        val labels = arrayOf("يوم", "٣ أيام", "٧ أيام")
        val values = intArrayOf(1, 3, 7)
        var checked = 2
        for (i in values.indices) if (values[i] == plan.leadDays) checked = i
        AlertDialog.Builder(this)
            .setTitle("تذكير قبل القسط")
            .setSingleChoiceItems(labels, checked) { d, which ->
                plan.leadDays = values[which]
                savePlan(plan)
                d.dismiss()
            }
            .show()
    }

    private fun deletePlan() {
        val plan = findPlan() ?: return
        AlertDialog.Builder(this)
            .setTitle("امسح الخطة")
            .setMessage("هتتمسح " + plan.name + " وكل أقساطها من التليفون.")
            .setPositiveButton("امسح") { _, _ ->
                val plans = Store.load(this)
                plans.removeAll { it.id == plan.id }
                Store.save(this, plans)
                Reminders.rescheduleAll(this)
                finish()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }
}
