package com.myoffice.mycontrol

import android.content.Context
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.view.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import io.socket.client.*
import org.json.JSONObject

class MainActivity : AppCompatActivity() {
    private var socket: Socket? = null
    private var targetSocketId: String? = null
    private var downX = 0f; private var downY = 0f; private var downTime = 0L
    private var lastRxTime = 0L
    private var dX = 0f; private var dY = 0f; private var moved = false
    private val serverUrl = String(Base64.decode("aHR0cHM6Ly9teS1yZW1vdGUtc2VydmVyLTJmYTMub25yZW5kZXIuY29t", 0))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val prefs = getSharedPreferences("myctrl_prefs", Context.MODE_PRIVATE)
        val etId = findViewById<EditText>(R.id.etTargetId).apply { setText(prefs.getString("saved_id", "")) }
        val etPin = findViewById<EditText>(R.id.etTargetPin).apply { setText(prefs.getString("saved_pin", "")) }
        val loginBox = findViewById<LinearLayout>(R.id.loginBox); val remoteBox = findViewById<FrameLayout>(R.id.remoteBox); val ivScreen = findViewById<ImageView>(R.id.ivLiveScreen)
        fun send(d: JSONObject) { targetSocketId?.let { socket?.emit("signal", JSONObject().put("to", it).put("data", d)) } }
        socket = IO.socket(serverUrl).apply {
            on("auth-success") { args ->
                targetSocketId = (args[0] as JSONObject).getString("targetSocketId")
                runOnUiThread { loginBox.visibility = View.GONE; remoteBox.visibility = View.VISIBLE }
            }
            on("auth-failed") { runOnUiThread { Toast.makeText(this@MainActivity, "Wrong ID or PIN", Toast.LENGTH_SHORT).show() } }
            on("signal") { args ->
                val d = (args[0] as JSONObject).getJSONObject("data")
                if (d.optString("type") == "frame") {
                    val b = Base64.decode(d.getString("img"), Base64.DEFAULT)
                    val bmp = BitmapFactory.decodeByteArray(b, 0, b.size)
                    runOnUiThread { if (bmp != null) ivScreen.setImageBitmap(bmp).also { lastRxTime = System.currentTimeMillis() } }
                }
            }
            connect()
        val wdHandler = android.os.Handler(android.os.Looper.getMainLooper())
        wdHandler.postDelayed(object : Runnable { override fun run() { if (lastRxTime > 0L && System.currentTimeMillis() - lastRxTime > 1800L) { send(JSONObject().put("type", "refresh")); lastRxTime = System.currentTimeMillis() }; wdHandler.postDelayed(this, 1000L) } }, 1500L)
        }
        findViewById<Button>(R.id.btnConnect).setOnClickListener {
            val id = etId.text.toString().trim(); val pin = etPin.text.toString().trim()
            prefs.edit().putString("saved_id", id).putString("saved_pin", pin).apply()
            socket?.emit("connect-request", JSONObject().put("targetId", id).put("pin", pin))
        }
        ivScreen.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { downX = e.x / v.width; downY = e.y / v.height; downTime = System.currentTimeMillis() }
                MotionEvent.ACTION_UP -> send(JSONObject().put("type", "swipe").put("x1", downX).put("y1", downY).put("x2", e.x / v.width).put("y2", e.y / v.height).put("dur", maxOf(85L, (System.currentTimeMillis() - downTime).toLong())))
            }; true
        }
        val panel = findViewById<LinearLayout>(R.id.floatingPanel); val menuBtns = findViewById<GridLayout>(R.id.menuButtons)
        findViewById<TextView>(R.id.btnDragToggle).setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { dX = panel.x - e.rawX; dY = panel.y - e.rawY; moved = false }
                MotionEvent.ACTION_MOVE -> { panel.x = e.rawX + dX; panel.y = e.rawY + dY; moved = true }
                MotionEvent.ACTION_UP -> if (!moved) menuBtns.visibility = if (menuBtns.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }; true
        }
        findViewById<Button>(R.id.btnScreenOn).apply { setOnClickListener { send(JSONObject().put("type", "wake")); postDelayed({ send(JSONObject().put("type", "refresh")) }, 400) }; setOnLongClickListener { send(JSONObject().put("type", "refresh")); android.widget.Toast.makeText(context, "Refreshing Screen...", android.widget.Toast.LENGTH_SHORT).show(); true } }
        findViewById<Button>(R.id.btnScreenOff).setOnClickListener { send(JSONObject().put("type", "lock")) }
        findViewById<Button>(R.id.btnPower).setOnClickListener { send(JSONObject().put("type", "power")) }
        findViewById<Button>(R.id.btnReboot).setOnClickListener { send(JSONObject().put("type", "power")) }
        findViewById<Button>(R.id.btnBack).setOnClickListener { send(JSONObject().put("type", "global").put("action", 1)) }
        findViewById<Button>(R.id.btnHome).setOnClickListener { send(JSONObject().put("type", "global").put("action", 2)) }
        findViewById<Button>(R.id.btnDisconnect).setOnClickListener { remoteBox.visibility = View.GONE; loginBox.visibility = View.VISIBLE; targetSocketId = null }
    }
}
