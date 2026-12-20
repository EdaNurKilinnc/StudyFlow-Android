package com.example.uygulamaodev5

import androidx.core.net.toUri
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import com.example.uygulamaodev5.ui.AuthViewModel

class GirisActivity : AppCompatActivity() {

    private lateinit var auth: AuthViewModel
    private lateinit var etEmail: EditText
    private lateinit var etSifre: EditText
    private lateinit var btnGiris: Button
    private lateinit var btnKayit: Button
    private lateinit var videoView: android.widget.VideoView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_giris)
        auth = ViewModelProvider(this)[AuthViewModel::class.java]

        etEmail = findViewById(R.id.etEmail)
        etSifre = findViewById(R.id.etSifre)
        btnGiris = findViewById(R.id.btnGiris)
        btnKayit = findViewById(R.id.btnKayitEkrani)
        videoView = findViewById(R.id.videoViewBackground)

        try {
            val uri = ("android.resource://" + packageName + "/" + R.raw.oturan_adam).toUri()
            videoView.setVideoURI(uri)
            videoView.setOnPreparedListener { mp ->
                mp.isLooping = true
                mp.setVolume(0f, 0f)

                // Zoom (Center Crop) Logic
                val videoRatio = mp.videoWidth / mp.videoHeight.toFloat()
                val screenWidth = resources.displayMetrics.widthPixels
                val screenHeight = resources.displayMetrics.heightPixels
                val screenRatio = screenWidth / screenHeight.toFloat()
                val scaleX = videoRatio / screenRatio
                if (scaleX >= 1f) {
                    videoView.scaleX = scaleX
                } else {
                    videoView.scaleY = 1f / scaleX
                }

                videoView.start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                auth.state.collect { state ->
                    btnGiris.isEnabled = !state.loading
                    btnKayit.isEnabled = !state.loading
                    btnGiris.text = if (state.loading) getString(R.string.giris_yapiliyor) else getString(R.string.giris_yap)
                    state.message?.let { Toast.makeText(this@GirisActivity, it, Toast.LENGTH_LONG).show() }
                    if (state.success) {
                        auth.resetResult()
                        startActivity(Intent(this@GirisActivity, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        })
                        finish()
                    } else if (state.message != null) auth.resetResult()
                }
            }
        }
        btnGiris.setOnClickListener { girisYap() }

        btnKayit.setOnClickListener {
            startActivity(Intent(this, KayitActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            if (::videoView.isInitialized && !videoView.isPlaying) {
                videoView.start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onPause() {
        super.onPause()
        try {
            if (::videoView.isInitialized && videoView.isPlaying) {
                videoView.pause()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun girisYap() {
        val email = etEmail.text.toString().trim()
        val sifre = etSifre.text.toString()

        if (email.isEmpty() || sifre.isEmpty()) {
            Toast.makeText(this, getString(R.string.email_ve_sifre_bos_olamaz), Toast.LENGTH_SHORT).show()
            return
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = getString(R.string.gecerli_bir_e_posta_gir)
            return
        }
        auth.signIn(email, sifre)
    }
}

