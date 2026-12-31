/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.kittee.plus.AppContainer
import ru.kittee.plus.BuildConfig
import ru.kittee.plus.R
import ru.kittee.plus.data.ApiException
import ru.kittee.plus.data.AppInstance
import ru.kittee.plus.data.AppRelease
import ru.kittee.plus.data.InstanceConfig
import ru.kittee.plus.data.KitteeApi
import ru.kittee.plus.data.KitteeRepository
import ru.kittee.plus.data.LegalMeta
import ru.kittee.plus.data.LegalPrefs
import ru.kittee.plus.data.LikedPostsStore
import ru.kittee.plus.data.OFFICIAL_INSTANCE_ID
import ru.kittee.plus.data.UserDto
import ru.kittee.plus.data.userMessage
import ru.kittee.plus.ui.i18n.AppLocale

data class AppUiState(
    val initializing: Boolean = true,
    val instances: List<AppInstance> = emptyList(),
    val activeInstanceId: String = OFFICIAL_INSTANCE_ID,
    val config: InstanceConfig? = null,
    val configError: String? = null,
    val token: String? = null,
    val me: UserDto? = null,
    val authLoading: Boolean = false,
    val authError: String? = null,
    val authInfo: String? = null,
    val verifyEmail: String? = null,
    val verifyRequestedAt: String? = null,
    val verifyLoading: Boolean = false,
    val verifyError: String? = null,
    val verifyInfo: String? = null,
    val emailSaving: Boolean = false,
    val emailError: String? = null,
    val legalUpdates: List<LegalMeta> = emptyList()
)

class AppViewModel(private val container: AppContainer) : ViewModel() {
    private val repo: KitteeRepository = container.repository
    private val api: KitteeApi = container.api

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    private var sessionGeneration = 0L
    private var pendingCredentials: Pair<String, String>? = null
    private var startupCheckStarted = false
    private val _startupRelease = MutableStateFlow<AppRelease?>(null)
    val startupRelease = _startupRelease.asStateFlow()

    // The app ViewModel outlives the home destination and activity recreation.
    fun checkUpdatesOnce() {
        if (startupCheckStarted) return
        startupCheckStarted = true
        viewModelScope.launch {
            try {
                val release = api.latestRelease() ?: return@launch
                if (BuildConfig.RELEASE_TAG != "dev" && release.tag != BuildConfig.RELEASE_TAG) {
                    _startupRelease.value = release
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Manual checks in settings report network errors.
            }
        }
    }

    fun dismissStartupRelease() {
        _startupRelease.value = null
    }

    init {
        repo.onUnauthorized = { instanceId, token ->
            viewModelScope.launch {
                if (instanceId == repo.activeId() && token == _state.value.token) handleSessionExpired()
            }
        }
        bootstrap()
    }

    private fun bootstrap() {
        viewModelScope.launch {
            _state.update { it.copy(initializing = true) }
            var config: InstanceConfig? = null
            var configError: String? = null
            try {
                config = api.fetchConfig(repo.activeInstance().url)
                applyConfigToInstance(config)
            } catch (e: Exception) {
                configError = e.userMessage()
            }

            val token = repo.token()
            var me: UserDto? = null
            var authError: String? = null
            if (token != null) {
                try {
                    me = api.me()
                } catch (e: ApiException) {
                    if (e.status == 401) {
                        repo.clearToken()
                    } else {
                        authError = e.userMessage()
                    }
                } catch (e: Exception) {
                    authError = e.userMessage()
                }
            }
            val finalToken = if (me != null) token else null
            _state.update {
                it.copy(
                    initializing = false,
                    instances = repo.instances(),
                    activeInstanceId = repo.activeId(),
                    config = config,
                    configError = configError,
                    token = finalToken,
                    me = me,
                    authError = authError
                )
            }
        }
    }

    private fun applyConfigToInstance(config: InstanceConfig) {
        val active = repo.activeInstance()
        val updated = active.copy(
            apiBase = config.apiBase.ifBlank { active.apiBase },
            official = config.officialInstance,
            kvSupported = config.kvSupported
        )
        if (updated != active) repo.updateInstance(updated)
    }

    fun refreshConfig() {
        viewModelScope.launch {
            val generation = sessionGeneration
            _state.update { it.copy(configError = null) }
            try {
                val config = api.fetchConfig(repo.activeInstance().url)
                if (generation != sessionGeneration) return@launch
                applyConfigToInstance(config)
                _state.update {
                    it.copy(
                        config = config,
                        instances = repo.instances(),
                        activeInstanceId = repo.activeId()
                    )
                }
            } catch (e: Exception) {
                if (generation != sessionGeneration) return@launch
                _state.update { it.copy(configError = e.userMessage()) }
            }
        }
    }

    /**
     * Проверяет, менялись ли политика конфиденциальности или условия использования
     * на активном инстансе. При первом запуске просто запоминает актуальные даты,
     * при изменении — показывает оповещение.
     */
    fun refreshLegal() {
        viewModelScope.launch {
            val instanceId = repo.activeId()
            val docs = try {
                api.legalList()
            } catch (_: Exception) {
                return@launch
            }
            if (instanceId != repo.activeId()) return@launch
            val seen = LegalPrefs.loadSeen(container.appContext, instanceId, docs)
            val merged = LegalPrefs.mergeBaseline(seen, docs)
            val added = merged.filter { (docId, date) -> seen[docId] != date }
            LegalPrefs.saveSeen(container.appContext, instanceId, added)
            val updates = LegalPrefs.findUpdates(docs, seen)
            _state.update { current ->
                if (current.activeInstanceId == instanceId) {
                    current.copy(legalUpdates = updates)
                } else {
                    current
                }
            }
        }
    }

    /** Пользователь ознакомился с обновлёнными документами — больше не показываем оповещение. */
    fun acknowledgeLegalUpdates() {
        val updates = _state.value.legalUpdates
        if (updates.isEmpty()) return
        LegalPrefs.saveSeen(
            container.appContext,
            repo.activeId(),
            LegalPrefs.currentDates(updates)
        )
        _state.update { it.copy(legalUpdates = emptyList()) }
    }

    fun selectInstance(instanceId: String) {
        if (instanceId == repo.activeId()) return
        viewModelScope.launch {
            val generation = ++sessionGeneration
            repo.setActive(instanceId)
            LikedPostsStore.clear()
            pendingCredentials = null
            val newToken = repo.token()
            _state.update {
                it.copy(
                    activeInstanceId = repo.activeId(),
                    authLoading = false,
                    config = null,
                    configError = null,
                    token = newToken,
                    me = null,
                    authError = null,
                    authInfo = null,
                    verifyEmail = null,
                    verifyRequestedAt = null,
                    verifyLoading = false,
                    verifyError = null,
                    verifyInfo = null,
                    emailSaving = false,
                    emailError = null,
                    legalUpdates = emptyList()
                )
            }
            refreshConfig()
            refreshLegal()
            if (newToken != null) {
                try {
                    val me = api.me()
                    if (generation != sessionGeneration) return@launch
                    _state.update { it.copy(token = newToken, me = me, authError = null) }
                } catch (e: ApiException) {
                    if (generation != sessionGeneration) return@launch
                    if (e.status == 401) repo.clearToken()
                    _state.update {
                        it.copy(
                            token = null,
                            me = null,
                            authError = if (e.status == 401) AppLocale.get(R.string.app_session_expired) else e.userMessage()
                        )
                    }
                } catch (e: Exception) {
                    if (generation != sessionGeneration) return@launch
                    _state.update { it.copy(token = null, me = null, authError = e.userMessage()) }
                }
            }
        }
    }

    fun addInstance(name: String, rawUrl: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                val cleanUrl = rawUrl.trim().trimEnd('/')
                val config = api.fetchConfig(cleanUrl)
                val host = cleanUrl.substringAfter("://").substringBefore("/")
                val instance = AppInstance(
                    id = repo.newCustomInstanceId(),
                    name = name.trim().ifBlank { config.instanceName.ifBlank { host } },
                    url = cleanUrl,
                    apiBase = config.apiBase.ifBlank { "/api/v1" },
                    official = config.officialInstance,
                    kvSupported = config.kvSupported
                )
                repo.addInstance(instance)
                _state.update { it.copy(instances = repo.instances()) }
            }
            onResult(result.map { Unit })
        }
    }

    fun removeInstance(instanceId: String) {
        if (instanceId == OFFICIAL_INSTANCE_ID) return
        if (instanceId == repo.activeId()) selectInstance(OFFICIAL_INSTANCE_ID)
        repo.removeInstance(instanceId)
        _state.update { it.copy(instances = repo.instances()) }
    }

    fun clearAuthFeedback() {
        _state.update { it.copy(authError = null, authInfo = null) }
    }

    fun login(identifier: String, password: String) {
        viewModelScope.launch { performLogin(identifier.trim(), password) }
    }

    private suspend fun performLogin(identifier: String, password: String) {
        val instance = repo.activeInstance()
        val generation = sessionGeneration
        _state.update { it.copy(authLoading = true, authError = null, authInfo = null) }
        try {
            val response = api.login(identifier, password)
            if (generation != sessionGeneration) return
            if (response.token.isBlank()) {
                throw ApiException(0, AppLocale.get(R.string.app_server_no_token), null)
            }
            val me = try {
                api.loginProfile(instance, response.token)
            } catch (e: Exception) {
                if (e is ApiException && e.status == 401) throw e
                response.user ?: throw e
            }
            if (generation != sessionGeneration) return
            repo.saveToken(instance.id, response.token)
            pendingCredentials = null
            _state.update {
                it.copy(
                    authLoading = false,
                    token = response.token,
                    me = me,
                    authError = null,
                    authInfo = null,
                    verifyEmail = null,
                    verifyRequestedAt = null,
                    verifyLoading = false,
                    verifyError = null,
                    verifyInfo = null,
                    emailError = null
                )
            }
        } catch (e: ApiException) {
            if (generation != sessionGeneration) return
            if (e.code == "email_not_verified") {
                pendingCredentials = identifier to password
                val emailGuess = if (identifier.contains("@")) identifier else ""
                var requestedAt: String? = null
                if (emailGuess.isNotBlank()) {
                    runCatching { api.checkVerifyNeed(emailGuess) }
                        .onSuccess { if (it.needVerify) requestedAt = it.verificationRequestedAt }
                }
                if (generation != sessionGeneration) return
                _state.update {
                    it.copy(
                        authLoading = false,
                        authError = null,
                        verifyEmail = emailGuess,
                        verifyRequestedAt = requestedAt,
                        verifyLoading = false,
                        verifyError = null,
                        verifyInfo = if (requestedAt != null) {
                            AppLocale.get(R.string.app_verify_sent_to, emailGuess)
                        } else {
                            AppLocale.get(R.string.app_verify_needed)
                        }
                    )
                }
            } else {
                showLoginError(e)
            }
        } catch (e: Exception) {
            if (generation != sessionGeneration) return
            showLoginError(e)
        }
    }

    private fun showLoginError(error: Exception) {
        pendingCredentials = null
        _state.update {
            it.copy(
                authLoading = false,
                authError = error.userMessage(),
                verifyEmail = null,
                verifyLoading = false,
                verifyInfo = null
            )
        }
    }

    fun register(email: String, login: String, password: String) {
        viewModelScope.launch {
            val generation = sessionGeneration
            _state.update { it.copy(authLoading = true, authError = null, authInfo = null) }
            try {
                api.register(email.trim(), login.trim(), password)
                if (generation != sessionGeneration) return@launch
                _state.update { it.copy(authInfo = AppLocale.get(R.string.app_account_created)) }
                performLogin(login.trim(), password)
            } catch (e: Exception) {
                if (generation != sessionGeneration) return@launch
                _state.update { it.copy(authLoading = false, authError = e.userMessage()) }
            }
        }
    }

    fun resendVerification(email: String) {
        viewModelScope.launch {
            val generation = sessionGeneration
            _state.update { it.copy(verifyLoading = true, verifyError = null) }
            try {
                api.resendVerification(email.trim())
                if (generation != sessionGeneration) return@launch
                _state.update {
                    it.copy(
                        verifyLoading = false,
                        verifyEmail = email.trim(),
                        verifyRequestedAt = java.time.Instant.now().toString(),
                        verifyInfo = AppLocale.get(R.string.app_verify_resent)
                    )
                }
            } catch (e: Exception) {
                if (generation != sessionGeneration) return@launch
                _state.update { it.copy(verifyLoading = false, verifyError = e.userMessage()) }
            }
        }
    }

    fun checkVerificationStatus(email: String) {
        viewModelScope.launch {
            val generation = sessionGeneration
            _state.update { it.copy(verifyLoading = true, verifyError = null) }
            try {
                val result = api.checkVerifyNeed(email.trim().ifBlank { null })
                if (generation != sessionGeneration) return@launch
                if (result.needVerify) {
                    _state.update {
                        it.copy(
                            verifyLoading = false,
                            verifyEmail = email.trim(),
                            verifyRequestedAt = result.verificationRequestedAt,
                            verifyInfo = AppLocale.get(R.string.app_verify_not_confirmed)
                        )
                    }
                } else {
                    val creds = pendingCredentials
                    if (creds != null) {
                        _state.update {
                            it.copy(
                                verifyLoading = false,
                                verifyError = null,
                                verifyInfo = AppLocale.get(R.string.app_email_confirmed_signing_in)
                            )
                        }
                        performLogin(creds.first, creds.second)
                    } else {
                        _state.update {
                            it.copy(
                                verifyLoading = false,
                                verifyEmail = null,
                                verifyRequestedAt = null,
                                verifyError = null,
                                verifyInfo = null,
                                authInfo = AppLocale.get(R.string.app_email_confirmed_sign_in)
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                if (generation != sessionGeneration) return@launch
                _state.update { it.copy(verifyLoading = false, verifyError = e.userMessage()) }
            }
        }
    }

    fun backToLogin() {
        pendingCredentials = null
        _state.update {
            it.copy(
                verifyEmail = null,
                verifyRequestedAt = null,
                verifyLoading = false,
                verifyError = null,
                verifyInfo = null
            )
        }
    }

    /** Обработка deep link подтверждения почты (kitteeplus://verify?token=...). */
    fun handleVerifyToken(token: String) {
        if (token.isBlank()) return
        viewModelScope.launch {
            val generation = sessionGeneration
            _state.update { it.copy(verifyLoading = true, verifyError = null) }
            try {
                api.verifyEmail(token)
                if (generation != sessionGeneration) return@launch
                val creds = pendingCredentials
                when {
                    _state.value.token != null -> {
                        refreshMeInternal()
                        if (generation != sessionGeneration) return@launch
                        _state.update {
                            it.copy(
                                verifyLoading = false,
                                verifyEmail = null,
                                verifyRequestedAt = null,
                                verifyInfo = null,
                                authInfo = AppLocale.get(R.string.app_email_confirmed)
                            )
                        }
                    }
                    creds != null -> {
                        _state.update {
                            it.copy(verifyInfo = AppLocale.get(R.string.app_email_confirmed_signing_in))
                        }
                        performLogin(creds.first, creds.second)
                    }
                    else -> {
                        _state.update {
                            it.copy(
                                verifyLoading = false,
                                verifyEmail = null,
                                verifyRequestedAt = null,
                                verifyError = null,
                                verifyInfo = null,
                                authInfo = AppLocale.get(R.string.app_email_confirmed_sign_in)
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                if (generation != sessionGeneration) return@launch
                _state.update {
                    it.copy(
                        verifyLoading = false,
                        verifyError = e.userMessage(),
                        authError = if (it.verifyEmail == null) e.userMessage() else it.authError
                    )
                }
            }
        }
    }

    fun submitEmail(email: String) {
        viewModelScope.launch {
            val generation = sessionGeneration
            _state.update { it.copy(emailSaving = true, emailError = null) }
            try {
                api.submitEmail(email.trim())
                if (generation != sessionGeneration) return@launch
                refreshMeInternal()
                if (generation != sessionGeneration) return@launch
                _state.update {
                    it.copy(
                        emailSaving = false,
                        emailError = null,
                        authInfo = AppLocale.get(R.string.app_verify_sent_to, email.trim()),
                        me = it.me?.copy(
                            email = email.trim(),
                            emailMissing = false,
                            emailVerified = false
                        )
                    )
                }
            } catch (e: Exception) {
                if (generation != sessionGeneration) return@launch
                _state.update { it.copy(emailSaving = false, emailError = e.userMessage()) }
            }
        }
    }

    fun refreshMe(onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            refreshMeInternal()
            onDone?.invoke()
        }
    }

    private suspend fun refreshMeInternal() {
        val generation = sessionGeneration
        runCatching { api.me() }.onSuccess { me ->
            if (generation != sessionGeneration) return
            _state.update { it.copy(me = me) }
        }
    }

    fun updateDisplayName(name: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val generation = sessionGeneration
            val result = runCatching {
                api.updateMe(name.trim())
                if (generation != sessionGeneration) return@launch
                refreshMeInternal()
            }
            onResult(result.map { Unit })
        }
    }

    fun changeEmail(email: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val generation = sessionGeneration
            val result = runCatching {
                api.submitEmail(email.trim())
                if (generation != sessionGeneration) return@launch
                refreshMeInternal()
            }
            onResult(result.map { Unit })
        }
    }

    fun changePassword(current: String, newPassword: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { api.changePassword(current, newPassword) }
            onResult(result.map { Unit })
        }
    }

    fun logout() {
        sessionGeneration++
        repo.clearToken()
        LikedPostsStore.clear()
        pendingCredentials = null
        _state.update {
            it.copy(
                token = null,
                me = null,
                verifyEmail = null,
                verifyRequestedAt = null,
                verifyLoading = false,
                verifyError = null,
                verifyInfo = null,
                authError = null,
                authInfo = null,
                emailSaving = false,
                emailError = null,
                legalUpdates = emptyList()
            )
        }
    }

    private fun handleSessionExpired() {
        if (_state.value.token == null) return
        sessionGeneration++
        repo.clearToken()
        pendingCredentials = null
        _state.update {
            it.copy(
                token = null,
                me = null,
                verifyEmail = null,
                verifyRequestedAt = null,
                verifyError = null,
                verifyInfo = null,
                authError = AppLocale.get(R.string.app_session_expired),
                authInfo = null,
                legalUpdates = emptyList()
            )
        }
    }
}

class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AppViewModel::class.java)) {
            return AppViewModel(container) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
