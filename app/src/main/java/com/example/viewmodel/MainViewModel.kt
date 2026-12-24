package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Patterns
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.AppwriteClient
import com.example.data.AppwriteException
import com.example.data.BackendConfig
import com.example.data.BackendConfigStore
import com.example.data.PaymentRequest
import com.example.data.PhotoItem
import com.example.data.PhotoLocationRepository
import com.example.data.SessionStore
import com.example.data.SettingsStore
import com.example.data.UserAccount
import com.example.data.UserProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

enum class AdminTab { USERS, PHOTOS, PAYMENTS, SETTINGS }
enum class UserTab { PHOTOS, PAYMENTS, SETTINGS }
enum class PaymentFilter { ALL, PENDING, APPROVED, REJECTED }

@Immutable
data class StatusFeedback(
    val message: String,
    val isError: Boolean
)

sealed interface SessionState {
    data object Checking : SessionState
    data object LoggedOut : SessionState
    data class Authenticated(val account: UserAccount) : SessionState
}

@Immutable
data class MainUiState(
    val session: SessionState = SessionState.Checking,
    val settings: AppSettings = AppSettings(),
    val backendConfig: BackendConfig = BackendConfig(),
    val loginMessage: StatusFeedback? = StatusFeedback("Checking saved login session…", false),
    val isLoggingIn: Boolean = false,
    val isRefreshing: Boolean = false,
    val isTestingConnection: Boolean = false,
    val isVerifyingSession: Boolean = false,
    val settingsFeedback: StatusFeedback? = null,
    val backendConfigFeedback: StatusFeedback? = null,
    val adminTab: AdminTab = AdminTab.USERS,
    val userTab: UserTab = UserTab.PHOTOS,
    val adminPaymentFilter: PaymentFilter = PaymentFilter.ALL,
    val userPaymentFilter: PaymentFilter = PaymentFilter.ALL,
    val users: List<UserProfile> = emptyList(),
    val photos: List<PhotoItem> = emptyList(),
    val adminPayments: List<PaymentRequest> = emptyList(),
    val myPayments: List<PaymentRequest> = emptyList(),
    val unlockedPhotoIds: Set<String> = emptySet(),
    val isLoadingUsers: Boolean = false,
    val isLoadingPhotos: Boolean = false,
    val isLoadingPayments: Boolean = false,
    val creatingUser: Boolean = false,
    val uploadingPhoto: Boolean = false,
    val uploadingProofForPhotoId: String? = null,
    val mutatingUserIds: Set<String> = emptySet(),
    val deletingPhotoIds: Set<String> = emptySet(),
    val mutatingPaymentIds: Set<String> = emptySet(),
    val userFeedback: StatusFeedback? = null,
    val photoFeedback: StatusFeedback? = null,
    val globalFeedback: StatusFeedback? = null
) {
    val totalUsers: Int get() = users.size
    val totalPhotos: Int get() = photos.size
    val pendingRequestsCount: Int get() = adminPayments.count { it.isPending }
    val approvedEarningsAed: Double get() = adminPayments.filter { it.isApproved }.sumOf { it.price }
    val photoById: Map<String, PhotoItem> get() = photos.associateBy { it.id }
    val userById: Map<String, UserProfile> get() = users.associateBy { it.id }
    val pendingPhotoIdsForUser: Set<String>
        get() = myPayments.filter { it.isPending }.map { it.photoId }.toSet()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val sessionStore = SessionStore(application)
    private val settingsStore = SettingsStore(application)
    private val backendConfigStore = BackendConfigStore(application)
    private val appwriteClient = AppwriteClient(sessionStore, backendConfigStore)
    private val repository = PhotoLocationRepository(
        application,
        appwriteClient,
        sessionStore,
        backendConfigStore
    )

    private val _uiState = MutableStateFlow(
        MainUiState(
            settings = settingsStore.load(),
            backendConfig = backendConfigStore.get()
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val imageOkHttpClient: OkHttpClient
        get() = repository.imageOkHttpClient

    private var pollingJob: Job? = null
    private var bannerDismissJob: Job? = null

    init {
        restoreSession()
    }

    fun restoreSession() {
        val currentSettings = _uiState.value.settings
        if (!currentSettings.keepSignedIn) {
            repository.clearLocalSession()
            _uiState.update {
                it.copy(
                    session = SessionState.LoggedOut,
                    loginMessage = StatusFeedback(
                        "Sign in with your assigned email and password.",
                        false
                    )
                )
            }
            return
        }

        val cachedAccount = repository.getCachedAccount()
        val hasCookie = repository.hasSavedSession()

        // Immediately enter dashboard when a valid saved session + profile exists
        // so the user never has to wait or log in repeatedly.
        if (hasCookie && cachedAccount != null) {
            onAuthenticated(cachedAccount, silentSessionCheck = true)
            return
        }

        if (!hasCookie) {
            _uiState.update {
                it.copy(
                    session = SessionState.LoggedOut,
                    loginMessage = StatusFeedback(
                        "Sign in with your assigned email and password.",
                        false
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    session = SessionState.Checking,
                    loginMessage = StatusFeedback("Restoring saved login session…", false)
                )
            }
            try {
                val account = repository.restoreSession()
                if (account != null) {
                    onAuthenticated(account, silentSessionCheck = false)
                } else {
                    _uiState.update {
                        it.copy(
                            session = SessionState.LoggedOut,
                            loginMessage = StatusFeedback(
                                "Your session has expired. Please sign in again.",
                                false
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        session = SessionState.LoggedOut,
                        loginMessage = StatusFeedback(
                            e.message ?: "Unable to verify session. Check your internet connection.",
                            true
                        )
                    )
                }
            }
        }
    }

    fun login(email: String, password: String, keepSignedIn: Boolean) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _uiState.update {
                it.copy(loginMessage = StatusFeedback("Please enter a valid email address.", true))
            }
            return
        }
        if (password.isEmpty()) {
            _uiState.update {
                it.copy(loginMessage = StatusFeedback("Please enter your password.", true))
            }
            return
        }

        updateSettings { it.copy(keepSignedIn = keepSignedIn) }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingIn = true, loginMessage = null) }
            try {
                val account = repository.login(trimmedEmail, password)
                onAuthenticated(account, silentSessionCheck = false)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoggingIn = false,
                        session = SessionState.LoggedOut,
                        loginMessage = StatusFeedback(
                            e.message ?: "Login failed. Please check your credentials.",
                            true
                        )
                    )
                }
            }
        }
    }

    private fun onAuthenticated(account: UserAccount, silentSessionCheck: Boolean) {
        _uiState.update {
            it.copy(
                session = SessionState.Authenticated(account),
                isLoggingIn = false,
                loginMessage = null,
                globalFeedback = null,
                userFeedback = null,
                photoFeedback = null,
                settingsFeedback = null,
                adminTab = AdminTab.USERS,
                userTab = UserTab.PHOTOS,
                isLoadingUsers = account.isAdmin,
                isLoadingPhotos = true,
                isLoadingPayments = true
            )
        }
        if (silentSessionCheck) {
            verifySessionInBackground()
        }
        refreshAll(silent = false)
        restartPolling()
    }

    private fun verifySessionInBackground() {
        viewModelScope.launch {
            try {
                val freshAccount = repository.verifyActiveSession()
                _uiState.update {
                    if (it.session is SessionState.Authenticated) {
                        it.copy(session = SessionState.Authenticated(freshAccount))
                    } else {
                        it
                    }
                }
            } catch (e: AppwriteException) {
                if (e.statusCode == 401 || e.statusCode == 403) {
                    stopPolling()
                    repository.clearLocalSession()
                    _uiState.value = MainUiState(
                        session = SessionState.LoggedOut,
                        settings = _uiState.value.settings,
                        backendConfig = _uiState.value.backendConfig,
                        loginMessage = StatusFeedback(
                            e.message,
                            true
                        )
                    )
                }
                // On transient errors (e.g. offline), keep the user logged in cleanly.
            } catch (_: Exception) {
                // Keep cached session active offline.
            }
        }
    }

    fun logout() {
        stopPolling()
        viewModelScope.launch {
            try {
                repository.logout()
            } catch (_: Exception) {
                // Local session already cleared inside client.
            }
            _uiState.value = MainUiState(
                session = SessionState.LoggedOut,
                settings = _uiState.value.settings,
                backendConfig = _uiState.value.backendConfig,
                loginMessage = StatusFeedback("You are logged out.", false)
            )
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_uiState.value.settings)
        val intervalChanged = updated.autoRefreshSeconds != _uiState.value.settings.autoRefreshSeconds
        settingsStore.save(updated)
        _uiState.update { it.copy(settings = updated) }
        if (intervalChanged && _uiState.value.session is SessionState.Authenticated) {
            restartPolling()
        }
    }

    fun verifySessionNow() {
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifyingSession = true, settingsFeedback = null) }
            try {
                val fresh = repository.verifyActiveSession()
                _uiState.update {
                    it.copy(
                        isVerifyingSession = false,
                        session = SessionState.Authenticated(fresh),
                        settingsFeedback = StatusFeedback(
                            "Session verified and active for ${fresh.email}.",
                            false
                        )
                    )
                }
            } catch (e: AppwriteException) {
                if (e.statusCode == 401 || e.statusCode == 403) {
                    stopPolling()
                    repository.clearLocalSession()
                    _uiState.value = MainUiState(
                        session = SessionState.LoggedOut,
                        settings = _uiState.value.settings,
                        backendConfig = _uiState.value.backendConfig,
                        loginMessage = StatusFeedback("Session expired. Please sign in again.", true)
                    )
                } else {
                    _uiState.update {
                        it.copy(
                            isVerifyingSession = false,
                            settingsFeedback = StatusFeedback(e.message, true)
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isVerifyingSession = false,
                        settingsFeedback = StatusFeedback(
                            e.message ?: "Unable to reach server right now.",
                            true
                        )
                    )
                }
            }
        }
    }

    fun testConnection() {
        testBackendConfig(
            endpoint = _uiState.value.backendConfig.endpoint,
            projectId = _uiState.value.backendConfig.projectId,
            apiKey = _uiState.value.backendConfig.apiKey,
            forModal = false
        )
    }

    fun testBackendConfig(
        endpoint: String,
        projectId: String,
        apiKey: String,
        forModal: Boolean = true
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isTestingConnection = true,
                    settingsFeedback = if (forModal) it.settingsFeedback else null,
                    backendConfigFeedback = if (forModal) null else it.backendConfigFeedback
                )
            }
            val draft = BackendConfig.validate(endpoint, projectId, apiKey)
            val result = draft.fold(
                onSuccess = { repository.testBackendConnection(it) },
                onFailure = { Result.failure(it) }
            )
            val feedback = result.fold(
                onSuccess = { msg -> StatusFeedback(msg, false) },
                onFailure = { err ->
                    StatusFeedback(
                        err.message ?: "Cannot reach Appwrite. Check your Endpoint, Project ID, and internet connection.",
                        true
                    )
                }
            )
            _uiState.update {
                it.copy(
                    isTestingConnection = false,
                    settingsFeedback = if (forModal) it.settingsFeedback else feedback,
                    backendConfigFeedback = if (forModal) feedback else it.backendConfigFeedback
                )
            }
        }
    }

    fun saveBackendConfig(
        endpoint: String,
        projectId: String,
        apiKey: String,
        onSuccess: (sessionCleared: Boolean) -> Unit = {}
    ) {
        val validated = BackendConfig.validate(endpoint, projectId, apiKey).getOrElse { err ->
            _uiState.update {
                it.copy(
                    backendConfigFeedback = StatusFeedback(
                        err.message ?: "Invalid Appwrite configuration.",
                        true
                    )
                )
            }
            return
        }

        val previous = _uiState.value.backendConfig
        val serverChanged = !previous.endpoint.equals(validated.endpoint, ignoreCase = true) ||
            previous.projectId != validated.projectId
        val wasAuthenticated = _uiState.value.session is SessionState.Authenticated

        try {
            repository.saveBackendConfig(validated)
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    backendConfigFeedback = StatusFeedback(
                        e.message ?: "Failed to encrypt and save configuration.",
                        true
                    )
                )
            }
            return
        }

        if (serverChanged && wasAuthenticated) {
            stopPolling()
            repository.clearLocalSession()
            _uiState.value = MainUiState(
                session = SessionState.LoggedOut,
                settings = _uiState.value.settings,
                backendConfig = validated,
                loginMessage = StatusFeedback(
                    "Appwrite server updated to ${validated.host}. Please sign in again.",
                    false
                )
            )
            onSuccess(true)
        } else {
            val msg = if (validated.hasApiKey) {
                "Appwrite settings saved. API key encrypted on device."
            } else {
                "Appwrite settings saved."
            }
            _uiState.update {
                it.copy(
                    backendConfig = validated,
                    backendConfigFeedback = StatusFeedback(msg, false),
                    settingsFeedback = if (wasAuthenticated) StatusFeedback(msg, false) else it.settingsFeedback,
                    loginMessage = if (!wasAuthenticated) StatusFeedback(msg, false) else it.loginMessage
                )
            }
            onSuccess(false)
        }
    }

    fun clearBackendApiKey() {
        repository.clearBackendApiKey()
        val updated = repository.getBackendConfig()
        _uiState.update {
            it.copy(
                backendConfig = updated,
                backendConfigFeedback = StatusFeedback("Stored API key removed from device.", false),
                settingsFeedback = if (it.session is SessionState.Authenticated) {
                    StatusFeedback("Stored API key removed from device.", false)
                } else {
                    it.settingsFeedback
                }
            )
        }
    }

    fun resetBackendConfig(onReset: (sessionCleared: Boolean) -> Unit = {}) {
        val previous = _uiState.value.backendConfig
        val wasAuthenticated = _uiState.value.session is SessionState.Authenticated
        val defaults = repository.resetBackendConfig()
        val serverChanged = !previous.endpoint.equals(defaults.endpoint, ignoreCase = true) ||
            previous.projectId != defaults.projectId

        if (serverChanged && wasAuthenticated) {
            stopPolling()
            repository.clearLocalSession()
            _uiState.value = MainUiState(
                session = SessionState.LoggedOut,
                settings = _uiState.value.settings,
                backendConfig = defaults,
                loginMessage = StatusFeedback(
                    "Appwrite settings reset to defaults. Please sign in again.",
                    false
                )
            )
            onReset(true)
        } else {
            _uiState.update {
                it.copy(
                    backendConfig = defaults,
                    backendConfigFeedback = StatusFeedback("Reset to default Appwrite settings.", false),
                    settingsFeedback = if (wasAuthenticated) {
                        StatusFeedback("Reset to default Appwrite settings.", false)
                    } else {
                        it.settingsFeedback
                    },
                    loginMessage = if (!wasAuthenticated) {
                        StatusFeedback("Reset to default Appwrite settings.", false)
                    } else {
                        it.loginMessage
                    }
                )
            }
            onReset(false)
        }
    }

    fun clearBackendConfigFeedback() {
        _uiState.update { it.copy(backendConfigFeedback = null) }
    }

    fun showSettingsFeedback(message: String, isError: Boolean = false) {
        _uiState.update { it.copy(settingsFeedback = StatusFeedback(message, isError)) }
    }

    fun selectAdminTab(tab: AdminTab) {
        _uiState.update { it.copy(adminTab = tab, settingsFeedback = null) }
    }

    fun selectUserTab(tab: UserTab) {
        _uiState.update { it.copy(userTab = tab, settingsFeedback = null) }
    }

    fun setAdminPaymentFilter(filter: PaymentFilter) {
        _uiState.update { it.copy(adminPaymentFilter = filter) }
    }

    fun setUserPaymentFilter(filter: PaymentFilter) {
        _uiState.update { it.copy(userPaymentFilter = filter) }
    }

    fun dismissGlobalFeedback() {
        bannerDismissJob?.cancel()
        _uiState.update { it.copy(globalFeedback = null) }
    }

    private fun postGlobalFeedback(message: String, isError: Boolean) {
        bannerDismissJob?.cancel()
        _uiState.update { it.copy(globalFeedback = StatusFeedback(message, isError)) }
        if (_uiState.value.settings.autoDismissBanners && !isError) {
            bannerDismissJob = viewModelScope.launch {
                delay(4_000L)
                _uiState.update { it.copy(globalFeedback = null) }
            }
        }
    }

    fun startPolling() {
        if (pollingJob?.isActive == true) return
        restartPolling()
    }

    private fun restartPolling() {
        pollingJob?.cancel()
        pollingJob = null
        val intervalSeconds = _uiState.value.settings.autoRefreshSeconds
        if (intervalSeconds <= 0) return
        if (_uiState.value.session !is SessionState.Authenticated) return
        pollingJob = viewModelScope.launch {
            while (isActive) {
                delay(intervalSeconds * 1000L)
                if (_uiState.value.session is SessionState.Authenticated) {
                    refreshAll(silent = true)
                } else {
                    break
                }
            }
        }
    }

    fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    fun refreshAll(silent: Boolean = false) {
        val account = (_uiState.value.session as? SessionState.Authenticated)?.account ?: return
        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(isRefreshing = true) }
            }
            try {
                coroutineScope {
                    val photosJob = async { repository.fetchPhotos() }
                    val unlocksJob = async { repository.fetchUnlockedPhotoIds(account.id) }
                    if (account.isAdmin) {
                        val usersJob = async { repository.fetchUsers() }
                        val paymentsJob = async { repository.fetchAllPayments() }
                        val users = usersJob.await()
                        val photos = photosJob.await()
                        val payments = paymentsJob.await()
                        val unlocks = unlocksJob.await()
                        _uiState.update {
                            it.copy(
                                users = users,
                                photos = photos,
                                adminPayments = payments,
                                unlockedPhotoIds = unlocks,
                                isLoadingUsers = false,
                                isLoadingPhotos = false,
                                isLoadingPayments = false,
                                isRefreshing = false
                            )
                        }
                    } else {
                        val myPaymentsJob = async { repository.fetchMyPayments(account.id) }
                        val photos = photosJob.await()
                        val myPayments = myPaymentsJob.await()
                        val unlocks = unlocksJob.await()
                        _uiState.update {
                            it.copy(
                                photos = photos,
                                myPayments = myPayments,
                                unlockedPhotoIds = unlocks,
                                isLoadingPhotos = false,
                                isLoadingPayments = false,
                                isRefreshing = false
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingUsers = false,
                        isLoadingPhotos = false,
                        isLoadingPayments = false,
                        isRefreshing = false
                    )
                }
                if (!silent) {
                    postGlobalFeedback(e.message ?: "Failed to refresh data.", true)
                }
            }
        }
    }

    fun createUser(name: String, email: String, password: String, onSuccess: () -> Unit) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _uiState.update {
                it.copy(userFeedback = StatusFeedback("Enter a valid email address.", true))
            }
            return
        }
        if (password.length < 6) {
            _uiState.update {
                it.copy(
                    userFeedback = StatusFeedback(
                        "Temporary password must be at least 6 characters.",
                        true
                    )
                )
            }
            return
        }

        val adminUserId = (_uiState.value.session as? SessionState.Authenticated)?.account?.id.orEmpty()
        viewModelScope.launch {
            _uiState.update { it.copy(creatingUser = true, userFeedback = null) }
            try {
                repository.createUser(name, trimmedEmail, password, adminUserId)
                val updatedUsers = repository.fetchUsers()
                _uiState.update {
                    it.copy(
                        creatingUser = false,
                        users = updatedUsers,
                        userFeedback = StatusFeedback("User created successfully.", false)
                    )
                }
                onSuccess()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        creatingUser = false,
                        userFeedback = StatusFeedback(e.message ?: "Failed to create user.", true)
                    )
                }
            }
        }
    }

    fun toggleUserStatus(user: UserProfile) {
        val targetActive = !user.active
        viewModelScope.launch {
            _uiState.update { it.copy(mutatingUserIds = it.mutatingUserIds + user.id) }
            try {
                repository.setUserStatus(user.id, targetActive)
                val updatedUsers = repository.fetchUsers()
                _uiState.update {
                    it.copy(
                        users = updatedUsers,
                        mutatingUserIds = it.mutatingUserIds - user.id
                    )
                }
                postGlobalFeedback(if (targetActive) "User activated." else "User deactivated.", false)
            } catch (e: Exception) {
                _uiState.update { it.copy(mutatingUserIds = it.mutatingUserIds - user.id) }
                postGlobalFeedback(e.message ?: "Failed to update user status.", true)
            }
        }
    }

    fun deleteUser(user: UserProfile) {
        viewModelScope.launch {
            _uiState.update { it.copy(mutatingUserIds = it.mutatingUserIds + user.id) }
            try {
                repository.deleteUser(user.id)
                val updatedUsers = repository.fetchUsers()
                _uiState.update {
                    it.copy(
                        users = updatedUsers,
                        mutatingUserIds = it.mutatingUserIds - user.id
                    )
                }
                postGlobalFeedback("User deleted.", false)
            } catch (e: Exception) {
                _uiState.update { it.copy(mutatingUserIds = it.mutatingUserIds - user.id) }
                postGlobalFeedback(e.message ?: "Failed to delete user.", true)
            }
        }
    }

    fun uploadPhoto(
        name: String,
        location: String,
        priceText: String,
        uri: Uri?,
        onSuccess: () -> Unit
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty() || uri == null) {
            _uiState.update {
                it.copy(
                    photoFeedback = StatusFeedback("Enter a photo name and choose an image.", true)
                )
            }
            return
        }
        val price = priceText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull() ?: 0.0
        if (price < 0.0) {
            _uiState.update {
                it.copy(photoFeedback = StatusFeedback("Price must be zero or greater.", true))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(uploadingPhoto = true, photoFeedback = null) }
            try {
                repository.uploadPhoto(trimmedName, location, price, uri)
                val updatedPhotos = repository.fetchPhotos()
                _uiState.update {
                    it.copy(
                        uploadingPhoto = false,
                        photos = updatedPhotos,
                        photoFeedback = StatusFeedback("Photo uploaded successfully.", false)
                    )
                }
                onSuccess()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        uploadingPhoto = false,
                        photoFeedback = StatusFeedback(e.message ?: "Photo upload failed.", true)
                    )
                }
            }
        }
    }

    fun deletePhoto(photo: PhotoItem) {
        viewModelScope.launch {
            _uiState.update { it.copy(deletingPhotoIds = it.deletingPhotoIds + photo.id) }
            try {
                repository.deletePhoto(photo)
                val updatedPhotos = repository.fetchPhotos()
                _uiState.update {
                    it.copy(
                        photos = updatedPhotos,
                        deletingPhotoIds = it.deletingPhotoIds - photo.id
                    )
                }
                postGlobalFeedback("Photo deleted.", false)
            } catch (e: Exception) {
                _uiState.update { it.copy(deletingPhotoIds = it.deletingPhotoIds - photo.id) }
                postGlobalFeedback(e.message ?: "Failed to delete photo.", true)
            }
        }
    }

    fun approvePayment(payment: PaymentRequest) {
        val account = (_uiState.value.session as? SessionState.Authenticated)?.account
        viewModelScope.launch {
            _uiState.update { it.copy(mutatingPaymentIds = it.mutatingPaymentIds + payment.id) }
            try {
                repository.approvePayment(payment.id, account?.id.orEmpty())
                val updatedPayments = repository.fetchAllPayments()
                val updatedPhotos = repository.fetchPhotos()
                val updatedUnlocks = account?.let { repository.fetchUnlockedPhotoIds(it.id) }
                    ?: _uiState.value.unlockedPhotoIds
                _uiState.update {
                    it.copy(
                        adminPayments = updatedPayments,
                        photos = updatedPhotos,
                        unlockedPhotoIds = updatedUnlocks,
                        mutatingPaymentIds = it.mutatingPaymentIds - payment.id
                    )
                }
                postGlobalFeedback("Payment approved and photo unlocked.", false)
            } catch (e: Exception) {
                _uiState.update { it.copy(mutatingPaymentIds = it.mutatingPaymentIds - payment.id) }
                postGlobalFeedback(e.message ?: "Failed to approve payment.", true)
            }
        }
    }

    fun rejectPayment(payment: PaymentRequest) {
        viewModelScope.launch {
            _uiState.update { it.copy(mutatingPaymentIds = it.mutatingPaymentIds + payment.id) }
            try {
                repository.rejectPayment(payment.id)
                val updatedPayments = repository.fetchAllPayments()
                _uiState.update {
                    it.copy(
                        adminPayments = updatedPayments,
                        mutatingPaymentIds = it.mutatingPaymentIds - payment.id
                    )
                }
                postGlobalFeedback("Payment request rejected.", false)
            } catch (e: Exception) {
                _uiState.update { it.copy(mutatingPaymentIds = it.mutatingPaymentIds - payment.id) }
                postGlobalFeedback(e.message ?: "Failed to reject payment.", true)
            }
        }
    }

    fun submitPaymentProof(photo: PhotoItem, uri: Uri) {
        val account = (_uiState.value.session as? SessionState.Authenticated)?.account ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(uploadingProofForPhotoId = photo.id) }
            try {
                repository.submitPaymentProof(account.id, photo, uri)
                val myPayments = repository.fetchMyPayments(account.id)
                val adminPayments = if (account.isAdmin) {
                    repository.fetchAllPayments()
                } else {
                    _uiState.value.adminPayments
                }
                _uiState.update {
                    it.copy(
                        uploadingProofForPhotoId = null,
                        myPayments = myPayments,
                        adminPayments = adminPayments
                    )
                }
                postGlobalFeedback("Payment proof submitted. Admin approval is pending.", false)
            } catch (e: Exception) {
                _uiState.update { it.copy(uploadingProofForPhotoId = null) }
                postGlobalFeedback(e.message ?: "Failed to upload payment proof.", true)
            }
        }
    }

    override fun onCleared() {
        stopPolling()
        bannerDismissJob?.cancel()
        super.onCleared()
    }
}
