package com.abdulhamid.installments.ui

import android.app.DatePickerDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import com.abdulhamid.installments.R
import com.abdulhamid.installments.data.Plan
import com.abdulhamid.installments.data.Store
import com.abdulhamid.installments.util.Fmt
import com.abdulhamid.installments.util.Reminders
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class RecordPaymentSheet : BottomSheetDialogFragment() {

    private var planId: String = ""
    private var index: Int = 0
    private var payDate: LocalDate = LocalDate.now()

    override fun getTheme(): Int = R.style.SheetTheme

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        inflater.inflate(R.layout.sheet_record_payment, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        planId = arguments?.getString("planId") ?: ""
        index = arguments?.getInt("index") ?: 0

        val plan = findPlan() ?: run {
            dismiss()
            return
        }
        val inst = plan.installments.getOrNull(index) ?: run {
            dismiss()
            return
        }

        val etAmount = view.findViewById<EditText>(R.id.etAmount)
        val tvSub = view.findViewById<TextView>(R.id.tvSheetSub)
        val tvNote = view.findViewById<TextView>(R.id.tvAmountNote)
        val tvDate = view.findViewById<TextView>(R.id.tvDate)
        val tvLate = view.findViewById<TextView>(R.id.tvLateChip)
        val tvRemaining = view.findViewById<TextView>(R.id.tvPreviewRemaining)
        val tvPaid = view.findViewById<TextView>(R.id.tvPreviewPaid)

        tvSub.text = "قسط " + Fmt.date(inst.dueDate) + " · المستحق " + Fmt.amount(inst.amount)

        val initial = if (inst.remaining > 0.0) inst.remaining else inst.amount
        etAmount.setText(if (initial == Math.floor(initial)) initial.toInt().toString() else initial.toString())
        etAmount.setSelection(etAmount.text.length)

        fun refresh() {
            val amount = Fmt.parse(etAmount.text.toString())
            val due = inst.remaining

            val extra = amount - due
            if (extra > 0.005) {
                tvNote.visibility = View.VISIBLE
                tvNote.text = "زيادة " + Fmt.amount(extra) + " عن المستحق، بتتسجل مصروف لوحده ومش بتنقص من الخطة"
            } else if (extra < -0.005 && amount > 0.0) {
                tvNote.visibility = View.VISIBLE
                tvNote.text = "ناقص " + Fmt.amount(-extra) + " من المستحق، هيفضل عليك"
            } else {
                tvNote.visibility = View.GONE
            }

            val applied = if (amount < due) amount else due
            val remainingAfter = plan.remainingTotal - applied
            val paidAfter = plan.paidCount + (if (amount >= due - 0.005) 1 else 0)
            tvRemaining.text = "هيتبقى عليك " + Fmt.amount(if (remainingAfter < 0.0) 0.0 else remainingAfter)
            tvPaid.text = Fmt.ar(paidAfter) + " من " + Fmt.ar(plan.installments.size) + " مدفوع"

            tvDate.text = Fmt.date(payDate)
            val days = ChronoUnit.DAYS.between(inst.dueDate, payDate)
            if (days > 0) {
                tvLate.visibility = View.VISIBLE
                tvLate.text = "متأخر " + Fmt.ar(days.toInt()) + " أيام"
            } else if (days < 0) {
                tvLate.visibility = View.VISIBLE
                tvLate.text = "قبل الميعاد"
            } else {
                tvLate.visibility = View.GONE
            }
        }

        etAmount.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                refresh()
            }
        })

        view.findViewById<View>(R.id.rowDate).setOnClickListener {
            DatePickerDialog(
                requireContext(),
                { _, y, m, d ->
                    payDate = LocalDate.of(y, m + 1, d)
                    refresh()
                },
                payDate.year, payDate.monthValue - 1, payDate.dayOfMonth
            ).show()
        }

        view.findViewById<View>(R.id.btnCancel).setOnClickListener { dismiss() }

        view.findViewById<View>(R.id.btnSavePayment).setOnClickListener {
            val amount = Fmt.parse(etAmount.text.toString())
            if (amount <= 0.0) {
                etAmount.error = "اكتب المبلغ"
                return@setOnClickListener
            }
            val total = inst.paid + amount
            if (total >= inst.amount - 0.005) {
                val over = total - inst.amount
                if (over > 0.0) inst.extra = inst.extra + over
                inst.paid = inst.amount
            } else {
                inst.paid = total
            }
            inst.paidDate = payDate

            val plans = Store.load(requireContext())
            for (i in plans.indices) {
                if (plans[i].id == plan.id) {
                    plans[i] = plan
                    break
                }
            }
            Store.save(requireContext(), plans)
            Reminders.rescheduleAll(requireContext())
            (activity as? PlanDetailActivity)?.reload()
            dismiss()
        }

        refresh()
    }

    private fun findPlan(): Plan? = Store.load(requireContext()).firstOrNull { it.id == planId }

    companion object {
        fun newInstance(planId: String, index: Int): RecordPaymentSheet {
            val f = RecordPaymentSheet()
            val b = Bundle()
            b.putString("planId", planId)
            b.putInt("index", index)
            f.arguments = b
            return f
        }
    }
}
