package com.abdulhamid.installments.ui

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.abdulhamid.installments.R
import com.abdulhamid.installments.data.Store
import com.abdulhamid.installments.util.Fmt
import com.abdulhamid.installments.util.Reminders
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.materialswitch.MaterialSwitch

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        val seg = findViewById<MaterialButtonToggleGroup>(R.id.segLead)
        when (Store.leadDays(this)) {
            1 -> seg.check(R.id.segOne)
            3 -> seg.check(R.id.segThree)
            else -> seg.check(R.id.segSeven)
        }
        seg.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                val days = when (checkedId) {
                    R.id.segOne -> 1
                    R.id.segThree -> 3
                    else -> 7
                }
                Store.setLeadDays(this, days)
                applyLeadToAllPlans(days)
                Reminders.rescheduleAll(this)
            }
        }

        val sw = findViewById<MaterialSwitch>(R.id.switchDayOf)
        sw.isChecked = Store.dayOfOn(this)
        sw.setOnCheckedChangeListener { _, checked ->
            Store.setDayOfOn(this, checked)
            Reminders.rescheduleAll(this)
        }

        val tvTime = findViewById<TextView>(R.id.tvTime)
        tvTime.text = Fmt.time(Store.hour(this), Store.minute(this))
        findViewById<View>(R.id.rowTime).setOnClickListener {
            TimePickerDialog(
                this,
                { _, h, m ->
                    Store.setTime(this, h, m)
                    tvTime.text = Fmt.time(h, m)
                    Reminders.rescheduleAll(this)
                },
                Store.hour(this), Store.minute(this), false
            ).show()
        }

        findViewById<View>(R.id.rowClear).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("امسح كل البيانات")
                .setMessage("هتتمسح كل الخطط من التليفون. مفيش رجوع بعد كده.")
                .setPositiveButton("امسح") { _, _ ->
                    Store.clear(this)
                    Reminders.rescheduleAll(this)
                }
                .setNegativeButton("إلغاء", null)
                .show()
        }

        findViewById<TextView>(R.id.tvVersion).text = "أقساطي · النسخة ١.٠"
    }

    private fun applyLeadToAllPlans(days: Int) {
        val plans = Store.load(this)
        for (p in plans) p.leadDays = days
        Store.save(this, plans)
    }
}
