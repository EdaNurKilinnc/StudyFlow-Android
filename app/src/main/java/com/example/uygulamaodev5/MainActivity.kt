package com.example.uygulamaodev5

import androidx.core.graphics.drawable.toDrawable
import androidx.core.net.toUri
import android.app.ActivityOptions
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.bottomsheet.BottomSheetDialog
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.uygulamaodev5.databinding.ActivityMainBinding
import com.example.uygulamaodev5.ui.AuthViewModel
import kotlinx.coroutines.flow.collect
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import com.example.uygulamaodev5.ui.PlanViewModel
import kotlinx.coroutines.launch

import android.graphics.Color

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var auth: AuthViewModel

    private lateinit var notAdapter: DersNotuAdapter
    private lateinit var dersAdapter: DersProgramiAdapter
    private lateinit var drawerAdapter: DersNotuAdapter
    private val drawerListesi = mutableListOf<DersNotu>()
    private var drawerMode = "not"
    private val notListesi = mutableListOf<DersNotu>()
    private val dersListesi = mutableListOf<Ders>()
    private lateinit var plan: PlanViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Arka plan videosu
        setupHomeBackgroundVideo()

        // Firebase Auth
        auth = ViewModelProvider(this)[AuthViewModel::class.java]
        if (!auth.signedIn) {
            startActivity(Intent(this, GirisActivity::class.java))
            finish()
            return
        }
        plan = ViewModelProvider(this)[PlanViewModel::class.java]

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "StudyFlow"

        binding.rvDersProgrami.layoutManager = LinearLayoutManager(this)
        dersAdapter = DersProgramiAdapter(dersListesi, ::dersiGoreveEkle, ::dersDuzenle, ::dersSil)
        notAdapter = DersNotuAdapter(notListesi, { n, done -> plan.completeNote(n.id, done) }, ::notIslemGoster)
        binding.rvDersProgrami.adapter = ConcatAdapter(dersAdapter, notAdapter)

        drawerAdapter = DersNotuAdapter(drawerListesi, { n, done -> plan.completeNote(n.id, done) }) { position ->
            val item = drawerListesi.getOrNull(position)
            val sourcePosition = notListesi.indexOfFirst { it.id == item?.id }
            if (sourcePosition >= 0) notIslemGoster(sourcePosition)
        }
        binding.rvNotlar.layoutManager = LinearLayoutManager(this)
        binding.rvNotlar.adapter = drawerAdapter
        binding.etDrawerSearch.doAfterTextChanged { refreshDrawer() }
        binding.groupTaskFilter.setOnCheckedStateChangeListener { _, _ -> refreshDrawer() }
        binding.btnNotKaydet.setOnClickListener {
            if (drawerMode == "gorev") gorevEkleDialogGoster(null) else notKaydet()
        }
        refreshNotlar()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { plan.state.collect { state ->
                    if (!state.ready) return@collect
                    notListesi.clear(); notListesi.addAll(state.notes)
                    dersListesi.clear(); dersListesi.addAll(state.courses)
                    dersAdapter.notifyDataSetChanged()
                    refreshNotlar()
                } }
                launch { plan.errors.collect { Toast.makeText(this@MainActivity, it, Toast.LENGTH_LONG).show() } }
            }
        }

        // Odaklanma butonu - büyüyerek geçiş animasyonu
        binding.btnOdaklanma.setOnClickListener {
            val intent = Intent(this, odaklanma::class.java)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val location = IntArray(2)
                binding.btnOdaklanma.getLocationOnScreen(location)
                val x = location[0] + binding.btnOdaklanma.width / 2
                val y = location[1] + binding.btnOdaklanma.height / 2

                val options = ActivityOptions.makeScaleUpAnimation(
                    binding.btnOdaklanma,
                    x,
                    y,
                    binding.btnOdaklanma.width,
                    binding.btnOdaklanma.height
                )
                startActivity(intent, options.toBundle())
            } else {
                startActivity(intent)
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            }
        }
    }

    // Arka plan videosunu ayarlayan fonksiyon
    private fun setupHomeBackgroundVideo() {
        try {
            val videoUri = ("android.resource://${packageName}/${R.raw.anasayfa_video}").toUri()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                binding.homeVideo.setAudioFocusRequest(android.media.AudioManager.AUDIOFOCUS_NONE)
            }
            binding.homeVideo.setVideoURI(videoUri)
            binding.homeVideo.setOnPreparedListener { mp ->
                mp.isLooping = true
                mp.setVolume(0f, 0f)
            }
            binding.homeVideo.start()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Başka ekrana giderken video dursun
    override fun onPause() {
        super.onPause()
        if (this::binding.isInitialized) {
            binding.homeVideo.pause()
        }
    }

    // Geri MainActivity’ye dönünce video tekrar başlasın
    override fun onResume() {
        super.onResume()
        if (this::binding.isInitialized) {
            binding.homeVideo.start()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_ust_sag, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_workspace) {
            workspaceGoster()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun workspaceGoster() {
        val content = layoutInflater.inflate(R.layout.dialog_workspace, null)
        val sheet = BottomSheetDialog(this)
        sheet.setContentView(content)
        sheet.setOnShowListener {
            sheet.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
                ?.setBackgroundColor(Color.TRANSPARENT)
        }
        content.findViewById<TextView>(R.id.tvSheetSummary).text = homeSummary()
        fun action(id: Int, block: () -> Unit) {
            content.findViewById<View>(id).setOnClickListener {
                sheet.dismiss()
                block()
            }
        }
        action(R.id.rowNotes) { drawerGoster("not") }
        action(R.id.rowCourses) { dersProgramiGoster() }
        action(R.id.rowTasks) { drawerGoster("gorev") }
        action(R.id.rowProfile) { kisiselBilgilerGoster() }
        action(R.id.rowLogout) { cikisYapDialogGoster() }
        sheet.show()
    }

    private fun drawerGoster(mode: String) {
        drawerMode = mode
        val tasks = mode == "gorev"
        binding.tvDrawerTitle.text = if (tasks) "Yapılacaklar" else "Notlarım"
        binding.layoutNoteTitle.visibility = if (tasks) View.GONE else View.VISIBLE
        binding.layoutNoteContent.visibility = if (tasks) View.GONE else View.VISIBLE
        binding.groupTaskFilter.visibility = if (tasks) View.VISIBLE else View.GONE
        binding.btnNotKaydet.text = if (tasks) "+ Görev ekle" else "Notu kaydet"
        binding.etDrawerSearch.setText("")
        binding.groupTaskFilter.check(R.id.chipTaskAll)
        refreshDrawer()
        binding.drawerLayout.openDrawer(GravityCompat.END)
    }

    private fun homeSummary(): String {
        val tasks = notListesi.filter { it.tur != "not" }
        return "${dersListesi.size} ders · ${tasks.count { !it.tamamlandi }} bekleyen görev"
    }

    private fun refreshNotlar() {
        notAdapter.notifyDataSetChanged()
        binding.tvHomeSummary.text = homeSummary()
        refreshDrawer()
    }

    private fun refreshDrawer() {
        val items = notListesi.filter { it.tur == drawerMode || it.tur == "eski" }
        val tasks = drawerMode == "gorev"
        val query = binding.etDrawerSearch.text.toString().trim()
        val filter = binding.groupTaskFilter.checkedChipId
        drawerListesi.clear()
        drawerListesi.addAll(items.filter { item ->
            val matchesSearch = item.baslik.contains(query, ignoreCase = true) ||
                item.icerik.contains(query, ignoreCase = true)
            val matchesStatus = !tasks || when (filter) {
                R.id.chipTaskOpen -> !item.tamamlandi
                R.id.chipTaskDone -> item.tamamlandi
                else -> true
            }
            matchesSearch && matchesStatus
        })
        drawerAdapter.notifyDataSetChanged()
        binding.tvDrawerEmpty.visibility = if (drawerListesi.isEmpty()) View.VISIBLE else View.GONE
        binding.tvDrawerEmpty.text = if (query.isNotEmpty()) "Sonuç bulunamadı" else "Bu listede henüz kayıt yok"
        binding.tvDrawerSummary.text = if (tasks) {
            "${items.count { it.tamamlandi }} / ${items.size} görev tamamlandı"
        } else "${items.size} not"
    }

    private fun dersProgramiGoster() {
        val dialog = AlertDialog.Builder(this).setTitle("Ders programım")
            .setPositiveButton("+ Ders ekle") { _, _ -> gorevEkleDialogGoster(null, dersEkle = true) }
            .setNegativeButton("Kapat", null)
        if (dersListesi.isEmpty()) {
            dialog.setMessage("Henüz ders eklemedin.")
        } else {
            val labels = dersListesi.map { "${it.dersAdi}  ·  ${it.gun} ${it.saat}" }.toTypedArray()
            dialog.setItems(labels) { _, position -> dersIslemleri(position) }
        }
        dialog.show()
    }

    private fun dersIslemleri(position: Int) {
        val ders = dersListesi.getOrNull(position) ?: return
        AlertDialog.Builder(this).setTitle(ders.dersAdi)
            .setItems(arrayOf("Yapılacaklara ekle", "Düzenle", "Sil")) { _, action ->
                when (action) {
                    0 -> dersiGoreveEkle(ders)
                    1 -> dersDuzenle(position)
                    2 -> dersSil(position)
                }
            }.show()
    }

    private fun dersiGoreveEkle(ders: Ders) {
        plan.courseToTask(ders)
        Toast.makeText(this, "Yapılacaklara eklendi", Toast.LENGTH_SHORT).show()
    }

    private fun dersDuzenle(position: Int) {
        val ders = dersListesi.getOrNull(position) ?: return
        gorevEkleDialogGoster(ders, dersEkle = true, dersId = ders.id)
    }

    private fun dersSil(position: Int) {
        val ders = dersListesi.getOrNull(position) ?: return
        AlertDialog.Builder(this).setTitle("${ders.dersAdi} silinsin mi?")
            .setNegativeButton("İptal", null)
            .setPositiveButton("Sil") { _, _ ->
                plan.deleteCourse(ders.id)
            }.show()
    }

    private fun notKaydet() {
        val baslik = binding.etNotBaslik.text.toString().trim()
        val icerik = binding.etNotIcerik.text.toString().trim()

        if (baslik.isEmpty() || icerik.isEmpty()) {
            Toast.makeText(this, "Başlık ve içerik boş olamaz", Toast.LENGTH_SHORT).show()
            return
        }

        plan.addNote(baslik, icerik)

        binding.etNotBaslik.setText("")
        binding.etNotIcerik.setText("")
    }

    private fun gorevEkleDialogGoster(ders: Ders?, dersEkle: Boolean = false, dersId: Long? = null) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_gorev_ekle, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())

        if (dersEkle) dialogView.findViewById<TextView>(R.id.tvGorevDialogBaslik).text =
            if (dersId == null) getString(R.string.ders_ekle) else getString(R.string.dersi_duzenle)
        val etTarih = dialogView.findViewById<android.widget.EditText>(R.id.etGorevGun)
        val etSaat = dialogView.findViewById<android.widget.EditText>(R.id.etGorevSaat)
        val etBaslik = dialogView.findViewById<android.widget.EditText>(R.id.etGorevBaslik)
        val etSinif = dialogView.findViewById<android.widget.EditText>(R.id.etGorevSinif)
        val btnIptal = dialogView.findViewById<Button>(R.id.btnIptalGorev)
        val btnEkle = dialogView.findViewById<Button>(R.id.btnEkleGorev)
        if (dersId != null) btnEkle.text = getString(R.string.kaydet)

        // Verileri otomatik doldur (Eğer ders gelirse)
        if (ders != null) {
            etTarih.setText(ders.gun)
            etSaat.setText(ders.saat)
            etBaslik.setText(ders.dersAdi)
            etSinif.setText(ders.sinif)
        }

        btnIptal.setOnClickListener {
            dialog.dismiss()
        }

        btnEkle.setOnClickListener {
            val tarihStr = etTarih.text.toString().trim()
            val saatStr = etSaat.text.toString().trim()
            val baslik = etBaslik.text.toString().trim()
            val sinifStr = etSinif.text.toString().trim()

            if (baslik.isEmpty()) {
                Toast.makeText(this, "Etkinlik ismi boş olamaz", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Kullanıcının isteği: Yapılacaklar kısmına eklenenler ana ekrana düşsün ve yanında tık olsun.
            // Bu yüzden artık DersNotu olarak ekliyoruz (DersNotuAdapter'a checkbox ekledik).
            // ConcatAdapter sayesinde ana ekranda (ders programının altında) görünecek.
            
            val nihaiSinif = if (sinifStr.isNotEmpty()) sinifStr else "-"
            if (dersEkle) {
                if (tarihStr.isEmpty() || saatStr.isEmpty()) {
                    Toast.makeText(this, "Gün ve saat bilgisi gerekli", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val yeniDers = Ders(baslik, tarihStr, saatStr, nihaiSinif)
                plan.saveCourse(yeniDers, dersId)
                dialog.dismiss()
                return@setOnClickListener
            }
            
            // İçeriği formatlayalım: Tarih Saat - Sınıf
            val icerik = "$tarihStr $saatStr - $nihaiSinif"
            
            plan.addNote(baslik, icerik, "gorev")

            Toast.makeText(this, "Yapılacaklar listesine eklendi", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }
        
        dialog.show()
    }

    private fun kisiselBilgilerGoster() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_kisisel_bilgiler, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())

        val tvAdSoyad = dialogView.findViewById<TextView>(R.id.tvAdSoyad)
        val tvEmail = dialogView.findViewById<TextView>(R.id.tvEmail)
        val btnKapat = dialogView.findViewById<Button>(R.id.btnKapat)
        val btnDuzenle = dialogView.findViewById<Button>(R.id.btnDuzenle)

        // Verileri doldur
        val user = auth.profile
        tvAdSoyad.text = user?.name ?: "İsimsiz Kullanıcı"
        tvEmail.text = user?.email ?: "Email Yok"
        val tvEmailStatus = dialogView.findViewById<TextView>(R.id.tvEmailStatus)
        val btnEpostaDogrula = dialogView.findViewById<Button>(R.id.btnEpostaDogrula)
        tvEmailStatus.text = if (user?.verified == true) "E-posta doğrulandı" else "E-posta doğrulanmadı"
        btnEpostaDogrula.visibility = if (user != null && !user.verified) View.VISIBLE else View.GONE
        btnEpostaDogrula.setOnClickListener {
            btnEpostaDogrula.isEnabled = false
            auth.sendVerification { success ->
                btnEpostaDogrula.isEnabled = true
                val message = if (success) "Doğrulama bağlantısı gönderildi" else "Bağlantı gönderilemedi, tekrar dene"
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        }
        auth.refreshProfile { profile ->
            tvEmailStatus.text = if (profile?.verified == true) "E-posta doğrulandı" else "E-posta doğrulanmadı"
            btnEpostaDogrula.visibility = if (profile?.verified == true) View.GONE else View.VISIBLE
        }

        btnKapat.setOnClickListener {
            dialog.dismiss()
        }

        btnDuzenle.setOnClickListener {
            dialog.dismiss()
            profilDuzenleGoster()
        }

        dialog.show()
    }

    private fun profilDuzenleGoster() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_profil_duzenle, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())

        val etYeniAd = dialogView.findViewById<TextInputEditText>(R.id.etYeniAd)
        val etYeniSifre = dialogView.findViewById<TextInputEditText>(R.id.etYeniSifre)
        val btnIptal = dialogView.findViewById<Button>(R.id.btnIptalEdit)
        val btnKaydet = dialogView.findViewById<Button>(R.id.btnKaydetEdit)

        val user = auth.profile
        etYeniAd.setText(user?.name)

        btnIptal.setOnClickListener {
            dialog.dismiss()
        }

        btnKaydet.setOnClickListener {
            val yeniAd = etYeniAd.text.toString().trim()
            val yeniSifre = etYeniSifre.text.toString().trim()

            if (user == null) return@setOnClickListener
            if (yeniSifre.isNotEmpty() && yeniSifre.length < 6) {
                etYeniSifre.error = "Şifre en az 6 karakter olmalı"
                return@setOnClickListener
            }
            btnKaydet.isEnabled = false
            auth.updateProfile(yeniAd, yeniSifre) { error ->
                btnKaydet.isEnabled = true
                if (error == null) {
                    Toast.makeText(this, "Profil güncellendi", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                } else Toast.makeText(this, "Güncelleme başarısız: $error", Toast.LENGTH_LONG).show()
            }
        }

        dialog.show()
    }

    private fun cikisYapDialogGoster() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_cikis, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())

        val btnIptal = dialogView.findViewById<Button>(R.id.btnIptal)
        val btnCikisYap = dialogView.findViewById<Button>(R.id.btnCikisYap)

        btnIptal.setOnClickListener {
            dialog.dismiss()
        }

        btnCikisYap.setOnClickListener {
            auth.signOut()
            Toast.makeText(this, "Çıkış yapıldı", Toast.LENGTH_SHORT).show()

            val intent = Intent(this, GirisActivity::class.java)
            intent.flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun notIslemGoster(position: Int) {
        val not = notListesi.getOrNull(position) ?: return
        AlertDialog.Builder(this).setItems(arrayOf("Düzenle", "Sil")) { _, secim ->
            if (secim == 0) {
                val alan = android.widget.LinearLayout(this).apply {
                    orientation = android.widget.LinearLayout.VERTICAL
                    setPadding(32, 16, 32, 16)
                }
                val baslik = android.widget.EditText(this).apply { setText(not.baslik); hint = "Başlık" }
                val icerik = android.widget.EditText(this).apply { setText(not.icerik); hint = "İçerik" }
                alan.addView(baslik)
                alan.addView(icerik)
                val dialog = AlertDialog.Builder(this).setTitle("Düzenle").setView(alan)
                    .setNegativeButton("İptal", null).setPositiveButton(getString(R.string.kaydet), null).create()
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val yeniBaslik = baslik.text.toString().trim()
                        if (yeniBaslik.isEmpty()) { baslik.error = "Başlık boş olamaz"; return@setOnClickListener }
                        plan.editNote(not.id, yeniBaslik, icerik.text.toString().trim())
                        dialog.dismiss()
                    }
                }
                dialog.show()
            } else {
                AlertDialog.Builder(this).setTitle("Not silinsin mi?")
                    .setNegativeButton("İptal", null).setPositiveButton("Sil") { _, _ ->
                        plan.deleteNote(not.id)
                    }.show()
            }
        }.show()
    }
}
