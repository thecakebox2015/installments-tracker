package com.abdulhamid.installments.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

object Store {
    private const val FILE = "installments.json"
    private const val PREFS = "settings"

    fun load(ctx: Context): MutableList<Plan> {
        val plans = mutableListOf<Plan>()
        val text: String = try {
            ctx.openFileInput(FILE).bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            return plans
        }
        if (text.isBlank()) return plans
        try {
            val arr = JSONArray(text)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val plan = Plan(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    total = o.optDouble("total", 0.0),
                    monthly = o.optDouble("monthly", 0.0),
                    months = o.optInt("months", 0),
                    firstDue = LocalDate.parse(o.optString("firstDue", LocalDate.now().toString())),
                    freqMonths = o.optInt("freqMonths", 1),
                    leadDays = o.optInt("leadDays", 7)
                )
                val ia = o.optJSONArray("installments") ?: JSONArray()
                for (j in 0 until ia.length()) {
                    val io = ia.getJSONObject(j)
                    plan.installments.add(
                        Installment(
                            dueDate = LocalDate.parse(io.optString("due")),
                            amount = io.optDouble("amount", 0.0),
                            paid = io.optDouble("paid", 0.0),
                            paidDate = if (io.has("paidDate") && !io.isNull("paidDate")) LocalDate.parse(io.optString("paidDate")) else null,
                            extra = io.optDouble("extra", 0.0)
                        )
                    )
                }
                plans.add(plan)
            }
        } catch (e: Exception) {
        }
        return plans
    }

    fun save(ctx: Context, plans: List<Plan>) {
        val arr = JSONArray()
        for (p in plans) {
            val o = JSONObject()
            o.put("id", p.id)
            o.put("name", p.name)
            o.put("total", p.total)
            o.put("monthly", p.monthly)
            o.put("months", p.months)
            o.put("firstDue", p.firstDue.toString())
            o.put("freqMonths", p.freqMonths)
            o.put("leadDays", p.leadDays)
            val ia = JSONArray()
            for (i in p.installments) {
                val io = JSONObject()
                io.put("due", i.dueDate.toString())
                io.put("amount", i.amount)
                io.put("paid", i.paid)
                io.put("extra", i.extra)
                if (i.paidDate != null) io.put("paidDate", i.paidDate.toString()) else io.put("paidDate", JSONObject.NULL)
                ia.put(io)
            }
            o.put("installments", ia)
            arr.put(o)
        }
        ctx.openFileOutput(FILE, Context.MODE_PRIVATE).use { it.write(arr.toString().toByteArray()) }
    }

    fun clear(ctx: Context) {
        ctx.deleteFile(FILE)
    }

    fun leadDays(ctx: Context): Int = prefs(ctx).getInt("leadDays", 7)
    fun dayOfOn(ctx: Context): Boolean = prefs(ctx).getBoolean("dayOfOn", true)
    fun hour(ctx: Context): Int = prefs(ctx).getInt("hour", 9)
    fun minute(ctx: Context): Int = prefs(ctx).getInt("minute", 0)

    fun setLeadDays(ctx: Context, v: Int) {
        prefs(ctx).edit().putInt("leadDays", v).apply()
    }

    fun setDayOfOn(ctx: Context, v: Boolean) {
        prefs(ctx).edit().putBoolean("dayOfOn", v).apply()
    }

    fun setTime(ctx: Context, h: Int, m: Int) {
        prefs(ctx).edit().putInt("hour", h).putInt("minute", m).apply()
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
