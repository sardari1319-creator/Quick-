package com.example.viewmodel

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.DraftMediaAttachment
import com.example.data.FirebaseRepository
import com.example.data.FolderMediaItem
import com.example.data.MediaCodec
import com.example.data.OperationType
import com.example.data.PaymentConfig
import com.example.data.PaymentRequest
import com.example.data.PhotoAsset
import com.example.data.PhotoListing
import com.example.data.SettingsStore
import com.example.data.UnlockRecord
import com.example.data.UserProfile
import com.example.data.logFirestoreError
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class StatusFeedback(
    val message: String,
    val isError: Boolean = false
)

enum class PaymentFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected")
}

enum class AdminTab {
    USERS,
    PHOTOS,
    PAYMENTS,
    SETTINGS
}

enum class UserTab {
    PHOTOS,
    PAYMENTS,
    SETTINGS
}

@Immutable
data class AppUiState(
    val isBootstrapping: Boolean = true,
    val isAdmin: Boolean = false,
    val currentUser: UserProfile? = null,
    val paymentConfig: PaymentConfig = PaymentConfig(),
    val users: List<UserProfile> = emptyList(),
    val photos: List<PhotoListing> = emptyList(),
    val payments: List<PaymentRequest> = emptyList(),
    val unlocks: List<UnlockRecord> = emptyList(),
    val loadedAssets: Map<String, PhotoAsset> = emptyMap(),
    val loadedMediaByPhoto: Map<String, List<FolderMediaItem>> = emptyMap(),
    val loadingAssetIds: Set<String> = emptySet(),
    val playableFiles: Map<String, String> = emptyMap(),
    val loadingMediaKeys: Set<String> = emptySet(),
    val uploadProgress: String? = null,
    val isBusy: Boolean = false,
    val activeAdminTab: AdminTab = AdminTab.USERS,
    val activeUserTab: UserTab = UserTab.PHOTOS,
    val adminPaymentFilter: PaymentFilter = PaymentFilter.ALL,
    val userPaymentFilter: PaymentFilter = PaymentFilter.ALL,
    val selectedPhotoForPayment: PhotoListing? = null,
    val feedback: StatusFeedback? = null,
    val settings: AppSettings = AppSettings(),
    val errorMessage: String? = null
) {
    val unlockedPhotoIds: Set<String>
        get() = unlocks.filter { it.unlocked }.map { it.photoId }.toSet()

    val pendingPaymentsCount: Int
        get() = payments.count { it.status == PaymentRequest.STATUS_PENDING }

    val pendingUsersCount: Int
        get() = users.count { !it.active && it.userId != currentUser?.userId }

    val approvedRevenueAed: Double
        get() = payments
            .filter { it.status == PaymentRequest.STATUS_APPROVED }
            .sumOf { it.amountAed }

    val weeklyApprovedPayments: List<PaymentRequest>
        get() {
            val startOfWeekMs = currentWeekStartMillis()
            return payments.filter { payment ->
                if (payment.status != PaymentRequest.STATUS_APPROVED) return@filter false
                val soldTime = (payment.updatedAt ?: payment.createdAt)?.toDate()?.time ?: return@filter false
                soldTime >= startOfWeekMs
            }
        }

    val weeklySoldCount: Int
        get() = weeklyApprovedPayments.size

    val weeklyRevenueAed: Double
        get() = weeklyApprovedPayments.sumOf { it.amountAed }
}

private fun currentWeekStartMillis(): Long {
    val cal = java.util.Calendar.getInstance()
    cal.firstDayOfWeek = java.util.Calendar.MONDAY
    cal.set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.MONDAY)
    cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
    cal.set(java.util.Calendar.MINUTE, 0)
    cal.set(java.util.Calendar.SECOND, 0)
    cal.set(java.util.Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private data class LocalUiSlice(
    val isBootstrapping: Boolean = true,
    val isAdmin: Boolean = false,
    val isBusy: Boolean = false,
    val uploadProgress: String? = null,
    val activeAdminTab: AdminTab = AdminTab.USERS,
    val activeUserTab: UserTab = UserTab.PHOTOS,
    val adminPaymentFilter: PaymentFilter = PaymentFilter.ALL,
    val userPaymentFilter: PaymentFilter = PaymentFilter.ALL,
    val selectedPhotoForPayment: PhotoListing? = null,
    val feedback: StatusFeedback? = null,
    val loadedAssets: Map<String, PhotoAsset> = emptyMap(),
    val loadedMediaByPhoto: Map<String, List<FolderMediaItem>> = emptyMap(),
    val loadingAssetIds: Set<String> = emptySet(),
    val playableFiles: Map<String, String> = emptyMap(),
    val loadingMediaKeys: Set<String> = emptySet(),
    val settings: AppSettings = AppSettings(),
    val errorMessage: String? = null
)

class AppViewModel(
    private val firebaseUser: FirebaseUser,
    private val repository: FirebaseRepository,
    private val settingsStore: SettingsStore
) : ViewModel() {

    private val localState = MutableStateFlow(
        LocalUiSlice(settings = settingsStore.load())
    )
    private val profileFlow = MutableStateFlow<UserProfile?>(null)
    private val paymentConfigFlow = MutableStateFlow(PaymentConfig())
    private val usersFlow = MutableStateFlow<List<UserProfile>>(emptyList())
    private val photosFlow = MutableStateFlow<List<PhotoListing>>(emptyList())
    private val paymentsFlow = MutableStateFlow<List<PaymentRequest>>(emptyList())
    private val unlocksFlow = MutableStateFlow<List<UnlockRecord>>(emptyList())

    private var listenersStarted = false

    val uiState: StateFlow<AppUiState> = combine(
        localState,
        profileFlow,
        paymentConfigFlow,
        usersFlow,
        photosFlow,
        paymentsFlow,
        unlocksFlow
    ) { values ->
        val local = values[0] as LocalUiSlice
        val profile = values[1] as UserProfile?
        val paymentConfig = values[2] as PaymentConfig
        @Suppress("UNCHECKED_CAST")
        val users = values[3] as List<UserProfile>
        @Suppress("UNCHECKED_CAST")
        val photos = values[4] as List<PhotoListing>
        @Suppress("UNCHECKED_CAST")
        val payments = values[5] as List<PaymentRequest>
        @Suppress("UNCHECKED_CAST")
        val unlocks = values[6] as List<UnlockRecord>

        AppUiState(
            isBootstrapping = local.isBootstrapping,
            isAdmin = local.isAdmin,
            currentUser = profile,
            paymentConfig = paymentConfig,
            users = users,
            photos = photos,
            payments = payments,
            unlocks = unlocks,
            loadedAssets = local.loadedAssets,
            loadedMediaByPhoto = local.loadedMediaByPhoto,
            loadingAssetIds = local.loadingAssetIds,
            playableFiles = local.playableFiles,
            loadingMediaKeys = local.loadingMediaKeys,
            uploadProgress = local.uploadProgress,
            isBusy = local.isBusy,
            activeAdminTab = local.activeAdminTab,
            activeUserTab = local.activeUserTab,
            adminPaymentFilter = local.adminPaymentFilter,
            userPaymentFilter = local.userPaymentFilter,
            selectedPhotoForPayment = local.selectedPhotoForPayment,
            feedback = local.feedback,
            settings = local.settings,
            errorMessage = local.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppUiState(settings = settingsStore.load())
    )

    init {
        bootstrap()
    }

    fun bootstrap() {
        viewModelScope.launch {
            localState.update { it.copy(isBootstrapping = true, errorMessage = null) }
            try {
                val isAdmin = repository.checkIsAdmin(firebaseUser)
                val profileRes = repository.ensureUserProfile(firebaseUser, isAdmin)
                profileRes.onSuccess { ensured ->
                    profileFlow.value = ensured
                }.onFailure { err ->
                    localState.update {
                        it.copy(
                            errorMessage = err.message ?: "Unable to load your profile.",
                            isBootstrapping = false
                        )
                    }
                    return@launch
                }

                localState.update { it.copy(isAdmin = isAdmin, isBootstrapping = false) }
                if (!listenersStarted) {
                    listenersStarted = true
                    startListeners(isAdmin)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                localState.update {
                    it.copy(
                        isBootstrapping = false,
                        errorMessage = e.message ?: "Could not connect. Please retry."
                    )
                }
            }
        }
    }

    private fun startListeners(isAdmin: Boolean) {
        val uid = firebaseUser.uid

        viewModelScope.launch {
            repository.observeUserProfile(uid)
                .catch { e -> logFirestoreError(e, OperationType.GET, "users/$uid") }
                .collect { profile -> if (profile != null) profileFlow.value = profile }
        }

        viewModelScope.launch {
            repository.observePaymentConfig()
                .catch { e -> logFirestoreError(e, OperationType.GET, "settings/paymentConfig") }
                .collect { cfg -> paymentConfigFlow.value = cfg }
        }

        viewModelScope.launch {
            if (isAdmin) {
                repository.observeAllPhotos()
                    .catch { e -> logFirestoreError(e, OperationType.LIST, "photos") }
                    .collect { list -> photosFlow.value = list }
            } else {
                // Merge available unsold folders + MY exclusively purchased folders!
                // Folders bought by other users vanish automatically in real time.
                combine(
                    repository.observePublishedPhotos()
                        .catch { e ->
                            logFirestoreError(e, OperationType.LIST, "photos")
                            emit(emptyList())
                        },
                    repository.observeMyPurchasedPhotos(uid)
                        .catch { e ->
                            logFirestoreError(e, OperationType.LIST, "photos/purchased")
                            emit(emptyList())
                        }
                ) { available, mine ->
                    (mine + available)
                        .distinctBy { it.id }
                        .sortedByDescending { it.soldAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                }.collect { merged ->
                    photosFlow.value = merged
                }
            }
        }

        viewModelScope.launch {
            val flow = if (isAdmin) repository.observeAllPayments() else repository.observeMyPayments(uid)
            flow.catch { e -> logFirestoreError(e, OperationType.LIST, "payments") }
                .collect { list -> paymentsFlow.value = list }
        }

        if (isAdmin) {
            viewModelScope.launch {
                repository.observeAllUsers()
                    .catch { e -> logFirestoreError(e, OperationType.LIST, "users") }
                    .collect { list -> usersFlow.value = list }
            }
        } else {
            viewModelScope.launch {
                repository.observeMyUnlocks(uid)
                    .catch { e -> logFirestoreError(e, OperationType.LIST, "unlocks") }
                    .collect { list -> unlocksFlow.value = list }
            }
        }
    }

    fun selectAdminTab(tab: AdminTab) {
        localState.update { it.copy(activeAdminTab = tab) }
    }

    fun selectUserTab(tab: UserTab) {
        localState.update { it.copy(activeUserTab = tab, selectedPhotoForPayment = null) }
    }

    fun setAdminPaymentFilter(filter: PaymentFilter) {
        localState.update { it.copy(adminPaymentFilter = filter) }
    }

    fun setUserPaymentFilter(filter: PaymentFilter) {
        localState.update { it.copy(userPaymentFilter = filter) }
    }

    fun openPaymentFlow(photo: PhotoListing) {
        localState.update { it.copy(selectedPhotoForPayment = photo) }
    }

    fun closePaymentFlow() {
        localState.update { it.copy(selectedPhotoForPayment = null) }
    }

    fun dismissFeedback() {
        localState.update { it.copy(feedback = null) }
    }

    fun showFeedback(message: String, isError: Boolean = false) {
        localState.update { it.copy(feedback = StatusFeedback(message, isError)) }
    }

    fun updateSettings(newSettings: AppSettings) {
        settingsStore.save(newSettings)
        localState.update {
            it.copy(
                settings = newSettings,
                feedback = StatusFeedback("Display settings saved.")
            )
        }
    }

    fun loadPhotoAsset(photoId: String, forceReload: Boolean = false) {
        val current = localState.value
        if (!forceReload && (current.loadedAssets.containsKey(photoId) || photoId in current.loadingAssetIds)) {
            return
        }
        viewModelScope.launch {
            localState.update { it.copy(loadingAssetIds = it.loadingAssetIds + photoId) }
            val assetRes = repository.getPhotoAsset(photoId)
            val mediaRes = repository.getFolderMedia(photoId)

            localState.update { state ->
                val updatedAssets = assetRes.getOrNull()?.let { state.loadedAssets + (photoId to it) }
                    ?: state.loadedAssets
                val updatedMedia = mediaRes.getOrNull()?.let { state.loadedMediaByPhoto + (photoId to it) }
                    ?: state.loadedMediaByPhoto
                val errFeedback = assetRes.exceptionOrNull()?.let { err ->
                    StatusFeedback(err.message ?: "Folder is locked until payment approval.", isError = true)
                } ?: state.feedback
                state.copy(
                    loadedAssets = updatedAssets,
                    loadedMediaByPhoto = updatedMedia,
                    loadingAssetIds = state.loadingAssetIds - photoId,
                    feedback = errFeedback
                )
            }
        }
    }

    fun loadPlayableMedia(context: Context, media: FolderMediaItem) {
        val key = "${media.photoId}_${media.id}"
        val current = localState.value
        if (current.playableFiles.containsKey(key) || key in current.loadingMediaKeys) {
            return
        }
        val appContext = context.applicationContext
        viewModelScope.launch {
            localState.update { it.copy(loadingMediaKeys = it.loadingMediaKeys + key) }
            try {
                val chunks = if (media.inlineBase64.isBlank() && media.chunkCount > 0) {
                    repository.getMediaChunks(media.photoId, media.id).getOrThrow()
                } else {
                    emptyList()
                }
                val file = MediaCodec.materializeMediaToCacheFile(appContext, media, chunks).getOrThrow()
                localState.update { state ->
                    state.copy(
                        playableFiles = state.playableFiles + (key to file.absolutePath),
                        loadingMediaKeys = state.loadingMediaKeys - key
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                localState.update { state ->
                    state.copy(
                        loadingMediaKeys = state.loadingMediaKeys - key,
                        feedback = StatusFeedback(
                            e.message ?: "Could not open media file.",
                            isError = true
                        )
                    )
                }
            }
        }
    }

    fun setUserActive(targetUid: String, active: Boolean) {
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true) }
            repository.setUserActive(targetUid, active)
                .onSuccess {
                    val label = if (active) "User connected and activated." else "User disconnected."
                    localState.update { it.copy(isBusy = false, feedback = StatusFeedback(label)) }
                }
                .onFailure { err ->
                    localState.update {
                        it.copy(
                            isBusy = false,
                            feedback = StatusFeedback(err.message ?: "Could not update user.", isError = true)
                        )
                    }
                }
        }
    }

    fun deleteUser(targetUid: String) {
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true) }
            repository.deleteUser(targetUid)
                .onSuccess {
                    localState.update {
                        it.copy(isBusy = false, feedback = StatusFeedback("User profile removed."))
                    }
                }
                .onFailure { err ->
                    localState.update {
                        it.copy(
                            isBusy = false,
                            feedback = StatusFeedback(err.message ?: "Could not delete user.", isError = true)
                        )
                    }
                }
        }
    }

    fun savePaymentConfig(
        botimNumber: String,
        botimName: String,
        eMoneyNumber: String,
        eMoneyName: String,
        instructions: String
    ) {
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true) }
            repository.savePaymentConfig(
                botimNumber = botimNumber,
                botimName = botimName,
                eMoneyNumber = eMoneyNumber,
                eMoneyName = eMoneyName,
                instructions = instructions
            ).onSuccess {
                localState.update {
                    it.copy(
                        isBusy = false,
                        feedback = StatusFeedback("Botim & e& money settings saved.")
                    )
                }
            }.onFailure { err ->
                localState.update {
                    it.copy(
                        isBusy = false,
                        feedback = StatusFeedback(err.message ?: "Could not save payment details.", isError = true)
                    )
                }
            }
        }
    }

    fun uploadPhotoFolder(
        title: String,
        area: String,
        priceText: String,
        locationDetails: String,
        coverImageBase64: String,
        attachments: List<DraftMediaAttachment>,
        onComplete: () -> Unit
    ) {
        val cleanTitle = title.trim()
        val price = priceText.trim().toDoubleOrNull()
        when {
            cleanTitle.isEmpty() -> {
                showFeedback("Please enter a folder title.", isError = true)
                return
            }
            price == null || price < 0.0 -> {
                showFeedback("Please enter a valid price in AED.", isError = true)
                return
            }
            coverImageBase64.isBlank() -> {
                showFeedback("Please pick at least one cover photo.", isError = true)
                return
            }
        }

        viewModelScope.launch {
            localState.update { it.copy(isBusy = true, uploadProgress = "Starting upload...") }
            repository.createPhotoFolder(
                title = cleanTitle,
                area = area.trim(),
                priceAed = price,
                locationDetails = locationDetails.trim(),
                coverImageBase64 = coverImageBase64,
                attachments = attachments,
                adminUid = firebaseUser.uid,
                onProgress = { msg -> localState.update { it.copy(uploadProgress = msg) } }
            ).onSuccess {
                localState.update {
                    it.copy(
                        isBusy = false,
                        uploadProgress = null,
                        feedback = StatusFeedback("Locked folder published with all photos, video & audio!")
                    )
                }
                onComplete()
            }.onFailure { err ->
                localState.update {
                    it.copy(
                        isBusy = false,
                        uploadProgress = null,
                        feedback = StatusFeedback(err.message ?: "Failed to publish folder.", isError = true)
                    )
                }
            }
        }
    }

    fun deletePhoto(photoId: String) {
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true) }
            repository.deletePhoto(photoId)
                .onSuccess {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            loadedAssets = it.loadedAssets - photoId,
                            loadedMediaByPhoto = it.loadedMediaByPhoto - photoId,
                            feedback = StatusFeedback("Folder deleted.")
                        )
                    }
                }
                .onFailure { err ->
                    localState.update {
                        it.copy(
                            isBusy = false,
                            feedback = StatusFeedback(err.message ?: "Failed to delete folder.", isError = true)
                        )
                    }
                }
        }
    }

    fun submitPayment(
        photo: PhotoListing,
        method: String,
        proofBase64: String,
        note: String,
        onSubmitted: () -> Unit
    ) {
        val user = profileFlow.value ?: run {
            showFeedback("Account profile is still loading. Please try again.", isError = true)
            return
        }
        if (proofBase64.isBlank()) {
            showFeedback("Please upload your payment screenshot first.", isError = true)
            return
        }

        viewModelScope.launch {
            localState.update { it.copy(isBusy = true) }
            repository.submitPayment(
                user = user,
                photo = photo,
                method = method,
                proofBase64 = proofBase64,
                note = note
            ).onSuccess {
                localState.update {
                    it.copy(
                        isBusy = false,
                        selectedPhotoForPayment = null,
                        activeUserTab = UserTab.PAYMENTS,
                        feedback = StatusFeedback("Payment submitted! Admin will approve and unlock everything inside.")
                    )
                }
                onSubmitted()
            }.onFailure { err ->
                localState.update {
                    it.copy(
                        isBusy = false,
                        feedback = StatusFeedback(err.message ?: "Could not submit payment.", isError = true)
                    )
                }
            }
        }
    }

    fun approvePayment(payment: PaymentRequest) {
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true) }
            repository.approvePaymentAndUnlock(payment)
                .onSuccess {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            feedback = StatusFeedback("Approved! Folder unlocked for ${payment.userName}.")
                        )
                    }
                }
                .onFailure { err ->
                    localState.update {
                        it.copy(
                            isBusy = false,
                            feedback = StatusFeedback(err.message ?: "Could not approve payment.", isError = true)
                        )
                    }
                }
        }
    }

    fun rejectPayment(paymentId: String) {
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true) }
            repository.rejectPayment(paymentId)
                .onSuccess {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            feedback = StatusFeedback("Payment marked as rejected.")
                        )
                    }
                }
                .onFailure { err ->
                    localState.update {
                        it.copy(
                            isBusy = false,
                            feedback = StatusFeedback(err.message ?: "Could not reject payment.", isError = true)
                        )
                    }
                }
        }
    }
}
