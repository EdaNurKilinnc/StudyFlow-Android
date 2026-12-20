package com.example.uygulamaodev5

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class DersNotuAdapter(
    private val notListesi: List<DersNotu>,
    private val onChanged: (DersNotu, Boolean) -> Unit,
    private val onMenu: (Int) -> Unit
) : RecyclerView.Adapter<DersNotuAdapter.NotViewHolder>() {

    class NotViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvNotBaslik: TextView = itemView.findViewById(R.id.tvNotBaslik)
        val tvNotIcerik: TextView = itemView.findViewById(R.id.tvNotIcerik)
        val tvNotTarih: TextView = itemView.findViewById(R.id.tvNotTarih)
        val btnNotMenu: View = itemView.findViewById(R.id.btnNotMenu)
        val cbNotTamamlandi: android.widget.CheckBox = itemView.findViewById(R.id.cbNotTamamlandi)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.satir_ders_notu, parent, false)
        return NotViewHolder(view)
    }

    override fun onBindViewHolder(holder: NotViewHolder, position: Int) {
        val not = notListesi[position]
        holder.tvNotBaslik.text = not.baslik
        holder.tvNotIcerik.text = not.icerik
        holder.tvNotTarih.text = not.tarih
        
        // Checkbox durumu
        holder.cbNotTamamlandi.setOnCheckedChangeListener(null) // Listener çakışmasını önle
        holder.cbNotTamamlandi.visibility = if (not.tur == "not") View.GONE else View.VISIBLE
        holder.cbNotTamamlandi.isChecked = not.tamamlandi
        
        // Üstü çizili yapma mantığı
        updateStrikeThrough(holder.tvNotBaslik, not.tur != "not" && not.tamamlandi)
        updateStrikeThrough(holder.tvNotIcerik, not.tur != "not" && not.tamamlandi)

        holder.cbNotTamamlandi.setOnCheckedChangeListener { _, isChecked ->
            val current = holder.bindingAdapterPosition
            if (current == RecyclerView.NO_POSITION) return@setOnCheckedChangeListener
            updateStrikeThrough(holder.tvNotBaslik, isChecked)
            updateStrikeThrough(holder.tvNotIcerik, isChecked)
            onChanged(notListesi[current], isChecked)
        }
        holder.btnNotMenu.setOnClickListener {
            val current = holder.bindingAdapterPosition
            if (current != RecyclerView.NO_POSITION) onMenu(current)
        }
    }

    private fun updateStrikeThrough(textView: TextView, isDone: Boolean) {
        if (isDone) {
            textView.paintFlags = textView.paintFlags or android.graphics.Paint.STRIKE_THRU_TEXT_FLAG
            textView.alpha = 0.5f // Biraz silik yap
        } else {
            textView.paintFlags = textView.paintFlags and android.graphics.Paint.STRIKE_THRU_TEXT_FLAG.inv()
            textView.alpha = 1.0f
        }
    }

    override fun getItemCount(): Int = notListesi.size
}
