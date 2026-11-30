package app.gametranslator.tvtest

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#101218"))
            setPadding(80, 40, 80, 40)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val title = TextView(this).apply {
            text = "اختبار الكتابة فوق صورة اللعبة"
            textSize = 30f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        root.addView(title)

        status = TextView(this).apply {
            textSize = 20f
            setTextColor(Color.parseColor("#B0B8C8"))
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 24)
        }
        root.addView(status)

        root.addView(makeButton("١) السماح بالرسم فوق التطبيقات") { openOverlaySettings() })
        root.addView(makeButton("٢) ابدأ الاختبار") { startTest() })
        root.addView(makeButton("إيقاف الاختبار") { stopTest() })

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun makeButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 22f
            setOnClickListener { onClick() }
            layoutParams = LinearLayout.LayoutParams(
                800,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 24 }
        }
    }

    private fun refreshStatus() {
        status.text = if (Settings.canDrawOverlays(this)) {
            "صلاحية الرسم فوق التطبيقات: مفعّلة"
        } else {
            "صلاحية الرسم فوق التطبيقات: غير مفعّلة"
        }
    }

    private fun openOverlaySettings() {
        try {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        } catch (e: Exception) {
            status.text = "هذا التلفزيون لا يفتح شاشة الصلاحية. أخبر المبرمج بهذه الرسالة."
        }
    }

    private fun startTest() {
        if (!Settings.canDrawOverlays(this)) {
            status.text = "فعّل الصلاحية أولاً من الزر رقم ١"
            return
        }
        startForegroundService(Intent(this, OverlayService::class.java))
        status.text = "بدأ الاختبار. اضغط زر الرئيسية، ثم حوّل التلفزيون إلى مدخل HDMI الخاص بالبلايستيشن."
    }

    private fun stopTest() {
        stopService(Intent(this, OverlayService::class.java))
        refreshStatus()
    }
}
