package com.example.uygulamaodev5

import androidx.core.net.toUri
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import com.example.uygulamaodev5.ui.AuthViewModel

class KayitActivity : AppCompatActivity() {

    private lateinit var auth: AuthViewModel
    private lateinit var videoView: android.widget.VideoView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_kayit)

        // Firebase Auth nesnesi
        auth = ViewModelProvider(this)[AuthViewModel::class.java]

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

        val emailEt = findViewById<TextInputEditText>(R.id.etEmailKayit)
        val sifreEt = findViewById<TextInputEditText>(R.id.etSifreKayit)
        val sifreTekrarEt = findViewById<TextInputEditText>(R.id.etSifreTekrar)
        val adSoyadEt = findViewById<TextInputEditText>(R.id.etAdSoyadKayit) // Yeni
        val btnKayit = findViewById<Button>(R.id.btnKayitOl)
        val btnGiris = findViewById<Button>(R.id.btnGirisEkrani)
        btnGiris.setOnClickListener { finish() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                auth.state.collect { state ->
                    btnKayit.isEnabled = !state.loading
                    btnGiris.isEnabled = !state.loading
                    btnKayit.text = if (state.loading) getString(R.string.hesap_olusturuluyor) else getString(R.string.kayit_ol)
                    state.message?.let { Toast.makeText(this@KayitActivity, it, Toast.LENGTH_LONG).show() }
                    if (state.success) {
                        auth.resetResult()
                        startActivity(Intent(this@KayitActivity, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        })
                        finish()
                    } else if (state.message != null) auth.resetResult()
                }
            }
        }
        btnKayit.setOnClickListener {

            val isim = adSoyadEt.text.toString().trim() // Yeni
            val e = emailEt.text.toString().trim()
            val s = sifreEt.text.toString()
            val s2 = sifreTekrarEt.text.toString()

            if (isim.isEmpty() || e.isEmpty() || s.isEmpty() || s2.isEmpty()) {
                Toast.makeText(this, getString(R.string.alanlar_bos_olamaz), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
                emailEt.error = getString(R.string.gecerli_bir_e_posta_gir)
                return@setOnClickListener
            }

            if (s != s2) {
                Toast.makeText(this, getString(R.string.sifreler_uyusmuyor), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (s.length < 6) {
                Toast.makeText(this, getString(R.string.sifre_en_az_6_karakter_olmali), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            auth.register(isim, e, s)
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
}

