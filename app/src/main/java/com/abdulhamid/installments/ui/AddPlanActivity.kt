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
import com.google.android.material.button.MaterialButtonToggleGroup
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
    private lateinit var tvFreqValue: TextView
    private lateinit var segFreq: MaterialButtonToggleGroup

    private var firstDue: LocalDate = LocalDate.now().withDayOfMonth(1).plusMonths(1)
    private var leadDays: Int = 7
    private var freqMonths: Int = 1
    private var settingFreq = false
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
        tvFreqValue = findViewById(R.id.tvFreqValue)
        segFreq = findViewById(R.id.segFreq)

        leadDays = Store.leadDays(this)
        tvLead.text = Fmt.leadLabel(leadDays)

        segFreq.check(R.id.segFreq1)
        segFreq.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked && !settingFreq) {
                freqMonths = when (checkedId) {
                    R.id.segFreq1 -> 1
                    R.id.segFreq2 -> 2
                    R.id.segFreq3 -> 3
                    else -> 6
                }
                tvFreqValue.text = Fmt.cadence(freqMonths)
                updateStrip()
            }
        }
        findViewById<View>(R.id.btnOtherFreq).setOnClickListener { askOtherFreq() }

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
            val m = Math.ceil(total / monthly).toInt().coerceAtLeast(1)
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
        tvStripRight.text = Fmt.amount(monthly) + " · " + Fmt.cadence(freqMonths) + " × " + Fmt.ar(months) + " قسط"
        tvStripLeft.text = if (months > 0)
            "آخر قسط " + Fmt.date(firstDue.plusMonths(((months - 1).toLong()) * freqMonths))
        else
            "آخر قسط —"
        tvFirstDue.text = Fmt.date(firstDue)
    }

    private fun askOtherFreq() {
        val box = android.widget.FrameLayout(this)
        val edit = EditText(this)
        edit.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        edit.hint = "عدد الشهور"
        val pad = (20 * resources.displayMetrics.density).toInt()
        box.setPadding(pad, pad / 2, pad, pad / 2)
        box.addView(edit)
        AlertDialog.Builder(this)
            .setTitle("كل كام شهر؟")
            .setView(box)
            .setPositiveButton("حفظ") { _, _ ->
                val v = edit.text.toString().trim().toIntOrNull() ?: 0
                if (v >= 1 && v <= 60) {
                    freqMonths = v
                    settingFreq = true
                    segFreq.clearChecked()
                    settingFreq = false
                    tvFreqValue.text = Fmt.cadence(freqMonths)
                    updateStrip()
                }
            }
            .setNegativeButton("إلغاء", null)
            .show()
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
            freqMonths = freqMonths,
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
