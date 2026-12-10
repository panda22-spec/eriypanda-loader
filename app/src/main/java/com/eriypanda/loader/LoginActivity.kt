package com.eriypanda.loader.auth

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.eriypanda.loader.MainActivity
import com.eriypanda.loader.R

/**
 * Layar masuk: kunci dari admin + ID Perangkat (sidik jari HP) yang bisa disalin
 * pelanggan untuk diberikan ke admin. Tombol GET KEY membuka grup Telegram.
 * Tidak ada lagi tombol "Mode Lokal" — layar utama hanya terbuka setelah kunci valid.
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var etKey: EditText
    private lateinit var tvError: TextView
    private lateinit var progress: ProgressBar
    private lateinit var tvDeviceId: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (KeyGate.sessionValid(this)) {
            goMain()
            finish()
            return
        }

        setContentView(R.layout.login)

        etKey = findViewById(R.id.etKey)
        tvError = findViewById(R.id.tvError)
        progress = findViewById(R.id.loginProgress)
        tvDeviceId = findViewById(R.id.tvDeviceId)
        tvDeviceId.text = KeyApi.deviceHash(this)

        findViewById<Button>(R.id.btnCopyDevice).setOnClickListener {
            val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("EriyXPanda_DeviceID", tvDeviceId.text.toString()))
            Toast.makeText(this, "ID Perangkat disalin. Kirim ke admin untuk pembuatan kunci.", Toast.LENGTH_LONG).show()
        }

        findViewById<Button>(R.id.btnLogin).setOnClickListener { onLogin() }

        findViewById<Button>(R.id.btnGetKey).setOnClickListener {
            runCatching {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/brankas_game")))
            }.onFailure {
                Toast.makeText(this, "Tidak bisa membuka Telegram. Salin: https://t.me/brankas_game", Toast.LENGTH_LONG).show()
            }
        }

        findViewById<TextView>(R.id.tvVersion).text = "EriyXPanda 1.3.1 • Game v4.7.0.21747"
    }

    private fun onLogin() {
        val raw = etKey.text.toString()
        val local = KeyGate.validateLocal(raw)
        if (!local.ok) {
            tvError.text = local.message
            return
        }
        tvError.text = ""
        progress.visibility = View.VISIBLE

        Thread {
            val result = KeyApi.verify(this, raw)
            runOnUiThread {
                progress.visibility = View.GONE
                if (result.ok) {
                    KeyGate.saveResult(this, raw, result)
                    val suffix = result.name?.let { " • $it" }.orEmpty()
                    Toast.makeText(this, "Kunci valid$suffix", Toast.LENGTH_SHORT).show()
                    goMain()
                    finish()
                } else {
                    tvError.text = result.message
                }
            }
        }.start()
    }

    private fun goMain() {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startActivity(intent)
    }
}
