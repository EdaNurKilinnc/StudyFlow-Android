package com.example.uygulamaodev5

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class DersProgramiAdapter(
    private val dersListesi: MutableList<Ders>,
    private val onDersAddToNot: (Ders) -> Unit,
    private val onDersEdit: (Int) -> Unit,
    private val onDersDelete: (Int) -> Unit
) : RecyclerView.Adapter<DersProgramiAdapter.DersViewHolder>() {

    class DersViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvDersAdi: TextView = itemView.findViewById(R.id.tvDersAdi)
        val tvDersGunSaat: TextView = itemView.findViewById(R.id.tvDersGunSaat)
        val tvDersSinif: TextView = itemView.findViewById(R.id.tvDersSinif)
        val btnDersMenu: android.widget.ImageView = itemView.findViewById(R.id.btnDersMenu)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DersViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.satir_ders_programi, parent, false)
        return DersViewHolder(view)
    }

    override fun onBindViewHolder(holder: DersViewHolder, position: Int) {
        val ders = dersListesi[position]

        holder.tvDersAdi.text = ders.dersAdi
        holder.tvDersGunSaat.text = holder.itemView.context.getString(R.string.ders_gun_saat_format, ders.gun, ders.saat)
        holder.tvDersSinif.text = ders.sinif

        holder.btnDersMenu.setOnClickListener { view ->
            val popup = android.widget.PopupMenu(view.context, view)
            popup.menuInflater.inflate(R.menu.menu_ders_item, popup.menu)
            
            popup.setOnMenuItemClickListener { item ->
                val current = holder.bindingAdapterPosition
                if (current == RecyclerView.NO_POSITION) return@setOnMenuItemClickListener false
                when (item.itemId) {
                    R.id.action_yapilacaklara_ekle -> {
                        onDersAddToNot(dersListesi[current])
                        true
                    }
                    R.id.action_ders_duzenle -> { onDersEdit(current); true }
                    R.id.action_ders_sil -> { onDersDelete(current); true }
                    else -> false
                }
            }
            popup.show()
        }
    }

    override fun getItemCount(): Int = dersListesi.size
}
