package com.example.x_parentalcontrol.core.firebase

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

class FirebaseAuthRepository {

    companion object {
        private const val TAG = "FirebaseAuthRepo"
        private val anonymousAuthMutex = Mutex()
    }

    private val auth: FirebaseAuth?
        get() = try {
            FirebaseAuth.getInstance()
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseAuth unavailable: ${e.message}")
            null
        }

    val isConfigured: Boolean
        get() = auth != null

    val currentUser: FirebaseUser?
        get() = auth?.currentUser

    val authStateFlow: Flow<FirebaseUser?> = callbackFlow {
        val a = auth
        if (a == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        a.addAuthStateListener(listener)
        awaitClose {
            a.removeAuthStateListener(listener)
        }
    }

    suspend fun registerParent(email: String, password: String): Result<FirebaseUser> {
        val a = auth ?: return Result.failure(IllegalStateException("Firebase is not configured. Please add google-services.json to the app/ directory."))
        return try {
            val result = a.createUserWithEmailAndPassword(email, password).await()
            val user = result.user ?: return Result.failure(Exception("User creation failed"))
            try {
                user.sendEmailVerification().await()
            } catch (e: Exception) {
                Log.w(TAG, "Verification email dispatch skipped: ${e.message}")
            }
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reloadUserAndCheckVerification(): Boolean {
        val user = currentUser ?: return false
        return try {
            user.reload().await()
            user.isEmailVerified
        } catch (e: Exception) {
            false
        }
    }

    suspend fun loginParent(email: String, password: String): Result<FirebaseUser> {
        val a = auth ?: return Result.failure(IllegalStateException("Firebase is not configured. Please add google-services.json to the app/ directory."))
        return try {
            val result = a.signInWithEmailAndPassword(email, password).await()
            val user = result.user ?: return Result.failure(Exception("Sign in failed"))
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        val a = auth ?: return Result.failure(IllegalStateException("Firebase is not configured. Please add google-services.json to the app/ directory."))
        return try {
            a.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logout() {
        auth?.signOut()
    }

    suspend fun ensureChildAnonymousAuth(): Result<FirebaseUser> {
        val a = auth ?: return Result.failure(
            IllegalStateException("Firebase is not configured. Please add google-services.json to the app/ directory.")
        )
        // Fast path: already signed in anonymously (zero lock contention)
        val fastExisting = a.currentUser
        if (fastExisting != null && fastExisting.isAnonymous) {
            return Result.success(fastExisting)
        }
        return anonymousAuthMutex.withLock {
            // Double-check after acquiring lock so concurrent callers reuse the single UID
            val existing = a.currentUser
            if (existing != null && existing.isAnonymous) {
                return@withLock Result.success(existing)
            }
            try {
                if (existing != null && !existing.isAnonymous) {
                    a.signOut()
                }
                val result = a.signInAnonymously().await()
                val user = result.user ?: return@withLock Result.failure(Exception("Anonymous sign-in failed"))
                Result.success(user)
            } catch (e: Exception) {
                Log.e(TAG, "Anonymous sign-in failed: ${e.message}")
                Result.failure(e)
            }
        }
    }

    suspend fun reloadUser(): Result<FirebaseUser?> {
        val a = auth ?: return Result.failure(IllegalStateException("Firebase is not configured. Please add google-services.json to the app/ directory."))
        return try {
            val user = a.currentUser
            user?.reload()?.await()
            Result.success(a.currentUser)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
