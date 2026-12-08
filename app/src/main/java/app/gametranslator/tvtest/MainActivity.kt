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

    private lateinit var mobileChip: TextView
    private lateinit var greeting: TextView
    private lateinit var subscriptionView: TextView
    private var onboardingStep = 0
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
        showSplash()
    }
    private fun showMain() {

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
            setPadding(dp(48), dp(24), dp(48), dp(24))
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
        refresh()
        startButton.requestFocus()
    }

    /* ---------- عمود الهوية ---------- */

    private fun buildBrandColumn(): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.hk_wordmark)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        col.addView(logo, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(230)))
        logo.alpha = 0f; logo.scaleX = 0.85f; logo.scaleY = 0.85f
        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(850).start()

        col.addView(TextView(this).apply {
            text = ""
            textSize = 44f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Brand.TEXT)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, 0)
        })
        col.addView(TextView(this).apply {
            text = ""
            textSize = 18f
            setTextColor(Brand.MUTED)
            gravity = Gravity.CENTER
        })
        col.addView(TextView(this).apply {
            text = "النسخة " + Brand.VERSION
            textSize = 14f
            setTextColor(Brand.MUTED)
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, 0)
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
            setPadding(dp(28), dp(24), dp(28), dp(24))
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
        greeting = TextView(this).apply { textSize = 24f; setTextColor(Brand.TEXT); typeface = Typeface.DEFAULT_BOLD }
        card.addView(greeting, 0)
        subscriptionView=TextView(this).apply { textSize=16f; setTextColor(Brand.ACCENT) }
        card.addView(subscriptionView,1)
        card.addView(topRow)
        card.addView(brandButton("عرض رمز الربط اليدوي", false) { showManualPin() })
        mobileChip = makeChip()
        card.addView(mobileChip)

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

        permButton = brandButton("السماح بالرسم فوق التطبيقات", false) { openOverlaySettings() }
        startButton = brandButton("تشغيل الترجمة", true) { startLayer() }
        stopButton = brandButton("إيقاف الترجمة", false) { stopLayer() }
        card.addView(permButton)
        card.addView(startButton)
        card.addView(stopButton)
        card.addView(brandButton("اختبار الاتصال", false) { diagnose() })

        card.addView(brandButton("إلغاء ربط الأجهزة", false) { pairingSettings() })
        card.addView(brandButton("إرسال بلاغ", false) { reportProblem() })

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

    private fun showGuide() {
        android.app.AlertDialog.Builder(this)
            .setTitle("ابدأ اللعب مع حكيها")
            .setMessage("١. وصل الجوال والتلفزيون والبلايستيشن بنفس الشبكة.\n٢. امنح حكيها إذن الظهور فوق التطبيقات ثم شغل الطبقة.\n٣. اربط الجوال بعنوان التلفزيون أو رمز QR عند دعم الربط في الجوال.\n٤. شغل Remote Play من الجهاز الوسيط ثم افتح مدخل HDMI.\n٥. يمكن تجربة الربط بحساب بلايستيشن احتياطي واللعب بالحساب الرئيسي؛ تحقق من استمرار الجلسة قبل الاعتماد عليه.\n٦. إذا لم تظهر الترجمة، افتح اختبار الاتصال.")
            .setPositiveButton("فهمت", null).show()
    }

    private fun diagnose() {
        val ip = localIp()
        val permission = Settings.canDrawOverlays(this)
        if (!permission || !OverlayService.running) {
            android.app.AlertDialog.Builder(this).setTitle("نتيجة الفحص")
                .setMessage("الشبكة: " + (ip ?: "غير متصلة") + "\nصلاحية الطبقة: " + permission + "\nالخدمة: " + OverlayService.running + "\nشغل الطبقة أولاً.")
                .setPositiveButton("حسناً", null).show()
            return
        }
        Thread {
            val result = try {
                java.net.Socket().use { socket ->
                    socket.connect(java.net.InetSocketAddress("127.0.0.1", OverlayService.PORT), 1500)
                    socket.soTimeout = 1500
                    socket.getOutputStream().write("GET /ping HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n".toByteArray())
                    socket.getInputStream().bufferedReader().readLine()?.contains("200") == true
                }
            } catch (_: Exception) { false }
            runOnUiThread {
                if (!isFinishing) android.app.AlertDialog.Builder(this).setTitle("نتيجة الفحص")
                    .setMessage("عنوان التلفزيون: " + (ip ?: "غير متصل") + "\nإذن الطبقة: مفعّل\nاستقبال الطلبات محلياً: " + if (result) "يعمل" else "تعذر الاتصال")
                    .setPositiveButton("حسناً", null).show()
            }
        }.start()
    }

    private fun showManualPin() {
        val prefs=getSharedPreferences("hakeeha", MODE_PRIVATE)
        if (!prefs.getString("paired_name", "").isNullOrEmpty()) {
            android.app.AlertDialog.Builder(this).setTitle("التلفزيون مرتبط").setMessage("ألغ الربط أولاً قبل إضافة جهاز جديد.").setPositiveButton("حسناً",null).show()
            return
        }
        val pin = (100000 + java.security.SecureRandom().nextInt(900000)).toString()
        prefs.edit().putString("pair_pin",pin).putLong("pair_pin_until",System.currentTimeMillis()+120000).putInt("pair_pin_tries",0).apply()
        android.app.AlertDialog.Builder(this).setTitle("رمز الربط اليدوي").setMessage("عنوان التلفزيون: "+(localIp()?:"غير متصل")+"\nالرمز: "+pin+"\nصالح لمدة دقيقتين. شغّل الترجمة قبل الربط.").setPositiveButton("إغلاق",null).show()
    }

    private fun pairingSettings() {
        android.app.AlertDialog.Builder(this).setTitle("إلغاء ربط الأجهزة")
            .setMessage("سيتم قطع اتصال الجوال وإصدار رمز QR جديد.")
            .setPositiveButton("إلغاء الربط") { _, _ ->
                getSharedPreferences("hakeeha", MODE_PRIVATE).edit().remove("paired_name").remove("pair_pin").putString("pair_token", java.util.UUID.randomUUID().toString()).apply()
                OverlayService.lastPhone = 0L
                refresh()
            }.setNegativeButton("رجوع", null).show()
    }

    private val statusTick = object : Runnable {
        override fun run() {
            if (::mobileChip.isInitialized) updateMobileStatus()
            handler.postDelayed(this, 2000L)
        }
    }
    private fun updateMobileStatus() {
        val name = getSharedPreferences("hakeeha", MODE_PRIVATE).getString("paired_name", "") ?: ""
        val connected = OverlayService.running && android.os.SystemClock.elapsedRealtime() - OverlayService.lastPhone < 15000L && OverlayService.lastPhone > 0
        qrBox.visibility = if (name.isNotBlank() || localIp() == null) View.GONE else View.VISIBLE
        val prefs=getSharedPreferences("hakeeha",MODE_PRIVATE)
        val plan=when(prefs.getString("subscription_plan","free")) { "monthly" -> "شهري"; "annual" -> "سنوي"; else -> "مجاني" }
        val expiry=prefs.getLong("subscription_expiry",0L)
        val remaining=(expiry-System.currentTimeMillis()/1000L).coerceAtLeast(0L)
        subscriptionView.text=if(name.isBlank()) "" else "الاشتراك: "+plan+" | "+if(expiry==0L) "بدون تاريخ انتهاء" else if(remaining==0L) "منتهي" else "${remaining/86400} يوم و ${remaining%86400/3600} ساعة"
        greeting.text = if (name.isBlank()) "مرحباً بك في حكيها" else "مرحباً يا $name"
        styleChip(mobileChip, if (connected) "الجوال متصل" else "الجوال غير متصل", if (connected) Brand.OK else Brand.PINK)
    }
    override fun onPause() {
        handler.removeCallbacks(statusTick)
        super.onPause()
    }

    private fun showSplash() {
        val view = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Brand.BG_TOP, Brand.BG_BOTTOM))
        }
        val icon = ImageView(this).apply { setImageResource(R.drawable.hk_wordmark); scaleType = ImageView.ScaleType.FIT_CENTER }
        view.addView(icon, LinearLayout.LayoutParams(dp(560), dp(340)))
        setContentView(view)
        view.alpha = 0f; icon.scaleX = .75f; icon.scaleY = .75f
        view.animate().alpha(1f).setDuration(750).start()
        icon.animate().scaleX(1f).scaleY(1f).setDuration(1100).start()
        handler.postDelayed({
            if (!isFinishing && !isDestroyed) {
                if (getSharedPreferences("hakeeha", MODE_PRIVATE).getBoolean("onboarding_v07", false)) showMain() else showOnboarding()
            }
        }, 2000L)
    }
    private fun showOnboarding() {
        val titles = arrayOf("جهّز أجهزتك", "شغّل الترجمة", "اربط الجوال", "العب بالعربية")
        val descriptions = arrayOf("وصل التلفزيون والجوال والبلايستيشن على نفس شبكة الواي فاي.", "امنح حكيها صلاحية الظهور فوق التطبيقات، ثم اضغط تشغيل الترجمة.", "افتح حكيها في الجوال وامسح رمز QR ثم وافق على الربط.", "شغّل Remote Play ثم افتح HDMI. جرّب استخدام الحساب الاحتياطي وتحقق من استمرار جلسة اللعب بالحساب الرئيسي.")
        val illustrations = intArrayOf(R.drawable.guide_network, R.drawable.guide_permission, R.drawable.guide_pair, R.drawable.guide_play)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(48), dp(24), dp(48), dp(24))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Brand.BG_TOP, Brand.BG_BOTTOM))
        }
        col.addView(ImageView(this).apply { setImageResource(illustrations[onboardingStep]); scaleType = ImageView.ScaleType.FIT_CENTER }, LinearLayout.LayoutParams(dp(300), dp(200)))
        col.addView(TextView(this).apply { text = titles[onboardingStep]; textSize = 34f; setTextColor(Brand.TEXT); gravity = Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD })
        col.addView(TextView(this).apply { text = descriptions[onboardingStep]; textSize = 22f; setTextColor(Brand.MUTED); gravity = Gravity.CENTER; setPadding(0, dp(20), 0, dp(20)) })
        col.addView(TextView(this).apply { text = "${onboardingStep + 1} / 4"; textSize = 17f; gravity = Gravity.CENTER; setTextColor(Brand.ACCENT) })
        val next = brandButton(if (onboardingStep == 3) "ابدأ حكيها" else "التالي", true) {
            if (onboardingStep < 3) { onboardingStep++; showOnboarding() }
            else { getSharedPreferences("hakeeha", MODE_PRIVATE).edit().putBoolean("onboarding_v07", true).apply(); showMain() }
        }
        col.addView(next)
        if (onboardingStep > 0) col.addView(brandButton("السابق", false) { onboardingStep--; showOnboarding() })
        setContentView(col); next.requestFocus()
    }
    private fun reportProblem() {
        val entry = android.widget.EditText(this).apply { hint = "اكتب وصف المشكلة"; minLines = 2 }
        android.app.AlertDialog.Builder(this).setTitle("بلاغ دعم فني")
            .setMessage("يمكن حفظ لقطة من واجهة حكيها فقط. لا يستطيع التطبيق التقاط صورة HDMI مباشرة من التلفزيون.")
            .setView(entry)
            .setPositiveButton("حفظ البلاغ واللقطة") { _, _ ->
                try {
                    val view = window.decorView
                    val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(bitmap)
                    view.draw(canvas)
                    val qrLocation = IntArray(2); val rootLocation = IntArray(2)
                    qrBox.getLocationOnScreen(qrLocation); view.getLocationOnScreen(rootLocation)
                    val x = (qrLocation[0] - rootLocation[0]).toFloat(); val y = (qrLocation[1] - rootLocation[1]).toFloat()
                    canvas.drawRect(x, y, x + qrBox.width, y + qrBox.height, android.graphics.Paint().apply { color = Brand.PANEL })
                    val folder = java.io.File(getExternalFilesDir(null) ?: filesDir, "reports").apply { mkdirs() }
                    val id = System.currentTimeMillis().toString()
                    val photo = java.io.File(folder, "$id.png")
                    photo.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    bitmap.recycle()
                    val details = "حكيها " + Brand.VERSION + "\nالجهاز: " + android.os.Build.MODEL + "\nAndroid: " + android.os.Build.VERSION.RELEASE + "\nالصلاحية: " + Settings.canDrawOverlays(this) + "\nالخدمة: " + OverlayService.running + "\nالمشكلة: " + entry.text.toString()
                    java.io.File(folder, "$id.txt").writeText(details)
                    android.app.AlertDialog.Builder(this).setTitle("تم حفظ البلاغ محلياً")
                        .setMessage("رقم البلاغ: $id\nلم يتم رفعه إلى السيرفر بعد. يمكنك مشاركة التفاصيل واللقطة إذا توفر تطبيق مشاركة.")
                        .setPositiveButton("مشاركة") { _, _ ->
                            val uri = android.net.Uri.parse("content://" + packageName + ".reports/" + photo.name)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_TEXT, details)
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            try { startActivity(Intent.createChooser(intent, "مشاركة البلاغ")) }
                            catch (_: Exception) { messageView.text = "البلاغ محفوظ، لا يوجد تطبيق مشاركة متاح." }
                        }.setNegativeButton("إغلاق", null).show()
                } catch (_: Exception) { messageView.text = "تعذر حفظ البلاغ." }
            }.setNegativeButton("إلغاء", null).show()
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
                dp(52)
            ).apply { topMargin = dp(10) }
        }
    }

    /* ---------- الحالة ---------- */

    override fun onResume() {
        super.onResume()
        if (::addressView.isInitialized) refresh()
        handler.removeCallbacks(statusTick); handler.post(statusTick)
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
        if (!::addressView.isInitialized) return
        val prefs = getSharedPreferences("hakeeha", MODE_PRIVATE)
        if (prefs.getString("pair_token", "").isNullOrEmpty()) prefs.edit().putString("pair_token", java.util.UUID.randomUUID().toString()).apply()
        updateMobileStatus()
        val ip = localIp()
        addressView.text = ip ?: "غير متصل بالواي فاي"

        val qr = if (ip != null) {
            makeQr("hakeeha://pair?ip=" + ip + "&port=" + OverlayService.PORT + (getSharedPreferences("hakeeha", MODE_PRIVATE).getString("pair_token", "")?.takeIf { it.isNotEmpty() }?.let { "&token=" + it } ?: ""), 400)
        } else {
            null
        }
        if (qr != null) {
            qrView.setImageBitmap(qr)
            qrBox.visibility = if (prefs.getString("paired_name", "").isNullOrEmpty()) View.VISIBLE else View.GONE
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
            styleChip(layerChip, "الترجمة تعمل", Brand.OK)
        } else {
            styleChip(layerChip, "الترجمة متوقفة", Brand.MUTED)
        }

        if (!canDraw) {
            messageView.text = "فعّل الصلاحية أولاً، ثم اضغط تشغيل الترجمة."
        } else if (OverlayService.running) {
            messageView.text = "الطبقة جاهزة لاستقبال الترجمة على المنفذ " + OverlayService.PORT +
                ". اضغط زر الرئيسية وحوّل إلى مدخل HDMI."
        } else {
            messageView.text = "اضغط تشغيل الترجمة ليستقبل التلفزيون الترجمة."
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
        if (!OverlayService.running) startForegroundService(Intent(this, OverlayService::class.java))
        handler.postDelayed({ refresh() }, 500)
    }

    private fun stopLayer() {
        stopService(Intent(this, OverlayService::class.java))
        handler.postDelayed({ refresh() }, 500)
    }
}
