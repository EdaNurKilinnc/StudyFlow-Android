package com.example.uygulamaodev5

import androidx.core.graphics.drawable.toDrawable
import androidx.core.content.edit
import android.app.AlertDialog
import android.graphics.Color
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import com.example.uygulamaodev5.ui.FocusViewModel
import com.example.uygulamaodev5.domain.FocusState
import com.example.uygulamaodev5.domain.TimerType
import com.example.uygulamaodev5.domain.TimerStatus
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.slider.Slider

class odaklanma : AppCompatActivity() {

    private lateinit var videoBackground: VideoView
    private lateinit var focusMotion: FocusMotionController
    private lateinit var tvTimer: TextView
    private lateinit var progressBarTimer: ProgressBar
    private lateinit var btnBasla: MaterialButton
    private lateinit var btnBitir: MaterialButton
    private lateinit var llZamanlayiciTuru: LinearLayout
    private lateinit var llArkaPlanSesi: LinearLayout
    private lateinit var tvZamanlayiciTuru: TextView
    private lateinit var tvArkaPlanSesi: TextView

    private lateinit var focus: FocusViewModel
    private val musicOptions = linkedMapOf(
        "Kapalı" to 0,
        "Yağmur" to R.raw.yagmur,
        "Kuş Sesi" to R.raw.kus_sesi,
        "Deniz Dalgası" to R.raw.deniz_dalgasi,
        "Kamp Ateşi" to R.raw.kamp_atesi,
        "Dere Sesi" to R.raw.dere_sesi,
        "Orman" to R.raw.orman,
        "Brown Noise" to R.raw.kahverengi_gurultu
    )
    private var selectedMusic: String = "Kapalı"
    private var backgroundMediaPlayer: MediaPlayer? = null
    private var volumeLevel: Float = 0.8f
    private val audioSettings by lazy { getSharedPreferences("focus_audio_settings", MODE_PRIVATE) }
    private val audioManager by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }
    private val musicAttributes by lazy {
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    }
    private var audioFocusHeld = false
    private var foreground = false
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                backgroundMediaPlayer?.setVolume(volumeLevel, volumeLevel)
                if (foreground) backgroundMediaPlayer?.start()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK ->
                backgroundMediaPlayer?.setVolume(volumeLevel * 0.25f, volumeLevel * 0.25f)
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                backgroundMediaPlayer?.pause()
                if (change == AudioManager.AUDIOFOCUS_LOSS) audioFocusHeld = false
            }
        }
    }
    private val focusRequest by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(musicAttributes).setOnAudioFocusChangeListener(focusListener).build()
        } else null
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Tam ekran ve edge-to-edge için window ayarları
        window.setFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )

        volumeControlStream = AudioManager.STREAM_MUSIC
        setContentView(R.layout.activity_odaklanma)

        focus = ViewModelProvider(this)[FocusViewModel::class.java]
        initViews()
        setupVideoBackground()
        setupClickListeners()
        renderTimer(focus.state.value)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                focus.state.collect { renderTimer(it) }
            }
        }
        selectedMusic = audioSettings.getString("music", "Kapalı")?.takeIf { it in musicOptions } ?: "Kapalı"
        volumeLevel = audioSettings.getFloat("volume", 0.8f).coerceIn(0f, 1f)
        updateBackgroundSoundLabel()
        if (selectedMusic != "Kapalı") playSelectedMusic()
    }

    private fun initViews() {
        videoBackground = findViewById(R.id.videoBackground)
        tvTimer = findViewById(R.id.tvTimer)
        progressBarTimer = findViewById(R.id.progressBarTimer)
        btnBasla = findViewById(R.id.btnBasla)
        btnBitir = findViewById(R.id.btnBitir)
        llZamanlayiciTuru = findViewById(R.id.llZamanlayiciTuru)
        llArkaPlanSesi = findViewById(R.id.llArkaPlanSesi)
        tvZamanlayiciTuru = findViewById(R.id.tvZamanlayiciTuru)
        tvArkaPlanSesi = findViewById(R.id.tvArkaPlanSesi)
    }

    private fun setupVideoBackground() {
        focusMotion = FocusMotionController(videoBackground, findViewById(R.id.focusTurnView))
    }

    private fun setupClickListeners() {
        findViewById<View>(R.id.btnGeriDon).setOnClickListener { finish() }

        btnBasla.setOnClickListener { focus.toggle() }
        btnBitir.setOnClickListener { focus.stop() }

        llZamanlayiciTuru.setOnClickListener {
            showTimerTypeDialog()
        }

        llArkaPlanSesi.setOnClickListener {
            showBackgroundSoundDialog()
        }
    }

    private fun renderTimer(state: FocusState) {
        focusMotion.setWalking(state.status == TimerStatus.RUNNING, foreground)
        btnBasla.text = when(state.status) {
            TimerStatus.IDLE -> getString(R.string.basla)
            TimerStatus.RUNNING -> getString(R.string.duraklat)
            TimerStatus.PAUSED -> getString(R.string.devam_et)
        }
        btnBitir.visibility = if (state.status == TimerStatus.IDLE) View.GONE else View.VISIBLE
        tvZamanlayiciTuru.text = if (state.type == TimerType.COUNTDOWN) getString(R.string.geri_sayim_sure_etiketi) else getString(R.string.kronometre_sure_etiketi)
        progressBarTimer.max = 1500
        progressBarTimer.progress = if (state.type == TimerType.COUNTDOWN) (state.millis / 1000).toInt() else 0
        val seconds = state.millis / 1000
        tvTimer.text = if (state.type == TimerType.COUNTUP && seconds >= 6000) "∞" else String.format(java.util.Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60)
        if (state.completed) {
            Toast.makeText(this, getString(R.string.odaklanma_suresi_bitti), Toast.LENGTH_LONG).show()
            focus.clearCompleted()
        }
    }

    private fun showTimerTypeDialog() {
        val dialogView = LayoutInflater.from(this)
            .inflate(R.layout.dialog_zamanlayici_turu, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())

        val chipGroupTimerType = dialogView.findViewById<ChipGroup>(R.id.chipGroupTimerType)
        val chipCountdown = dialogView.findViewById<Chip>(R.id.chipCountdown)
        val chipCountup = dialogView.findViewById<Chip>(R.id.chipCountup)
        val btnCancel = dialogView.findViewById<MaterialButton>(R.id.btnCancel)
        val btnOk = dialogView.findViewById<MaterialButton>(R.id.btnOk)

        // Mevcut seçimi ayarla
        if (focus.state.value.type == TimerType.COUNTDOWN) {
            chipCountdown.isChecked = true
        } else {
            chipCountup.isChecked = true
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnOk.setOnClickListener {
            val checkedId = chipGroupTimerType.checkedChipId
            if (checkedId != View.NO_ID) {
                focus.stop(if (checkedId == R.id.chipCountdown) TimerType.COUNTDOWN else TimerType.COUNTUP)
            }
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showBackgroundSoundDialog() {
        val dialogView = LayoutInflater.from(this)
            .inflate(R.layout.dialog_arka_plan_sesi, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())

        val sliderVolume = dialogView.findViewById<Slider>(R.id.sliderVolume)
        val deviceVolume = dialogView.findViewById<TextView>(R.id.tvDeviceVolume)
        fun showDeviceVolume() {
            val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val maximum = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            deviceVolume.text = getString(R.string.cihaz_medya_sesi_format, current, maximum)
        }
        showDeviceVolume()
        dialogView.findViewById<View>(R.id.btnDeviceVolume).setOnClickListener {
            audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
            deviceVolume.postDelayed({ showDeviceVolume() }, 1000)
        }

        val tvVolumeValue = dialogView.findViewById<TextView>(R.id.tvVolumeValue)
        val chipGroupMusic = dialogView.findViewById<ChipGroup>(R.id.chipGroupMusic)
        val btnCancel = dialogView.findViewById<MaterialButton>(R.id.btnCancel)
        val btnOk = dialogView.findViewById<MaterialButton>(R.id.btnOk)

        val originalMusic = selectedMusic
        val originalVolume = volumeLevel

        // Ses seviyesi ayarı
        sliderVolume.value = volumeLevel * 100
        tvVolumeValue.text = getString(R.string.ses_yuzdesi_format, (volumeLevel * 100).toInt())

        sliderVolume.addOnChangeListener { _, value, _ ->
            volumeLevel = value / 100f
            tvVolumeValue.text = getString(R.string.ses_yuzdesi_format, value.toInt())
            // Canlı ses seviyesi değişimi
            backgroundMediaPlayer?.setVolume(volumeLevel, volumeLevel)
            updateBackgroundSoundLabel()
        }

        // Müzik seçeneklerini Chip olarak ekle
        
        chipGroupMusic.removeAllViews()

        for (music in musicOptions.keys) {
            val chip = LayoutInflater.from(this).inflate(R.layout.item_chip_music, chipGroupMusic, false) as Chip
            chip.text = music
            chip.id = View.generateViewId()
            chip.isCheckable = true
            chip.isChecked = music == selectedMusic
            
            // Doğrudan tıklama dinleyicisi ekle (En garantili yöntem)
            chip.setOnClickListener {
                selectedMusic = music
                updateBackgroundSoundLabel()
                playSelectedMusic()
            }
            
            chipGroupMusic.addView(chip)
        }
        
        fun restoreSelection() {
            val musicChanged = selectedMusic != originalMusic
            selectedMusic = originalMusic
            volumeLevel = originalVolume
            if (musicChanged) playSelectedMusic() else backgroundMediaPlayer?.setVolume(volumeLevel, volumeLevel)
            updateBackgroundSoundLabel()
        }
        dialog.setOnCancelListener { restoreSelection() }
        btnCancel.setOnClickListener {
            dialog.cancel()
        }

        btnOk.setOnClickListener {
            audioSettings.edit {
                putString("music", selectedMusic)
                putFloat("volume", volumeLevel)
            }
            updateBackgroundSoundLabel()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun updateBackgroundSoundLabel() {
        tvArkaPlanSesi.text = if (selectedMusic == "Kapalı") "Kapalı"
        else "$selectedMusic (${(volumeLevel * 100).toInt()}%)"
    }

    private fun playSelectedMusic() {
        stopBackgroundMusic()

        val selection = selectedMusic.trim()
        if (selection.equals("Kapalı", ignoreCase = true)) {
            Toast.makeText(this, "Ses Kapalı", Toast.LENGTH_SHORT).show()
            return
        }

        val resId = musicOptions[selection] ?: 0

        if (resId != 0) {
            try {
                backgroundMediaPlayer = MediaPlayer.create(this, resId, musicAttributes, AudioManager.AUDIO_SESSION_ID_GENERATE)
                if (backgroundMediaPlayer == null) {
                    Toast.makeText(this, "MediaPlayer oluşturulamadı (Dosya bozuk olabilir)", Toast.LENGTH_LONG).show()
                    return
                }
                
                backgroundMediaPlayer?.setOnErrorListener { _, _, _ ->
                    stopBackgroundMusic()
                    selectedMusic = "Kapalı"
                    updateBackgroundSoundLabel()
                    Toast.makeText(this, "Arka plan sesi oynatılamadı", Toast.LENGTH_LONG).show()
                    true
                }
                backgroundMediaPlayer?.isLooping = true
                backgroundMediaPlayer?.setVolume(volumeLevel, volumeLevel) 
                if (requestMusicFocus()) {
                    backgroundMediaPlayer?.start()
                    Toast.makeText(this, "$selection çalınıyor", Toast.LENGTH_SHORT).show()
                } else {
                    stopBackgroundMusic()
                    Toast.makeText(this, "Medya sesi başka bir uygulamada kullanılıyor", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this, "Hata: ${e.message}", Toast.LENGTH_LONG).show()
            }
        } else {
             Toast.makeText(this, "$selection için ses dosyası bulunamadı", Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestMusicFocus(): Boolean {
        if (audioFocusHeld) return true
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioManager.requestAudioFocus(checkNotNull(focusRequest))
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        }
        audioFocusHeld = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return audioFocusHeld
    }

    private fun abandonMusicFocus() {
        if (!audioFocusHeld) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioManager.abandonAudioFocusRequest(checkNotNull(focusRequest))
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusListener)
        }
        audioFocusHeld = false
    }

    private fun stopBackgroundMusic() {
        backgroundMediaPlayer?.release()
        backgroundMediaPlayer = null
        abandonMusicFocus()
    }

    override fun onDestroy() {
        super.onDestroy()
        focusMotion.close()
        stopBackgroundMusic()
    }

    override fun onPause() {
        super.onPause()
        foreground = false
        focus.pause()
        focusMotion.setWalking(false, false)
        if (backgroundMediaPlayer?.isPlaying == true) {
            backgroundMediaPlayer?.pause()
        }
        abandonMusicFocus()
    }

    override fun onResume() {
        super.onResume()
        foreground = true
        focusMotion.setWalking(focus.state.value.status == TimerStatus.RUNNING)
        if (backgroundMediaPlayer != null && selectedMusic != "Kapalı" && requestMusicFocus()) {
            backgroundMediaPlayer?.start()
        }
    }
}
