package com.abdulhamid.installments.ui

import android.app.DatePickerDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.abdulhamid.installments.R
import com.abdulhamid.installments.data.Plan
import com.abdulhamid.installments.data.Store
import com.abdulhamid.installments.util.Fmt
import com.abdulhamid.installments.util.Reminders
import java.time.LocalDate

class AddPlanActivity : AppCompatActivity() {

    private lateinit var etName: EditText
    private lateinit var etTotal: EditText
    private lateinit var etMonthly: EditText
    private lateinit var etMonths: EditText
    private lateinit var tvFirstDue: TextView
    private lateinit var tvLead: TextView
    private lateinit var tvStripRight: TextView
    private lateinit var tvStripLeft: TextView

    private var firstDue: LocalDate = LocalDate.now().withDayOfMonth(1).plusMonths(1)
    private var leadDays: Int = 7
    private var monthsEdited = false
    private var writingMonths = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_plan)

        etName = findViewById(R.id.etName)
        etTotal = findViewById(R.id.etTotal)
        etMonthly = findViewById(R.id.etMonthly)
        etMonths = findViewById(R.id.etMonths)
        tvFirstDue = findViewById(R.id.tvFirstDue)
        tvLead = findViewById(R.id.tvLeadValue)
        tvStripRight = findViewById(R.id.tvStripRight)
        tvStripLeft = findViewById(R.id.tvStripLeft)

        leadDays = Store.leadDays(this)
        tvLead.text = Fmt.leadLabel(leadDays)

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.rowFirstDue).setOnClickListener { pickDate() }
        findViewById<View>(R.id.rowLead).setOnClickListener { pickLead() }
        findViewById<View>(R.id.btnSave).setOnClickListener { save() }

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (!monthsEdited) autoMonths()
                updateStrip()
            }
        }
        etTotal.addTextChangedListener(watcher)
        etMonthly.addTextChangedListener(watcher)
        etMonths.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (!writingMonths) monthsEdited = true
                updateStrip()
            }
        })

        updateStrip()
    }

    private fun autoMonths() {
        val total = Fmt.parse(etTotal.text.toString())
        val monthly = Fmt.parse(etMonthly.text.toString())
        if (total > 0.0 && monthly > 0.0) {
            val m = Math.round(total / monthly).toInt().coerceAtLeast(1)
            if (etMonths.text.toString() != m.toString()) {
                writingMonths = true
                etMonths.setText(m.toString())
                etMonths.setSelection(etMonths.text.length)
                writingMonths = false
            }
        }
    }

    private fun monthsValue(): Int = etMonths.text.toString().trim().toIntOrNull() ?: 0

    private fun updateStrip() {
        val monthly = Fmt.parse(etMonthly.text.toString())
        val months = monthsValue()
        tvStripRight.text = Fmt.amount(monthly) + " × " + Fmt.ar(months) + " شهر"
        tvStripLeft.text = if (months > 0)
            "آخر قسط " + Fmt.date(firstDue.plusMonths((months - 1).toLong()))
        else
            "آخر قسط —"
        tvFirstDue.text = Fmt.date(firstDue)
    }

    private fun pickDate() {
        DatePickerDialog(
            this,
            { _, y, m, d ->
                firstDue = LocalDate.of(y, m + 1, d)
                updateStrip()
            },
            firstDue.year, firstDue.monthValue - 1, firstDue.dayOfMonth
        ).show()
    }

    private fun pickLead() {
        val labels = arrayOf("يوم", "٣ أيام", "٧ أيام")
        val values = intArrayOf(1, 3, 7)
        var checked = 0
        for (i in values.indices) if (values[i] == leadDays) checked = i
        AlertDialog.Builder(this)
            .setTitle("تذكير قبل القسط")
            .setSingleChoiceItems(labels, checked) { d, which ->
                leadDays = values[which]
                tvLead.text = Fmt.leadLabel(leadDays)
                d.dismiss()
            }
            .show()
    }

    private fun save() {
        val name = etName.text.toString().trim()
        val total = Fmt.parse(etTotal.text.toString())
        val monthly = Fmt.parse(etMonthly.text.toString())
        val months = monthsValue()

        if (name.isEmpty()) {
            Toast.makeText(this, "اكتب اسم الحاجة", Toast.LENGTH_SHORT).show()
            return
        }
        if (total <= 0.0) {
            Toast.makeText(this, "اكتب المبلغ الإجمالي", Toast.LENGTH_SHORT).show()
            return
        }
        if (monthly <= 0.0) {
            Toast.makeText(this, "اكتب القسط الشهري", Toast.LENGTH_SHORT).show()
            return
        }
        if (months <= 0) {
            Toast.makeText(this, "عدد الشهور لازم يكون أكبر من صفر", Toast.LENGTH_SHORT).show()
            return
        }

        val plan = Plan(
            name = name,
            total = total,
            monthly = monthly,
            months = months,
            firstDue = firstDue,
            leadDays = leadDays
        )
        plan.rebuild()

        val plans = Store.load(this)
        plans.add(plan)
        Store.save(this, plans)
        Reminders.rescheduleAll(this)
        finish()
    }
}
