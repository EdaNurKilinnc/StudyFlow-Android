package com.example.uygulamaodev5.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.uygulamaodev5.Ders
import com.example.uygulamaodev5.DersNotu
import com.example.uygulamaodev5.data.PlanRepository
import com.example.uygulamaodev5.data.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PlanState(val notes: List<DersNotu> = emptyList(), val courses: List<Ders> = emptyList(), val ready: Boolean = false)
class PlanViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AuthRepository().userId?.let { PlanRepository(application, it) }
    private val _state = MutableStateFlow(PlanState())
    val state = _state.asStateFlow()
    private val _errors = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val errors = _errors.asSharedFlow()
    init {
        viewModelScope.launch {
            val repo = repository ?: return@launch
            try {
                repo.migrateLegacy()
                combine(repo.notes, repo.courses) { notes, courses -> PlanState(notes, courses, true) }
                    .collect { _state.value = it }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { _errors.emit("Veriler yüklenemedi: ${e.localizedMessage}") }
        }
    }
    private fun mutate(block: suspend PlanRepository.() -> Unit) {
        val repo = repository ?: return
        viewModelScope.launch {
            try { repo.migrateLegacy(); repo.block() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { _errors.emit("İşlem kaydedilemedi: ${e.localizedMessage}") }
        }
    }
    private fun date() = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())
    fun addNote(title: String, content: String, type: String = "not") = mutate { addNote(DersNotu(title, content, date(), tur = type)) }
    fun courseToTask(course: Ders) = mutate { addNote(DersNotu(course.dersAdi, "${course.gun} ${course.saat} - ${course.sinif}", "-", tur = "gorev")) }
    fun editNote(id: Long, title: String, content: String) = mutate { this.editNote(id, title, content) }
    fun completeNote(id: Long, done: Boolean) = mutate { this.completeNote(id, done) }
    fun deleteNote(id: Long) = mutate { this.deleteNote(id) }
    fun saveCourse(course: Ders, existingId: Long?) = mutate { if (existingId == null) addCourse(course) else editCourse(existingId, course) }
    fun deleteCourse(id: Long) = mutate { this.deleteCourse(id) }
}
