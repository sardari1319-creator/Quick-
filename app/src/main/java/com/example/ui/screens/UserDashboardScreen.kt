package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.AppSettings
import com.example.data.PhotoItem
import com.example.data.UserAccount
import com.example.ui.components.EmptyVaultCard
import com.example.ui.components.FeedbackBanner
import com.example.ui.components.FullscreenPhotoDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.MidnightBackdrop
import com.example.ui.components.StatusPill
import com.example.ui.components.formatAed
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MidnightBgDeep
import com.example.ui.theme.MidnightCardElevated
import com.example.viewmodel.MainUiState
import com.example.viewmodel.PaymentFilter
import com.example.viewmodel.UserTab

private data class UserNavItem(
    val tab: UserTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun UserDashboardScreen(
    account: UserAccount,
    state: MainUiState,
    onSelectTab: (UserTab) -> Unit,
    onRefresh: () -> Unit,
    onDismissGlobalFeedback: () -> Unit,
    onSubmitPaymentProof: (PhotoItem, Uri) -> Unit,
    onPaymentFilterChange: (PaymentFilter) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onVerifySession: () -> Unit,
    onTestConnection: () -> Unit,
    onTestBackendConfig: (endpoint: String, projectId: String, apiKey: String) -> Unit,
    onSaveBackendConfig: (endpoint: String, projectId: String, apiKey: String, onSaved: (Boolean) -> Unit) -> Unit,
    onClearBackendApiKey: () -> Unit,
    onResetBackendConfig: (onResetDone: (Boolean) -> Unit) -> Unit,
    onDismissBackendConfigFeedback: () -> Unit,
    onShowSettingsFeedback: (String, Boolean) -> Unit,
    onLogout: () -> Unit
) {
    var viewerState by remember { mutableStateOf<Pair<String, String>?>(null) }
    var targetPhotoForProof by remember { mutableStateOf<PhotoItem?>(null) }

    BackHandler(enabled = state.userTab != UserTab.PHOTOS && viewerState == null) {
        onSelectTab(UserTab.PHOTOS)
    }

    val proofPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val photo = targetPhotoForProof
        targetPhotoForProof = null
        if (uri != null && photo != null) {
            onSubmitPaymentProof(photo, uri)
        }
    }

    viewerState?.let { (title, url) ->
        FullscreenPhotoDialog(
            title = title,
            imageUrl = url,
            onDismiss = { viewerState = null }
        )
    }

    val navItems = remember {
        listOf(
            UserNavItem(UserTab.PHOTOS, "Photos", Icons.Rounded.PhotoLibrary, Icons.Outlined.PhotoLibrary, "user_nav_photos"),
            UserNavItem(UserTab.PAYMENTS, "Payments", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "user_nav_payments"),
            UserNavItem(UserTab.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "user_nav_settings")
        )
    }

    MidnightBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    DashboardTopBar(
                        title = "Welcome ${account.name.ifBlank { account.email }}",
                        subtitle = "User dashboard",
                        badgeText = stringResource(R.string.user_badge),
                        badgeColor = AppTheme.extended.info,
                        isRefreshing = state.isRefreshing,
                        onRefresh = onRefresh,
                        onOpenSettings = { onSelectTab(UserTab.SETTINGS) },
                        showSettingsIcon = state.userTab != UserTab.SETTINGS
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = AppTheme.extended.headerSurface.copy(alpha = 0.96f),
                            windowInsets = WindowInsets.navigationBars,
                            tonalElevation = 8.dp
                        ) {
                            navItems.forEach { item ->
                                val selected = state.userTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onSelectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        unselectedIconColor = AppTheme.extended.textMuted,
                                        unselectedTextColor = AppTheme.extended.textMuted
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = AppTheme.extended.headerSurface.copy(alpha = 0.96f),
                            modifier = Modifier
                                .fillMaxHeight()
                                .navigationBarsPadding()
                        ) {
                            Spacer(modifier = Modifier.weight(0.15f))
                            navItems.forEach { item ->
                                val selected = state.userTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { onSelectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        unselectedIconColor = AppTheme.extended.textMuted,
                                        unselectedTextColor = AppTheme.extended.textMuted
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                        ) {
                            if (state.globalFeedback != null && state.userTab != UserTab.SETTINGS) {
                                FeedbackBanner(
                                    feedback = state.globalFeedback,
                                    onDismiss = onDismissGlobalFeedback,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }

                            AnimatedContent(
                                targetState = state.userTab,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "user_tab_transition"
                            ) { tab ->
                                when (tab) {
                                    UserTab.PHOTOS -> UserPhotosSection(
                                        state = state,
                                        onRequestAccess = { photo ->
                                            targetPhotoForProof = photo
                                            proofPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onOpenPhoto = { photo ->
                                            viewerState = photo.name to photo.imageUrl
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    UserTab.PAYMENTS -> UserPaymentsSection(
                                        state = state,
                                        onFilterChange = onPaymentFilterChange,
                                        onOpenProof = { title, url -> viewerState = title to url },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    UserTab.SETTINGS -> SettingsScreen(
                                        account = account,
                                        settings = state.settings,
                                        backendConfig = state.backendConfig,
                                        isVerifyingSession = state.isVerifyingSession,
                                        isTestingConnection = state.isTestingConnection,
                                        feedback = state.settingsFeedback,
                                        backendConfigFeedback = state.backendConfigFeedback,
                                        onUpdateSettings = onUpdateSettings,
                                        onVerifySession = onVerifySession,
                                        onTestConnection = onTestConnection,
                                        onTestBackendConfig = onTestBackendConfig,
                                        onSaveBackendConfig = onSaveBackendConfig,
                                        onClearBackendApiKey = onClearBackendApiKey,
                                        onResetBackendConfig = onResetBackendConfig,
                                        onDismissBackendConfigFeedback = onDismissBackendConfigFeedback,
                                        onShowFeedback = onShowSettingsFeedback,
                                        onLogout = onLogout,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserPhotosSection(
    state: MainUiState,
    onRequestAccess: (PhotoItem) -> Unit,
    onOpenPhoto: (PhotoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val pendingPhotoIds = remember(state.myPayments) { state.pendingPhotoIdsForUser }
    val imageHeight = if (state.settings.compactPhotoCards) 140.dp else 210.dp

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.available_photos_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.available_photos_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        text = "${state.photos.size} TOTAL",
                        containerColor = AppTheme.extended.cardElevated,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StatusPill(
                        text = "${state.unlockedPhotoIds.size} UNLOCKED",
                        icon = Icons.Rounded.CheckCircle,
                        containerColor = AppTheme.extended.success.copy(alpha = 0.16f),
                        contentColor = AppTheme.extended.success
                    )
                    if (pendingPhotoIds.isNotEmpty()) {
                        StatusPill(
                            text = "${pendingPhotoIds.size} PENDING",
                            icon = Icons.Rounded.HourglassTop,
                            containerColor = AppTheme.extended.warning.copy(alpha = 0.16f),
                            contentColor = AppTheme.extended.warning
                        )
                    }
                }
            }
        }

        if (state.isLoadingPhotos && state.photos.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        } else if (state.photos.isEmpty()) {
            item {
                EmptyVaultCard(
                    title = "No photos available yet",
                    subtitle = "New location photos will appear here as soon as an admin publishes them."
                )
            }
        } else {
            items(state.photos, key = { it.id }) { photo ->
                val unlocked = photo.id in state.unlockedPhotoIds
                val isPending = !unlocked && photo.id in pendingPhotoIds
                val isUploading = state.uploadingProofForPhotoId == photo.id

                GlassCard(
                    contentPadding = PaddingValues(14.dp),
                    containerColor = AppTheme.extended.cardElevated
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = photo.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (photo.location.isNotBlank()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = photo.location,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (state.settings.showDocumentIds) {
                                Text(
                                    text = "ID: ${photo.id}",
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppTheme.extended.textMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(
                            text = formatAed(photo.price),
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (unlocked && photo.imageUrl.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(imageHeight)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, AppTheme.extended.success.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .clickable { onOpenPhoto(photo) }
                        ) {
                            SubcomposeAsyncImage(
                                model = photo.imageUrl,
                                contentDescription = photo.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                loading = {
                                    Box(
                                        Modifier.fillMaxSize().background(AppTheme.extended.inputSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                    }
                                }
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                StatusPill(
                                    text = "UNLOCKED",
                                    icon = Icons.Rounded.LockOpen,
                                    containerColor = MidnightBgDeep.copy(alpha = 0.78f),
                                    contentColor = AppTheme.extended.success
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        GradientActionButton(
                            text = "Open photo",
                            icon = Icons.Rounded.LockOpen,
                            onClick = { onOpenPhoto(photo) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "user_open_photo_${photo.id}"
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (state.settings.compactPhotoCards) 104.dp else 132.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(MidnightBgDeep, MidnightCardElevated)
                                    )
                                )
                                .border(1.dp, AppTheme.extended.borderSubtle, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = if (isPending) Icons.Rounded.HourglassTop else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (isPending) AppTheme.extended.warning else AppTheme.extended.textMuted,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (isPending) "Payment approval pending" else "Locked until payment approval",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        GradientActionButton(
                            text = when {
                                isUploading -> "Uploading proof…"
                                isPending -> "Upload new proof"
                                else -> "Request access / Pay"
                            },
                            icon = Icons.Rounded.UploadFile,
                            enabled = !isUploading,
                            onClick = { onRequestAccess(photo) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "user_request_access_${photo.id}"
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun UserPaymentsSection(
    state: MainUiState,
    onFilterChange: (PaymentFilter) -> Unit,
    onOpenProof: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val photoMap = remember(state.photos) { state.photoById }
    val filtered = remember(state.myPayments, state.userPaymentFilter) {
        when (state.userPaymentFilter) {
            PaymentFilter.ALL -> state.myPayments
            PaymentFilter.PENDING -> state.myPayments.filter { it.isPending }
            PaymentFilter.APPROVED -> state.myPayments.filter { it.isApproved }
            PaymentFilter.REJECTED -> state.myPayments.filter { it.isRejected }
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.my_payments_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PaymentFilter.entries) { filter ->
                        val label = when (filter) {
                            PaymentFilter.ALL -> "All"
                            PaymentFilter.PENDING -> "Pending"
                            PaymentFilter.APPROVED -> "Approved"
                            PaymentFilter.REJECTED -> "Rejected"
                        }
                        FilterChip(
                            selected = state.userPaymentFilter == filter,
                            onClick = { onFilterChange(filter) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("user_payment_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (state.isLoadingPayments && state.myPayments.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        } else if (filtered.isEmpty()) {
            item {
                EmptyVaultCard(
                    title = "No payment requests yet",
                    subtitle = "Upload payment proof on a locked photo to request access."
                )
            }
        } else {
            items(filtered, key = { it.id }) { payment ->
                val photoName = photoMap[payment.photoId]?.name ?: payment.photoId
                val (badgeBg, badgeFg) = when {
                    payment.isApproved -> AppTheme.extended.success.copy(alpha = 0.16f) to AppTheme.extended.success
                    payment.isRejected -> AppTheme.extended.danger.copy(alpha = 0.16f) to AppTheme.extended.danger
                    else -> AppTheme.extended.warning.copy(alpha = 0.16f) to AppTheme.extended.warning
                }

                GlassCard(
                    contentPadding = PaddingValues(14.dp),
                    containerColor = AppTheme.extended.cardElevated
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = photoName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formatAed(payment.price),
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (state.settings.showDocumentIds) {
                                Text(
                                    text = "Photo ID: ${payment.photoId}",
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppTheme.extended.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        StatusPill(
                            text = payment.status.uppercase(),
                            containerColor = badgeBg,
                            contentColor = badgeFg
                        )
                    }
                    if (payment.proofUrl.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onOpenProof("Proof • $photoName", payment.proofUrl) },
                            border = BorderStroke(1.dp, AppTheme.extended.borderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("user_view_proof_${payment.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("View submitted proof")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
