package app.gametranslator.tvtest

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.net.Inet4Address
import java.net.NetworkInterface

class MainActivity : Activity() {

    private lateinit var addressView: TextView
    private lateinit var qrBox: FrameLayout
    private lateinit var qrView: ImageView
    private lateinit var permChip: TextView
    private lateinit var layerChip: TextView
    private lateinit var messageView: TextView
    private lateinit var permButton: Button
    private lateinit var startButton: Button
    private lateinit var stopButton: Button
    private val handler = Handler(Looper.getMainLooper())

    private fun dp(v: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
        ).toInt()

    private fun dpF(v: Int): Float = dp(v).toFloat()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Brand.BG_TOP, Brand.BG_BOTTOM)
            )
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(36), dp(18), dp(36), dp(18))
        }
        root.addView(
            content,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        content.addView(buildBrandColumn(), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }
        scroll.addView(
            buildControlColumn(),
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        content.addView(scroll, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.5f))

        setContentView(root)
        startButton.requestFocus()
    }

    /* ---------- عمود الهوية ---------- */

    private fun buildBrandColumn(): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.hk_icon)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        col.addView(logo, LinearLayout.LayoutParams(dp(120), dp(120)))
        logo.alpha = 0f
        logo.scaleX = 0.85f
        logo.scaleY = 0.85f
        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(650).start()

        col.addView(TextView(this).apply {
            text = Brand.NAME
            textSize = 40f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Brand.TEXT)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
        })
        col.addView(TextView(this).apply {
            text = "العب بلغتك، بلا حواجز"
            textSize = 18f
            setTextColor(Brand.MUTED)
            gravity = Gravity.CENTER
        })
        col.addView(TextView(this).apply {
            text = "الإصدار " + (packageManager.getPackageInfo(packageName, 0).versionName ?: Brand.VERSION)
            textSize = 14f
            setTextColor(Brand.MUTED)
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, 0)
        })
        val guide = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dpF(16)
                setColor(Brand.PANEL)
                setStroke(dp(1), Brand.PANEL_BORDER)
            }
        }
        val steps = listOf("كيف تبدأ؟", "١  فعّل صلاحية الظهور فوق التطبيقات", "٢  شغّل الترجمة واتصل من جهازك", "٣  ارجع إلى مدخل HDMI واستمتع باللعب")
        for ((i, step) in steps.withIndex()) {
            guide.addView(TextView(this).apply {
                text = step
                textSize = if (i == 0) 16f else 13f
                setTextColor(if (i == 0) Brand.ACCENT else Brand.TEXT)
                setPadding(0, dp(3), 0, dp(3))
                if (i == 0) typeface = Typeface.DEFAULT_BOLD
            })
        }
        col.addView(guide, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(14)
            marginStart = dp(8)
            marginEnd = dp(8)
        })
        return col
    }

    /* ---------- عمود التحكم ---------- */

    private fun buildControlColumn(): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dpF(24)
                setColor(Brand.PANEL)
                setStroke(dp(2), Brand.PANEL_BORDER)
            }
            setPadding(dp(22), dp(16), dp(22), dp(16))
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val addressBlock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        addressBlock.addView(TextView(this).apply {
            text = "الخيار ١: اكتب هذا العنوان"
            textSize = 16f
            setTextColor(Brand.MUTED)
        })
        addressView = TextView(this).apply {
            textSize = 32f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Brand.ACCENT)
            setPadding(0, dp(4), 0, dp(8))
        }
        addressBlock.addView(addressView)
        addressBlock.addView(TextView(this).apply {
            text = "الخيار ٢: امسح الباركود من تطبيق الجوال"
            textSize = 14f
            setTextColor(Brand.MUTED)
        })
        topRow.addView(
            addressBlock,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )

        qrBox = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                cornerRadius = dpF(12)
                setColor(Color.WHITE)
            }
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        qrView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        qrBox.addView(qrView, FrameLayout.LayoutParams(dp(120), dp(120)))
        topRow.addView(
            qrBox,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        card.addView(TextView(this).apply {
            text = "مركز التحكم"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Brand.TEXT)
            setPadding(0, 0, 0, dp(10))
        })
        card.addView(topRow)

        val chips = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        permChip = makeChip()
        layerChip = makeChip()
        chips.addView(permChip)
        chips.addView(
            layerChip,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(12) }
        )
        card.addView(
            chips,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14) }
        )

        permButton = brandButton("تفعيل صلاحية الظهور فوق التطبيقات", false) { openOverlaySettings() }
        startButton = brandButton("تشغيل الترجمة", true) { startLayer() }
        stopButton = brandButton("إيقاف الترجمة", false) { stopLayer() }
        card.addView(permButton)
        card.addView(startButton)
        card.addView(stopButton)

        col.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        messageView = TextView(this).apply {
            textSize = 16f
            setTextColor(Brand.MUTED)
            setPadding(dp(8), dp(16), dp(8), 0)
        }
        col.addView(messageView)

        col.addView(TextView(this).apply {
            text = "شغّل الطبقة هنا، ثم اربط من الكمبيوتر أو الجوال بالعنوان أو الباركود."
            textSize = 14f
            setTextColor(Brand.MUTED)
            setPadding(dp(8), dp(8), dp(8), 0)
        })
        return col
    }

    private fun makeChip(): TextView {
        return TextView(this).apply {
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(14), dp(6), dp(14), dp(6))
        }
    }

    private fun styleChip(chip: TextView, label: String, color: Int) {
        chip.text = label
        chip.setTextColor(color)
        chip.background = GradientDrawable().apply {
            cornerRadius = dpF(20)
            setColor(Color.argb(40, Color.red(color), Color.green(color), Color.blue(color)))
            setStroke(dp(1), color)
        }
    }

    private fun brandButton(label: String, primary: Boolean, onClick: () -> Unit): Button {
        val normal = GradientDrawable().apply {
            cornerRadius = dpF(16)
            setColor(if (primary) Brand.PRIMARY else Color.parseColor("#1D2140"))
            setStroke(dp(2), if (primary) Brand.PRIMARY else Brand.PANEL_BORDER)
        }
        val focused = GradientDrawable().apply {
            cornerRadius = dpF(16)
            setColor(if (primary) Brand.PINK else Brand.PRIMARY)
            setStroke(dp(4), Color.WHITE)
        }
        val states = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_focused), focused)
            addState(intArrayOf(), normal)
        }
        return Button(this).apply {
            background = states
            text = label
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setAllCaps(false)
            isFocusable = true
            stateListAnimator = null
            setOnClickListener { onClick() }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(48)
            ).apply { topMargin = dp(10) }
        }
    }

    /* ---------- الحالة ---------- */

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun localIp(): String? {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (nif in interfaces) {
                for (addr in nif.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        return addr.hostAddress
                    }
                }
            }
        } catch (e: Exception) {
            // تجاهل
        }
        return null
    }

    private fun makeQr(content: String, sizePx: Int): Bitmap? {
        return try {
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
            val w = matrix.width
            val h = matrix.height
            val pixels = IntArray(w * h)
            for (y in 0 until h) {
                val offset = y * w
                for (x in 0 until w) {
                    pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
        } catch (e: Exception) {
            null
        }
    }

    private fun refresh() {
        val ip = localIp()
        addressView.text = ip ?: "غير متصل بالواي فاي"

        val qr = if (ip != null) {
            makeQr("hakeeha://pair?ip=" + ip + "&port=" + OverlayService.PORT, 400)
        } else {
            null
        }
        if (qr != null) {
            qrView.setImageBitmap(qr)
            qrBox.visibility = View.VISIBLE
        } else {
            qrBox.visibility = View.GONE
        }

        val canDraw = Settings.canDrawOverlays(this)
        if (canDraw) {
            styleChip(permChip, "الصلاحية مفعّلة", Brand.OK)
        } else {
            styleChip(permChip, "الصلاحية غير مفعّلة", Brand.WARN)
        }
        permButton.visibility = if (canDraw) View.GONE else View.VISIBLE

        if (OverlayService.running) {
            styleChip(layerChip, "الطبقة تعمل", Brand.OK)
        } else {
            styleChip(layerChip, "الطبقة متوقفة", Brand.MUTED)
        }

        if (!canDraw) {
            messageView.text = "فعّل الصلاحية أولاً، ثم اضغط تشغيل الطبقة."
        } else if (OverlayService.running) {
            messageView.text = "الطبقة جاهزة لاستقبال الترجمة على المنفذ " + OverlayService.PORT +
                ". اضغط زر الرئيسية وحوّل إلى مدخل HDMI."
        } else {
            messageView.text = "اضغط تشغيل الطبقة ليستقبل التلفزيون الترجمة."
        }
    }

    /* ---------- الإجراءات ---------- */

    private fun openOverlaySettings() {
        try {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        } catch (e: Exception) {
            messageView.text = "هذا التلفزيون لا يفتح شاشة الصلاحية. أخبر المبرمج بهذه الرسالة."
        }
    }

    private fun startLayer() {
        if (!Settings.canDrawOverlays(this)) {
            refresh()
            return
        }
        startForegroundService(Intent(this, OverlayService::class.java))
        handler.postDelayed({ refresh() }, 500)
    }

    private fun stopLayer() {
        stopService(Intent(this, OverlayService::class.java))
        handler.postDelayed({ refresh() }, 500)
    }
}
