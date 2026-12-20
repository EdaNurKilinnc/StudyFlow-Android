package com.example.uygulamaodev5.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.uygulamaodev5.data.AuthRepository
import com.example.uygulamaodev5.data.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthState(val loading: Boolean = false, val success: Boolean = false, val message: String? = null)
class AuthViewModel : ViewModel() {
    private val repository = AuthRepository()
    private val _state = MutableStateFlow(AuthState())
    val state = _state.asStateFlow()
    val signedIn get() = repository.signedIn
    val profile get() = repository.profile
    fun resetResult() { _state.value = AuthState() }
    fun signIn(email: String, password: String) = authenticate { repository.signIn(email, password); null }
    fun register(name: String,email: String,password: String) = authenticate {
        if(repository.register(name,email,password)) "Kayıt başarılı" else "Profil adı kaydedilemedi"
    }
    private fun authenticate(action: suspend () -> String?) {
        if (_state.value.loading) return
        _state.value = AuthState(loading = true)
        viewModelScope.launch {
            try { _state.value = AuthState(success = true, message = action()) }
            catch(e: CancellationException) { throw e }
            catch(e: Exception) { _state.value = AuthState(message = e.localizedMessage ?: "İşlem başarısız") }
        }
    }
    fun refreshProfile(result: (UserProfile?) -> Unit) = action({ repository.refreshProfile() },result,{})
    fun sendVerification(result: (Boolean) -> Unit) = action({ repository.sendVerification() },{result(true)},{result(false)})
    fun updateProfile(name: String,password: String, result: (String?) -> Unit) = action({ repository.updateProfile(name,password) },{result(null)},{result(it.localizedMessage ?: "Güncelleme başarısız")})
    private fun <T> action(block: suspend () -> T, success: (T) -> Unit, failure: (Exception) -> Unit) {
        viewModelScope.launch {
            try { success(block()) } catch(e: CancellationException) { throw e } catch(e: Exception) { failure(e) }
        }
    }
    fun signOut() = repository.signOut()
}
