package com.abdulhamid.installments

import android.app.Activity
import android.os.Bundle
import android.widget.ScrollView
import android.widget.TextView

class CrashActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getStringExtra("crash") ?: "بدون تفاصيل"
        val scroll = ScrollView(this)
        val view = TextView(this)
        view.text = "حصل خطأ عند التشغيل\n\n" + text
        view.textSize = 11f
        view.setTextIsSelectable(true)
        view.setPadding(24, 24, 24, 24)
        scroll.addView(view)
        setContentView(scroll)
    }
}
