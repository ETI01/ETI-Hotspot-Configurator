package com.elecom.hotspot

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private val client = RouterOsRestClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val ipInput = findViewById<EditText>(R.id.etRouterUrl)
        val userInput = findViewById<EditText>(R.id.etUsername)
        val passInput = findViewById<EditText>(R.id.etPassword)
        val bridgeInput = findViewById<EditText>(R.id.etBridgeName)
        val testBtn = findViewById<Button>(R.id.btnTestConnection)
        val applyBtn = findViewById<Button>(R.id.btnApplyHotspot)
        val logView = findViewById<TextView>(R.id.tvLog)
        val scrollView = findViewById<ScrollView>(R.id.scrollLog)

        fun appendLog(message: String) {
            if (isFinishing || isDestroyed) return
            runOnUiThread {
                logView.append(message + "\n")
                scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
            }
        }

        testBtn.setOnClickListener {
            val baseUrl = ipInput.text.toString().trim().ifEmpty { "http://192.168.88.1" }
            val user = userInput.text.toString().trim().ifEmpty { "admin" }
            val pass = passInput.text.toString()

            appendLog("Testing connection to $baseUrl ...")
            lifecycleScope.launch {
                val res = client.request(baseUrl, "/system/resource", "GET", user, pass)
                if (res.ok) {
                    appendLog("OK (${res.code}): ${res.body.take(300)}")
                } else {
                    appendLog("FAIL (${res.code}): ${res.body}")
                }
            }
        }

        applyBtn.setOnClickListener {
            val baseUrl = ipInput.text.toString().trim().ifEmpty { "http://192.168.88.1" }
            val user = userInput.text.toString().trim().ifEmpty { "admin" }
            val pass = passInput.text.toString()
            val bridge = bridgeInput.text.toString().trim().ifEmpty { "bridge-hotspot" }

            val payload = JSONObject().apply {
                put("name", bridge)
                put("comment", "ETI Hotspot Configurator")
            }

            appendLog("Applying bridge '$bridge' ...")
            lifecycleScope.launch {
                val res = client.request(baseUrl, "/interface/bridge", "POST", user, pass, payload)
                if (res.ok) {
                    appendLog("Bridge applied (${res.code}): ${res.body}")
                } else {
                    appendLog("Bridge failed (${res.code}): ${res.body}")
                }
            }
        }
    }
}
