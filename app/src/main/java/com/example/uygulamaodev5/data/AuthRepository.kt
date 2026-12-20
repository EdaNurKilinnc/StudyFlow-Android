package com.example.uygulamaodev5.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class UserProfile(val name: String?, val email: String?, val verified: Boolean)
class AuthRepository(private val auth: FirebaseAuth = FirebaseAuth.getInstance()) {
    val signedIn get() = auth.currentUser != null
    val userId get() = auth.currentUser?.uid
    val profile get() = auth.currentUser?.let { UserProfile(it.displayName,it.email,it.isEmailVerified) }
    suspend fun signIn(email: String,password: String) { auth.signInWithEmailAndPassword(email,password).await() }
    suspend fun register(name: String,email: String,password: String): Boolean {
        val user = auth.createUserWithEmailAndPassword(email,password).await().user ?: error("Hesap oluşturulamadı")
        return try { user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name).build()).await(); true }
        catch(e: CancellationException) { throw e } catch(e: Exception) { false }
    }
    suspend fun refreshProfile(): UserProfile? { auth.currentUser?.reload()?.await(); return profile }
    suspend fun sendVerification() { requireNotNull(auth.currentUser).sendEmailVerification().await() }
    suspend fun updateProfile(name: String,password: String) {
        val user = requireNotNull(auth.currentUser)
        if(password.isNotEmpty()) user.updatePassword(password).await()
        if(name.isNotEmpty() && name != user.displayName) user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name).build()).await()
    }
    fun signOut() = auth.signOut()
}
