package com.abdulhamid.installments

import android.app.Application
import android.content.Intent
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.system.exitProcess

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val buffer = StringWriter()
                error.printStackTrace(PrintWriter(buffer))
                val text = "النوع: " + error.javaClass.name + "\n" +
                    "الرسالة: " + (error.message ?: "-") + "\n\n" + buffer.toString()
                try {
                    val dir = getExternalFilesDir(null)
                    if (dir != null) {
                        dir.mkdirs()
                        File(dir, "crash.txt").writeText(text)
                    }
                } catch (ignored: Throwable) {
                }
                val i = Intent(this, CrashActivity::class.java)
                i.putExtra("crash", text)
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                startActivity(i)
                Thread.sleep(400)
                android.os.Process.killProcess(android.os.Process.myPid())
                exitProcess(10)
            } catch (ignored: Throwable) {
            }
            if (previous != null) previous.uncaughtException(thread, error)
        }
    }
}
