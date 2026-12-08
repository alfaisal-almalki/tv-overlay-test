package app.gametranslator.tvtest

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.view.View
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.InputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

data class OverlayItem(
    val x: Double,
    val y: Double,
    val w: Double,
    val h: Double,
    val text: String,
    val bg: String,
    val fg: String
)

class OverlayService : Service() {

    companion object {
        const val PORT = 8765

        @Volatile
        var running = false
        @Volatile var lastPhone = 0L
    }

    private var windowManager: WindowManager? = null
    private var frame: FrameLayout? = null
    private val handler = Handler(Looper.getMainLooper())

    @Volatile
    private var serverSocket: ServerSocket? = null
    private var clearRunnable: Runnable? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (running) return START_NOT_STICKY
        running = true
        startAsForeground()
        showOverlayHost()
        startServer()
        handler.postDelayed({ if (frame?.childCount == 0) showTestItems() }, 300L)
        // أمان: يتوقف تلقائياً بعد ساعة
        handler.postDelayed({ stopSelf() }, 60 * 60 * 1000L)
        return START_NOT_STICKY
    }

    private fun startAsForeground() {
        val channelId = "overlay_test"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(channelId, "Hakeeha translation", NotificationManager.IMPORTANCE_LOW)
        )
        val notification = Notification.Builder(this, channelId)
            .setContentTitle("حكيها: طبقة الترجمة تعمل")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
        startForeground(1, notification)
    }

    private fun showOverlayHost() {
        if (frame != null) return
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm
        val host = FrameLayout(this).apply {
            alpha = 1f
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        try {
            params.alpha = 1f
            wm.addView(host, params)
            frame = host
        } catch (e: Exception) {
            stopSelf()
        }
    }

    private fun showTestItems() {
        val items = listOf(
            OverlayItem(0.30, 0.30, 0.25, 0.08, "ابدأ اللعبة", "#222222", "#FFFFFF"),
            OverlayItem(0.25, 0.80, 0.50, 0.10, "هذا النص العربي يظهر فوق صورة اللعبة", "#000000", "#FFFFFF")
        )
        handler.post { renderItems(items, 6000L) }
    }

    /* ---------- الرسم ---------- */

    private fun parseColor(value: String, fallback: Int): Int {
        return try {
            Color.parseColor(value)
        } catch (e: Exception) {
            fallback
        }
    }

    private fun clearItems() {
        frame?.removeAllViews()
    }

    private fun renderItems(items: List<OverlayItem>, ttlMs: Long) {
        val host = frame ?: return
        host.removeAllViews()
        clearRunnable?.let { handler.removeCallbacks(it) }

        val prefs=getSharedPreferences("hakeeha",MODE_PRIVATE)
        if (!prefs.getBoolean("translation_visible",true)) return
        val cover=prefs.getFloat("cover",35f)/100f
        val dm = resources.displayMetrics
        val sw = host.width.takeIf { it > 0 } ?: dm.widthPixels
        val sh = host.height.takeIf { it > 0 } ?: dm.heightPixels

        for (item in items) {
            if (item.x.isNaN() || item.y.isNaN() || item.w.isNaN() || item.h.isNaN()) continue
            if (item.w <= 0 || item.h <= 0 || !item.x.isFinite() || !item.y.isFinite() || !item.w.isFinite() || !item.h.isFinite()) continue
            val padX = maxOf(4, (item.h * sh * (0.10 + cover*0.55)).toInt())
            val padY = maxOf(3, (item.h * sh * (0.08 + cover*0.40)).toInt())
            val left = ((item.x * sw).toInt() - padX).coerceIn(0, sw - 1)
            val top = ((item.y * sh).toInt() - padY).coerceIn(0, sh - 1)
            val right = ((item.x + item.w) * sw).toInt().plus(padX).coerceIn(left + 1, sw)
            val bottom = ((item.y + item.h) * sh).toInt().plus(padY).coerceIn(top + 1, sh)
            val width = right - left
            val height = bottom - top

            val label = TextView(this).apply {
                text = item.text
                gravity = Gravity.CENTER
                setTextColor(prefs.getInt("text_color",parseColor(item.fg,Color.WHITE)))
                alpha = 1f
                setBackgroundColor(prefs.getInt("background_color",parseColor(item.bg, Color.DKGRAY) or 0xFF000000.toInt()))
                setPadding(2, 0, 2, 0)
                includeFontPadding = false
                typeface = when(prefs.getString("font_type","bold")) { "normal" -> Typeface.DEFAULT; "serif" -> Typeface.SERIF; else -> Typeface.DEFAULT_BOLD }
                textDirection = View.TEXT_DIRECTION_FIRST_STRONG_RTL
                maxLines = 2
                val maxPx = maxOf(8, (height * 0.86 * (prefs.getFloat("font_size",26f)/26f)).toInt())
                setAutoSizeTextTypeUniformWithConfiguration(
                    minOf(8, maxPx - 1), maxPx, 1, TypedValue.COMPLEX_UNIT_PX
                )
            }
            val lp = FrameLayout.LayoutParams(width, height, Gravity.TOP or Gravity.LEFT)
            lp.leftMargin = left
            lp.topMargin = top
            host.addView(label, lp)
        }

        if (ttlMs > 0) {
            val r = Runnable { clearItems() }
            clearRunnable = r
            handler.postDelayed(r, ttlMs)
        }
    }

    /* ---------- خادم الاستقبال ---------- */

    private fun startServer() {
        if (serverSocket != null) return
        thread(name = "overlay-server", isDaemon = true) {
            try {
                val ss = ServerSocket()
                ss.reuseAddress = true
                ss.bind(InetSocketAddress(PORT))
                serverSocket = ss
                while (!ss.isClosed) {
                    val client = try {
                        ss.accept()
                    } catch (e: Exception) {
                        break
                    }
                    thread(isDaemon = true) { handleClient(client) }
                }
            } catch (e: Exception) {
                // المنفذ مشغول أو فشل الاستماع
            }
        }
    }

    private fun readLine(input: InputStream): String? {
        val sb = StringBuilder()
        while (true) {
            val b = input.read()
            if (b < 0) return if (sb.isEmpty()) null else sb.toString()
            if (b == '\n'.code) break
            if (b != '\r'.code) sb.append(b.toChar())
            if (sb.length > 8192) return null
        }
        return sb.toString()
    }

    private fun respond(socket: Socket, code: Int, text: String) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val status = when (code) {
            200 -> "OK"
            404 -> "Not Found"
            413 -> "Payload Too Large"
            else -> "Error"
        }
        val header = "HTTP/1.1 $code $status\r\n" +
            "Content-Type: text/plain; charset=utf-8\r\n" +
            "Access-Control-Allow-Origin: *\r\n" +
            "Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n" +
            "Access-Control-Allow-Headers: Content-Type, Authorization\r\n" +
            "Content-Length: ${bytes.size}\r\n" +
            "Connection: close\r\n\r\n"
        val out = socket.getOutputStream()
        out.write(header.toByteArray(Charsets.US_ASCII))
        out.write(bytes)
        out.flush()
    }

    private fun handleClient(socket: Socket) {
        try {
            socket.soTimeout = 5000
            val input = BufferedInputStream(socket.getInputStream())
            val requestLine = readLine(input) ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0]
            val path = parts[1].substringBefore("?")

            var contentLength = 0
            var authorization = ""
            while (true) {
                val line = readLine(input) ?: break
                if (line.isEmpty()) break
                val idx = line.indexOf(':')
                if (idx > 0 && line.substring(0, idx).trim().equals("Authorization", ignoreCase = true)) authorization = line.substring(idx + 1).trim()
                if (idx > 0 && line.substring(0, idx).trim().equals("content-length", ignoreCase = true)) {
                    contentLength = line.substring(idx + 1).trim().toIntOrNull() ?: 0
                }
            }

            val token = getSharedPreferences("hakeeha", MODE_PRIVATE).getString("pair_token", "") ?: ""
            if (method == "POST" && path != "/pair-pin" && (path == "/pair" || path == "/heartbeat" || path == "/settings" || !getSharedPreferences("hakeeha", MODE_PRIVATE).getString("paired_name", "").isNullOrEmpty()) && (token.isEmpty() || authorization != "Bearer $token")) {
                respond(socket, 403, "pairing required")
                return
            }
            if (contentLength < 0 || contentLength > 1_000_000) {
                respond(socket, 413, "too big")
                return
            }

            var body = ""
            if (contentLength > 0) {
                val buf = ByteArray(contentLength)
                var read = 0
                while (read < contentLength) {
                    val n = input.read(buf, read, contentLength - read)
                    if (n < 0) break
                    read += n
                }
                body = String(buf, 0, read, Charsets.UTF_8)
            }

            when {
                method == "OPTIONS" -> respond(socket, 200, "")
                method == "GET" && path == "/ping" -> respond(socket, 200, "ok")
                method == "POST" && path == "/pair-pin" -> {
                    val prefs=getSharedPreferences("hakeeha",MODE_PRIVATE)
                    val data=JSONObject(body)
                    val name=data.optString("name").trim().take(60)
                    synchronized(this) {
                        val tries=prefs.getInt("pair_pin_tries",0)
                        val pin=prefs.getString("pair_pin","") ?: ""
                        val valid=pin.isNotEmpty() && tries<5 && prefs.getLong("pair_pin_until",0)>System.currentTimeMillis() && prefs.getString("paired_name","").isNullOrEmpty()
                        if (!valid || pin!=data.optString("pin") || name.isEmpty()) {
                            if(valid) prefs.edit().putInt("pair_pin_tries",tries+1).apply()
                            respond(socket,403,"invalid or expired code")
                        } else {
                            prefs.edit().remove("pair_pin").putString("paired_name",name).apply()
                            lastPhone=android.os.SystemClock.elapsedRealtime()
                            respond(socket,200,JSONObject().put("token",token).toString())
                        }
                    }
                }
                method == "POST" && path == "/pair" -> {
                    val name = JSONObject(body).optString("name").trim().take(60)
                    if (!getSharedPreferences("hakeeha", MODE_PRIVATE).getString("paired_name", "").isNullOrEmpty()) respond(socket, 409, "already paired")
                    else if (name.isBlank()) respond(socket, 400, "name required")
                    else {
                        getSharedPreferences("hakeeha", MODE_PRIVATE).edit().putString("paired_name", name).apply()
                        lastPhone = android.os.SystemClock.elapsedRealtime()
                        respond(socket, 200, "paired")
                    }
                }
                method == "POST" && path == "/heartbeat" -> {
                    if (getSharedPreferences("hakeeha", MODE_PRIVATE).getString("paired_name", "").isNullOrEmpty()) respond(socket, 403, "not paired")
                    else { val info=if(body.isEmpty()) JSONObject() else JSONObject(body); val newName=info.optString("name").trim().take(60); if(info.has("plan")) getSharedPreferences("hakeeha",MODE_PRIVATE).edit().putString("subscription_plan",info.optString("plan","free").take(30)).putLong("subscription_expiry",info.optLong("expiry",0L)).apply(); if(newName.isNotBlank()) getSharedPreferences("hakeeha",MODE_PRIVATE).edit().putString("paired_name",newName).apply(); lastPhone = android.os.SystemClock.elapsedRealtime(); respond(socket, 200, "ok") }
                }
                method == "POST" && path == "/settings" -> {
                    val data=JSONObject(body)
                    val prefs=getSharedPreferences("hakeeha",MODE_PRIVATE)
                    val edit=prefs.edit().putFloat("cover",data.optDouble("cover",35.0).coerceIn(0.0,100.0).toFloat())
                        .putFloat("font_size",data.optDouble("font_size",26.0).coerceIn(14.0,36.0).toFloat())
                        .putBoolean("translation_visible",data.optBoolean("visible",true))
                        .putString("font_type",data.optString("font_type","bold"))
                        .putInt("text_color",data.optLong("fg",4294967295L).toInt())
                        .putInt("background_color",data.optLong("bg",4279703843L).toInt())
                    edit.apply()
                    handler.post { if(!prefs.getBoolean("translation_visible",true)) clearItems() else showTestItems() }
                    respond(socket,200,"ok")
                }
                method == "POST" && path == "/overlay" -> {
                    handleOverlay(body)
                    respond(socket, 200, "ok")
                }
                method == "POST" && path == "/clear" -> {
                    handler.post { clearItems() }
                    respond(socket, 200, "ok")
                }
                else -> respond(socket, 404, "not found")
            }
        } catch (e: Exception) {
            // تجاهل أخطاء الاتصال
        } finally {
            try {
                socket.close()
            } catch (e: Exception) {
                // تجاهل
            }
        }
    }

    private fun handleOverlay(body: String) {
        try {
            val json = JSONObject(body)
            val arr = json.optJSONArray("items") ?: JSONArray()
            val ttl = json.optLong("ttl_ms", 0L)
            val items = ArrayList<OverlayItem>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                items.add(
                    OverlayItem(
                        x = o.optDouble("x"),
                        y = o.optDouble("y"),
                        w = o.optDouble("w"),
                        h = o.optDouble("h"),
                        text = o.optString("text"),
                        bg = o.optString("bg", "#222222"),
                        fg = o.optString("fg", "#FFFFFF")
                    )
                )
            }
            handler.post { renderItems(items, ttl) }
        } catch (e: Exception) {
            // رسالة غير صالحة
        }
    }

    override fun onDestroy() {
        running = false
        lastPhone = 0L
        handler.removeCallbacksAndMessages(null)
        try {
            serverSocket?.close()
        } catch (e: Exception) {
            // تجاهل
        }
        serverSocket = null
        frame?.let {
            try {
                windowManager?.removeView(it)
            } catch (e: Exception) {
                // تجاهل
            }
        }
        frame = null
        super.onDestroy()
    }
}
