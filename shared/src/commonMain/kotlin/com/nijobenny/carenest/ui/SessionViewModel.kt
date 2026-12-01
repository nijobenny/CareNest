package com.nijobenny.carenest.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nijobenny.carenest.data.AppPrefs
import com.nijobenny.carenest.data.AuthError
import com.nijobenny.carenest.data.AuthException
import com.nijobenny.carenest.data.DemoAccount
import com.nijobenny.carenest.data.DemoAccounts
import com.nijobenny.carenest.data.HealthRepository
import com.nijobenny.carenest.i18n.AppLanguage
import com.nijobenny.carenest.model.Role
import com.nijobenny.carenest.model.UserProfile
import com.nijobenny.carenest.ui.theme.AccentTheme
import com.nijobenny.carenest.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SessionState(
    val ready: Boolean = false,
    /** null until the user picks a language on first launch. */
    val language: AppLanguage? = null,
    val user: UserProfile? = null,
    val themeMode: ThemeMode = ThemeMode.System,
    val accent: AccentTheme = AccentTheme.Rose,
    val remindersOn: Boolean = true,
    val busy: Boolean = false,
    val error: AuthError? = null,
)

/** App-wide state: language, appearance and who is signed in. */
class SessionViewModel(
    val repo: HealthRepository,
    private val prefs: AppPrefs,
    /** Fixed state for Compose previews; skips loading prefs and the signed-in user. */
    previewState: SessionState? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(previewState ?: SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private var profileJob: Job? = null

    init {
        if (previewState == null) loadSession()
    }

    private fun loadSession() {
        viewModelScope.launch {
            val saved = prefs.load()
            val user = runCatching { repo.auth.currentUid()?.let { repo.profile(it) } }.getOrNull()
            _state.update {
                it.copy(
                    ready = true,
                    language = saved.language,
                    themeMode = saved.themeMode,
                    accent = saved.accent,
                    remindersOn = saved.remindersOn,
                    user = user,
                )
            }
            if (user != null) onSignedIn(user)
        }
    }

    fun setLanguage(language: AppLanguage) {
        _state.update { it.copy(language = language) }
        viewModelScope.launch { prefs.setLanguage(language) }
    }

    fun setTheme(mode: ThemeMode) {
        _state.update { it.copy(themeMode = mode) }
        viewModelScope.launch { prefs.setTheme(mode) }
    }

    fun setAccent(accent: AccentTheme) {
        _state.update { it.copy(accent = accent) }
        viewModelScope.launch { prefs.setAccent(accent) }
    }

    fun setReminders(on: Boolean) {
        _state.update { it.copy(remindersOn = on) }
        viewModelScope.launch { prefs.setReminders(on) }
    }

    fun clearError() = _state.update { it.copy(error = null) }

    fun signIn(email: String, password: String) = authAction { repo.signIn(email, password) }

    fun signUp(name: String, email: String, password: String, phone: String) = authAction { repo.signUp(name, email, password, phone) }

    fun demo(role: Role) {
        val account: DemoAccount = DemoAccounts.all.first { it.role == role }
        authAction { repo.demoSignIn(account) }
    }

    private fun authAction(block: suspend () -> UserProfile) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val user = block()
                _state.update { it.copy(user = user, busy = false) }
                onSignedIn(user)
            } catch (e: AuthException) {
                _state.update { it.copy(busy = false, error = e.reason) }
            } catch (e: Throwable) {
                _state.update { it.copy(busy = false, error = AuthError.UNKNOWN) }
            }
        }
    }

    /** Keeps the profile live (edits on another device show up here) and prepares sample data. */
    private fun onSignedIn(user: UserProfile) {
        profileJob?.cancel()
        profileJob = viewModelScope.launch {
            repo.observeProfile(user.uid).collect { p -> if (p != null) _state.update { it.copy(user = p) } }
        }
        // Sample data loads in the background; screens fill in live as it arrives.
        viewModelScope.launch { runCatching { repo.prepare(user) } }
    }

    fun updateProfile(profile: UserProfile) {
        _state.update { it.copy(user = profile) }
        viewModelScope.launch { repo.saveProfile(profile) }
    }

    fun signOut() {
        profileJob?.cancel()
        viewModelScope.launch {
            runCatching { repo.signOut() }
            _state.update { it.copy(user = null) }
        }
    }
}
