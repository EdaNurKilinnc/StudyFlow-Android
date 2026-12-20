package com.example.uygulamaodev5

data class DersNotu(
    val baslik: String,
    val icerik: String,
    val tarih: String,
    val tamamlandi: Boolean = false,
    val tur: String = "not",
    val id: Long = 0
)
