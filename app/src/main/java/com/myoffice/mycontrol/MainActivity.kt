package com.myoffice.mycontrol

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.*
import io.socket.client.IO
import io.socket.client.Socket
import org.json.JSONObject

class MainActivity : AppCompatActivity() {
    private var socket: Socket? = null
    private var targetSocketId: String? = null
    private val serverUrl = String(android.util.Base64.decode("aHR0cHM6Ly9teS1yZW1vdGUtc2VydmVyLTJmYTMub25yZW5kZXIuY29t", 0))
    private val firebaseUrl = String(android.util.Base64.decode("aHR0cHM6Ly9teW9mZmljZXJlbW90ZS01ZTY3MC1kZWZhdWx0LXJ0ZGIuYXNpYS1zb3V0aGVhc3QxLmZpcmViYXNlZGF0YWJhc2UuYXBw", 0))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val tvList = findViewById<TextView>(R.id.tvDevicesList)
        FirebaseDatabase.getInstance(firebaseUrl).getReference("devices").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(s: DataSnapshot) {
                val sb = StringBuilder("OFFICE PHONES:\n")
                for (c in s.children) {
                    val status = if (c.child("online").getValue(Boolean::class.java) == true) "ONLINE" else "OFFLINE"
                    sb.append("• ${c.child("name").value} (ID: ${c.child("id").value}) [$status]\n")
                }
                tvList.text = sb.toString()
            }
            override fun onCancelled(e: DatabaseError) {}
        })
        socket = IO.socket(serverUrl).apply {
            on("auth-success") { args ->
                targetSocketId = (args[0] as JSONObject).getString("targetSocketId")
                runOnUiThread { Toast.makeText(this@MainActivity, "Connected!", Toast.LENGTH_SHORT).show() }
            }
            on("auth-failed") {
                runOnUiThread { Toast.makeText(this@MainActivity, "Wrong ID or PIN", Toast.LENGTH_SHORT).show() }
            }
            connect()
        }
        findViewById<Button>(R.id.btnConnect).setOnClickListener {
            val id = findViewById<EditText>(R.id.etTargetId).text.toString().trim()
            val pin = findViewById<EditText>(R.id.etTargetPin).text.toString().trim()
            socket?.emit("connect-request", JSONObject().put("targetId", id).put("pin", pin))
        }
        fun sendCmd(data: JSONObject) {
            targetSocketId?.let { socket?.emit("signal", JSONObject().put("to", it).put("data", data)) }
        }
        findViewById<Button>(R.id.btnOpenWhatsApp).setOnClickListener { sendCmd(JSONObject().put("type", "open_app").put("package", "com.whatsapp")) }
        findViewById<Button>(R.id.btnOpenInsta).setOnClickListener { sendCmd(JSONObject().put("type", "open_app").put("package", "com.instagram.android")) }
        findViewById<Button>(R.id.btnOpenFb).setOnClickListener { sendCmd(JSONObject().put("type", "open_app").put("package", "com.facebook.katana")) }
        findViewById<Button>(R.id.btnOpenChrome).setOnClickListener { sendCmd(JSONObject().put("type", "open_app").put("package", "com.android.chrome")) }
        findViewById<Button>(R.id.btnNavBack).setOnClickListener { sendCmd(JSONObject().put("type", "global").put("action", 1)) }
        findViewById<Button>(R.id.btnNavHome).setOnClickListener { sendCmd(JSONObject().put("type", "global").put("action", 2)) }
    }
}
