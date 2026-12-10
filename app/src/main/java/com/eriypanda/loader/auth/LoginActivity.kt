package com.eriypanda.loader.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.eriypanda.loader.BuildConfig
import com.eriypanda.loader.MainActivity
import com.eriypanda.loader.R

/**
 * Login kunci Panda Admin.
 * Alur: cek format dasar -> request verify.php -> simpan hasil -> MainActivity.
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var etKey: EditText
    private lateinit var btnLogin: Button
    private lateinit var btnGetKey: Button
    private lateinit var btnOffline: Button
    private lateinit var progress: ProgressBar
    private lateinit var tvError: TextView
    private lateinit var tvVersion: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (KeyGate.sessionValid(this)) {
            goMain()
            finish()
            return
        }

        setContentView(R.layout.login)
        etKey = findViewById(R.id.etKey)
        btnLogin = findViewById(R.id.btnLogin)
        btnGetKey = findViewById(R.id.btnGetKey)
        btnOffline = findViewById(R.id.btnOffline)
        progress = findViewById(R.id.loginProgress)
        tvError = findViewById(R.id.tvError)
        tvVersion = findViewById(R.id.tvVersion)

        tvVersion.text = "EriyXPanda ${BuildConfig.VERSION_NAME} • Game ${BuildConfig.GAME_VERSION}"

        btnLogin.setOnClickListener {
            val raw = etKey.text.toString()
            val local = KeyGate.validateLocal(raw)
            if (!local.ok) {
                tvError.text = local.message
                return@setOnClickListener
            }
            tvError.text = ""
            progress.visibility = android.view.View.VISIBLE
            Thread {
                val result = KeyApi.verify(this, raw)
                runOnUiThread {
                    progress.visibility = android.view.View.GONE
                    if (result.ok) {
                        KeyGate.saveResult(this, raw, result)
                        val label = result.name?.let { " • $it" }.orEmpty()
                        Toast.makeText(this, "Kunci valid$label", Toast.LENGTH_LONG).show()
                        goMain()
                        finish()
                    } else {
                        tvError.text = result.message
                    }
                }
            }.start()
        }

        btnGetKey.setOnClickListener {
            Toast.makeText(
                this,
                "Hubungi pemilik EriyXPanda untuk kunci sewa.",
                Toast.LENGTH_LONG
            ).show()
        }

        btnOffline.setOnClickListener {
            KeyGate.enterOffline(this)
            Toast.makeText(this, "Mode lokal pengujian aktif.", Toast.LENGTH_SHORT).show()
            goMain()
            finish()
        }
    }

    private fun goMain() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }
}
