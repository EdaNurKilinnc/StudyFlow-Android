package com.example.uygulamaodev5

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.uygulamaodev5.data.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        lifecycleScope.launch {
            delay(350)
            val destination = if (AuthRepository().signedIn) MainActivity::class.java
                else GirisActivity::class.java
            startActivity(Intent(this@SplashActivity, destination))
            finish()
        }
    }
}