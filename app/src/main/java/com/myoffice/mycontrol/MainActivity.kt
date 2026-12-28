package com.myoffice.mycontrol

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
    private val serverUrl = String(Base64.decode("aHR0cHM6Ly9teS1yZW1vdGUtc2VydmVyLTJmYTMub25yZW5kZXIuY29t", 0))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val loginBox = findViewById<LinearLayout>(R.id.loginBox)
        val remoteBox = findViewById<RelativeLayout>(R.id.remoteBox)
        val ivScreen = findViewById<ImageView>(R.id.ivLiveScreen)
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
                    runOnUiThread { ivScreen.setImageBitmap(bmp) }
                }
            }
            connect()
        }
        findViewById<Button>(R.id.btnConnect).setOnClickListener {
            socket?.emit("connect-request", JSONObject().put("targetId", findViewById<EditText>(R.id.etTargetId).text.toString().trim()).put("pin", findViewById<EditText>(R.id.etTargetPin).text.toString().trim()))
        }
        ivScreen.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { downX = e.x / v.width; downY = e.y / v.height; downTime = System.currentTimeMillis() }
                MotionEvent.ACTION_UP -> send(JSONObject().put("type", "swipe").put("x1", downX).put("y1", downY).put("x2", e.x / v.width).put("y2", e.y / v.height).put("dur", System.currentTimeMillis() - downTime))
            }; true
        }
        findViewById<Button>(R.id.btnBack).setOnClickListener { send(JSONObject().put("type", "global").put("action", 1)) }
        findViewById<Button>(R.id.btnHome).setOnClickListener { send(JSONObject().put("type", "global").put("action", 2)) }
        findViewById<Button>(R.id.btnDisconnect).setOnClickListener { remoteBox.visibility = View.GONE; loginBox.visibility = View.VISIBLE; targetSocketId = null }
    }
}
