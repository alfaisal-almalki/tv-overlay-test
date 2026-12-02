package app.gametranslator.tvtest

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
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
    }

    private var windowManager: WindowManager? = null
    private var frame: FrameLayout? = null
    private val handler = Handler(Looper.getMainLooper())

    @Volatile
    private var serverSocket: ServerSocket? = null
    private var clearRunnable: Runnable? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        running = true
        startAsForeground()
        showOverlayHost()
        startServer()
        showTestItems()
        // أمان: يتوقف تلقائياً بعد ساعة
        handler.postDelayed({ stopSelf() }, 60 * 60 * 1000L)
        return START_NOT_STICKY
    }

    private fun startAsForeground() {
        val channelId = "overlay_test"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(channelId, "Overlay test", NotificationManager.IMPORTANCE_LOW)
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
        val host = FrameLayout(this)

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

        val dm = resources.displayMetrics
        val sw = dm.widthPixels
        val sh = dm.heightPixels

        for (item in items) {
            if (item.x.isNaN() || item.y.isNaN() || item.w.isNaN() || item.h.isNaN()) continue
            val left = (item.x * sw).toInt().coerceIn(0, sw)
            val top = (item.y * sh).toInt().coerceIn(0, sh)
            val width = (item.w * sw).toInt().coerceAtLeast(20)
            val height = (item.h * sh).toInt().coerceAtLeast(20)

            val label = TextView(this).apply {
                text = item.text
                gravity = Gravity.CENTER
                setTextColor(parseColor(item.fg, Color.WHITE))
                setBackgroundColor(parseColor(item.bg, Color.DKGRAY))
                setPadding(4, 2, 4, 2)
                maxLines = 3
                setAutoSizeTextTypeUniformWithConfiguration(
                    10, 60, 1, TypedValue.COMPLEX_UNIT_SP
                )
            }
            val lp = FrameLayout.LayoutParams(width, height, Gravity.TOP or Gravity.START)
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
            "Access-Control-Allow-Headers: Content-Type\r\n" +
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
            while (true) {
                val line = readLine(input) ?: break
                if (line.isEmpty()) break
                val idx = line.indexOf(':')
                if (idx > 0 && line.substring(0, idx).trim().equals("content-length", ignoreCase = true)) {
                    contentLength = line.substring(idx + 1).trim().toIntOrNull() ?: 0
                }
            }

            if (contentLength > 1_000_000) {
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
