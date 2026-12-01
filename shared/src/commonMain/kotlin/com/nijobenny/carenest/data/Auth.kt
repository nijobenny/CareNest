package com.nijobenny.carenest.data

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import kotlinx.serialization.Serializable

enum class AuthError { INVALID_CREDENTIALS, EMAIL_IN_USE, WEAK_PASSWORD, INVALID_EMAIL, NETWORK, UNKNOWN }

class AuthException(val reason: AuthError) : Exception(reason.name)

/** Email/password sign-in. Firebase Authentication, or an on-device version for offline mode. */
interface AuthService {
    suspend fun currentUid(): String?
    suspend fun signIn(email: String, password: String): String
    suspend fun signUp(email: String, password: String): String
    suspend fun signOut()
}

class FirebaseAuthService : AuthService {
    private val auth get() = Firebase.auth

    override suspend fun currentUid(): String? = auth.currentUser?.uid

    override suspend fun signIn(email: String, password: String): String = mapErrors {
        auth.signInWithEmailAndPassword(email.trim(), password).user?.uid ?: throw AuthException(AuthError.UNKNOWN)
    }

    override suspend fun signUp(email: String, password: String): String = mapErrors {
        auth.createUserWithEmailAndPassword(email.trim(), password).user?.uid ?: throw AuthException(AuthError.UNKNOWN)
    }

    override suspend fun signOut() {
        auth.signOut()
    }

    /** Firebase reports errors as platform exceptions; turn them into something the UI can translate. */
    private suspend fun <T> mapErrors(block: suspend () -> T): T = try {
        block()
    } catch (e: AuthException) {
        throw e
    } catch (e: Throwable) {
        val type = e::class.simpleName.orEmpty()
        val msg = e.message.orEmpty().lowercase()
        val reason = when {
            "Collision" in type || "already in use" in msg -> AuthError.EMAIL_IN_USE
            "WeakPassword" in type || "at least 6" in msg -> AuthError.WEAK_PASSWORD
            "badly formatted" in msg || "invalid_email" in msg || "invalid-email" in msg -> AuthError.INVALID_EMAIL
            "Network" in type || "network" in msg -> AuthError.NETWORK
            "InvalidCredentials" in type || "InvalidUser" in type || "credential" in msg || "password" in msg || "no user" in msg -> AuthError.INVALID_CREDENTIALS
            else -> AuthError.UNKNOWN
        }
        throw AuthException(reason)
    }
}

@Serializable
data class LocalAccount(val email: String = "", val uid: String = "", val hash: String = "")

/**
 * Offline sign-in for demo mode. Passwords are only hashed (FNV-1a) because the data never
 * leaves the phone; real deployments use [FirebaseAuthService].
 */
class LocalAuthService(private val store: DocStore, private val prefs: AppPrefs) : AuthService {
    override suspend fun currentUid(): String? = prefs.localUid()

    override suspend fun signIn(email: String, password: String): String {
        val account = store.get(ACCOUNTS, key(email), LocalAccount.serializer())
            ?: throw AuthException(AuthError.INVALID_CREDENTIALS)
        if (account.hash != hash(password)) throw AuthException(AuthError.INVALID_CREDENTIALS)
        prefs.setLocalUid(account.uid)
        return account.uid
    }

    override suspend fun signUp(email: String, password: String): String {
        validate(email, password)
        if (store.get(ACCOUNTS, key(email), LocalAccount.serializer()) != null) throw AuthException(AuthError.EMAIL_IN_USE)
        val uid = newId()
        store.put(ACCOUNTS, key(email), LocalAccount.serializer(), LocalAccount(email.trim().lowercase(), uid, hash(password)))
        prefs.setLocalUid(uid)
        return uid
    }

    override suspend fun signOut() {
        prefs.setLocalUid(null)
    }

    private fun key(email: String) = email.trim().lowercase().replace(Regex("[^a-z0-9]"), "_")

    private fun hash(password: String): String {
        var h = 0xcbf29ce484222325uL
        ("carenest:" + password).encodeToByteArray().forEach { b ->
            h = h xor (b.toUByte().toULong())
            h *= 0x100000001b3uL
        }
        return h.toString(16)
    }

    companion object {
        const val ACCOUNTS = "accounts"
    }
}

/** Same rules as Firebase, so both modes behave alike. */
fun validate(email: String, password: String) {
    val e = email.trim()
    if (!Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(e)) throw AuthException(AuthError.INVALID_EMAIL)
    if (password.length < 6) throw AuthException(AuthError.WEAK_PASSWORD)
}
