package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.data.DraftMediaAttachment
import com.example.data.FolderMediaItem
import com.example.data.PaymentRequest
import com.example.data.PhotoListing
import com.example.data.UserProfile
import com.example.ui.components.Base64FullscreenPhotoDialog
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyVaultCard
import com.example.ui.components.FeedbackBanner
import com.example.ui.components.FullscreenVideoDialog
import com.example.ui.components.MidnightBackdrop
import com.example.ui.components.StatKpiCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatAed
import com.example.ui.theme.AppTheme
import com.example.ui.theme.StatBlueEnd
import com.example.ui.theme.StatBlueStart
import com.example.ui.theme.StatCyanEnd
import com.example.ui.theme.StatCyanStart
import com.example.ui.theme.StatGreenEnd
import com.example.ui.theme.StatGreenStart
import com.example.ui.theme.StatPurpleEnd
import com.example.ui.theme.StatPurpleStart
import com.example.viewmodel.AdminTab
import com.example.viewmodel.AppUiState
import com.example.viewmodel.PaymentFilter

@Composable
fun AdminDashboardScreen(
    state: AppUiState,
    onSelectTab: (AdminTab) -> Unit,
    onToggleUserActive: (String, Boolean) -> Unit,
    onDeleteUser: (String) -> Unit,
    onUploadPhotoFolder: (
        title: String,
        area: String,
        priceText: String,
        locationDetails: String,
        coverImageBase64: String,
        attachments: List<DraftMediaAttachment>,
        onComplete: () -> Unit
    ) -> Unit,
    onLoadPhotoAsset: (String) -> Unit,
    onLoadPlayableMedia: (FolderMediaItem) -> Unit,
    onDeletePhoto: (String) -> Unit,
    onPaymentFilterChange: (PaymentFilter) -> Unit,
    onApprovePayment: (PaymentRequest) -> Unit,
    onRejectPayment: (String) -> Unit,
    onSavePaymentConfig: (
        botimNumber: String,
        botimName: String,
        eMoneyNumber: String,
        eMoneyName: String,
        instructions: String
    ) -> Unit,
    onUpdateSettings: (AppSettings) -> Unit,
    onDismissFeedback: () -> Unit,
    onShowError: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(enabled = state.activeAdminTab != AdminTab.USERS) {
        onSelectTab(AdminTab.USERS)
    }

    var userQuery by remember { mutableStateOf("") }
    var viewerImage by remember { mutableStateOf<Pair<String, String>?>(null) }
    var viewerVideo by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingDeleteUser by remember { mutableStateOf<UserProfile?>(null) }
    var pendingDeletePhoto by remember { mutableStateOf<PhotoListing?>(null) }

    MidnightBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = AppTheme.extended.headerSurface.copy(alpha = 0.96f),
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        AdminNavRailItems(
                            activeTab = state.activeAdminTab,
                            pendingUsers = state.pendingUsersCount,
                            pendingPayments = state.pendingPaymentsCount,
                            onSelect = onSelectTab
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Header
                    Surface(
                        color = AppTheme.extended.headerSurface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, AppTheme.extended.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_photo_location_fg_1797965498832),
                                contentDescription = "Photo Location",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, AppTheme.extended.borderSubtle, RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Welcome ${state.currentUser?.name ?: "Admin"}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                StatusPill(
                                    text = "ADMIN PANEL",
                                    containerColor = AppTheme.extended.violet.copy(alpha = 0.2f),
                                    contentColor = AppTheme.extended.violet
                                )
                            }
                            IconButton(
                                onClick = { onSelectTab(AdminTab.SETTINGS) },
                                modifier = Modifier.testTag("admin_header_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Settings",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Body
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 14.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 760.dp)
                            ) {
                                FeedbackBanner(feedback = state.feedback, onDismiss = onDismissFeedback)
                            }
                        }

                        // Weekly Sales Counter ALWAYS visible at top of Admin dashboard (resets every Monday!)
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 760.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StatKpiCard(
                                        icon = Icons.Rounded.DateRange,
                                        value = "${state.weeklySoldCount} Sold",
                                        label = "This Week (Resets Mon)",
                                        startColor = StatGreenStart,
                                        endColor = StatGreenEnd,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatKpiCard(
                                        icon = Icons.Rounded.Verified,
                                        value = formatAed(state.weeklyRevenueAed),
                                        label = "Weekly Earnings",
                                        startColor = StatCyanStart,
                                        endColor = StatCyanEnd,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    StatKpiCard(
                                        icon = Icons.Rounded.HourglassTop,
                                        value = state.pendingPaymentsCount.toString(),
                                        label = "Pending Payments",
                                        startColor = StatPurpleStart,
                                        endColor = StatPurpleEnd,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatKpiCard(
                                        icon = Icons.Rounded.Group,
                                        value = state.pendingUsersCount.toString(),
                                        label = "Waiting Users",
                                        startColor = StatBlueStart,
                                        endColor = StatBlueEnd,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        when (state.activeAdminTab) {
                            AdminTab.USERS -> {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 760.dp)
                                    ) {
                                        AdminUsersHeaderAndSearch(
                                            query = userQuery,
                                            totalCount = state.users.size,
                                            pendingCount = state.pendingUsersCount,
                                            onQueryChange = { userQuery = it }
                                        )
                                    }
                                }

                                val filteredUsers = state.users
                                    .filter { u ->
                                        val q = userQuery.trim().lowercase()
                                        if (q.isEmpty()) true else {
                                            u.name.lowercase().contains(q) ||
                                                u.email.lowercase().contains(q) ||
                                                u.referenceCode.lowercase().contains(q)
                                        }
                                    }
                                    .sortedWith(
                                        compareBy<UserProfile> { it.userId == state.currentUser?.userId }
                                            .thenBy { it.active }
                                            .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                                    )

                                if (filteredUsers.isEmpty()) {
                                    item {
                                        EmptyVaultCard(
                                            title = "No users found",
                                            subtitle = "When customers sign in with Google, they appear here automatically with their Reference Number.",
                                            modifier = Modifier.widthIn(max = 760.dp)
                                        )
                                    }
                                } else {
                                    items(filteredUsers, key = { it.userId }) { user ->
                                        val isSelf = user.userId == state.currentUser?.userId
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .widthIn(max = 760.dp)
                                        ) {
                                            AdminUserCard(
                                                user = user,
                                                isSelf = isSelf,
                                                showRef = state.settings.showDocumentIds,
                                                isBusy = state.isBusy,
                                                onToggleActive = { onToggleUserActive(user.userId, !user.active) },
                                                onDelete = {
                                                    if (state.settings.confirmBeforeDelete) {
                                                        pendingDeleteUser = user
                                                    } else {
                                                        onDeleteUser(user.userId)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            AdminTab.PHOTOS -> {
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 760.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { onSelectTab(AdminTab.USERS) },
                                            modifier = Modifier.testTag("admin_photos_back_button")
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = "Back",
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = "Locked Media Folders",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 760.dp)
                                    ) {
                                        AdminUploadPhotoCard(
                                            isBusy = state.isBusy,
                                            uploadProgress = state.uploadProgress,
                                            onError = onShowError,
                                            onPublish = onUploadPhotoFolder
                                        )
                                    }
                                }
                                if (state.photos.isEmpty()) {
                                    item {
                                        EmptyVaultCard(
                                            title = "No folders published yet",
                                            subtitle = "Add photos, video, and audio above to create your first locked folder.",
                                            modifier = Modifier.widthIn(max = 760.dp)
                                        )
                                    }
                                } else {
                                    items(state.photos, key = { it.id }) { photo ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .widthIn(max = 760.dp)
                                        ) {
                                            AdminPhotoCard(
                                                photo = photo,
                                                asset = state.loadedAssets[photo.id],
                                                mediaItems = state.loadedMediaByPhoto[photo.id].orEmpty(),
                                                playableFiles = state.playableFiles,
                                                loadingMediaKeys = state.loadingMediaKeys,
                                                isBusy = state.isBusy,
                                                onLoadAsset = { onLoadPhotoAsset(photo.id) },
                                                onLoadPlayableMedia = onLoadPlayableMedia,
                                                onViewFullscreen = { t, b -> viewerImage = t to b },
                                                onPlayVideo = { t, p -> viewerVideo = t to p },
                                                onDelete = {
                                                    if (state.settings.confirmBeforeDelete) {
                                                        pendingDeletePhoto = photo
                                                    } else {
                                                        onDeletePhoto(photo.id)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            AdminTab.PAYMENTS -> {
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 760.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { onSelectTab(AdminTab.USERS) },
                                            modifier = Modifier.testTag("admin_payments_back_button")
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = "Back",
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = "Payment Requests",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 760.dp)
                                    ) {
                                        AdminPaymentFilterRow(
                                            selectedFilter = state.adminPaymentFilter,
                                            onSelect = onPaymentFilterChange
                                        )
                                    }
                                }
                                val filtered = state.payments.filter { p ->
                                    when (state.adminPaymentFilter) {
                                        PaymentFilter.ALL -> true
                                        PaymentFilter.PENDING -> p.status == PaymentRequest.STATUS_PENDING
                                        PaymentFilter.APPROVED -> p.status == PaymentRequest.STATUS_APPROVED
                                        PaymentFilter.REJECTED -> p.status == PaymentRequest.STATUS_REJECTED
                                    }
                                }
                                if (filtered.isEmpty()) {
                                    item {
                                        EmptyVaultCard(
                                            title = "No payment requests",
                                            subtitle = "Customer Botim and e& money screenshots will appear here for approval.",
                                            modifier = Modifier.widthIn(max = 760.dp)
                                        )
                                    }
                                } else {
                                    items(filtered, key = { it.id }) { payment ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .widthIn(max = 760.dp)
                                        ) {
                                            AdminPaymentCard(
                                                payment = payment,
                                                showRef = state.settings.showDocumentIds,
                                                isBusy = state.isBusy,
                                                onViewProof = { t, b -> viewerImage = t to b },
                                                onApprove = { onApprovePayment(payment) },
                                                onReject = { onRejectPayment(payment.id) }
                                            )
                                        }
                                    }
                                }
                            }

                            AdminTab.SETTINGS -> {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 760.dp)
                                    ) {
                                        SettingsSection(
                                            user = state.currentUser,
                                            isAdmin = true,
                                            paymentConfig = state.paymentConfig,
                                            settings = state.settings,
                                            isBusy = state.isBusy,
                                            onBack = { onSelectTab(AdminTab.USERS) },
                                            onSavePaymentConfig = onSavePaymentConfig,
                                            onUpdateSettings = onUpdateSettings,
                                            onCopied = onShowMessage,
                                            onSignOut = onSignOut
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!useRail) {
                        NavigationBar(
                            containerColor = AppTheme.extended.headerSurface.copy(alpha = 0.98f),
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            AdminNavBarItems(
                                activeTab = state.activeAdminTab,
                                pendingUsers = state.pendingUsersCount,
                                pendingPayments = state.pendingPaymentsCount,
                                onSelect = onSelectTab
                            )
                        }
                    }
                }
            }
        }
    }

    viewerImage?.let { (title, base64) ->
        Base64FullscreenPhotoDialog(
            title = title,
            imageBase64 = base64,
            onDismiss = { viewerImage = null }
        )
    }

    viewerVideo?.let { (title, path) ->
        FullscreenVideoDialog(
            title = title,
            filePath = path,
            onDismiss = { viewerVideo = null }
        )
    }

    pendingDeleteUser?.let { target ->
        ConfirmActionDialog(
            title = "Remove User?",
            message = "Remove ${target.name} (${target.referenceCode}) from your users list?",
            confirmText = "Remove",
            onConfirm = {
                pendingDeleteUser = null
                onDeleteUser(target.userId)
            },
            onDismiss = { pendingDeleteUser = null }
        )
    }

    pendingDeletePhoto?.let { photo ->
        ConfirmActionDialog(
            title = "Delete Folder?",
            message = "Delete \"${photo.title}\" and all photos, videos & audio inside permanently?",
            confirmText = "Delete",
            onConfirm = {
                pendingDeletePhoto = null
                onDeletePhoto(photo.id)
            },
            onDismiss = { pendingDeletePhoto = null }
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.AdminNavBarItems(
    activeTab: AdminTab,
    pendingUsers: Int,
    pendingPayments: Int,
    onSelect: (AdminTab) -> Unit
) {
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
        unselectedIconColor = AppTheme.extended.textMuted,
        unselectedTextColor = AppTheme.extended.textMuted
    )
    NavigationBarItem(
        selected = activeTab == AdminTab.USERS,
        onClick = { onSelect(AdminTab.USERS) },
        icon = {
            BadgedBox(badge = { if (pendingUsers > 0) Badge { Text(pendingUsers.toString()) } }) {
                Icon(Icons.Rounded.Group, contentDescription = "Users")
            }
        },
        label = { Text("Users") },
        colors = colors,
        modifier = Modifier.testTag("admin_tab_users")
    )
    NavigationBarItem(
        selected = activeTab == AdminTab.PHOTOS,
        onClick = { onSelect(AdminTab.PHOTOS) },
        icon = { Icon(Icons.Rounded.Collections, contentDescription = "Folders") },
        label = { Text("Folders") },
        colors = colors,
        modifier = Modifier.testTag("admin_tab_photos")
    )
    NavigationBarItem(
        selected = activeTab == AdminTab.PAYMENTS,
        onClick = { onSelect(AdminTab.PAYMENTS) },
        icon = {
            BadgedBox(badge = { if (pendingPayments > 0) Badge { Text(pendingPayments.toString()) } }) {
                Icon(Icons.Rounded.Payments, contentDescription = "Payments")
            }
        },
        label = { Text("Payments") },
        colors = colors,
        modifier = Modifier.testTag("admin_tab_payments")
    )
    NavigationBarItem(
        selected = activeTab == AdminTab.SETTINGS,
        onClick = { onSelect(AdminTab.SETTINGS) },
        icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
        label = { Text("Settings") },
        colors = colors,
        modifier = Modifier.testTag("admin_tab_settings")
    )
}

@Composable
private fun AdminNavRailItems(
    activeTab: AdminTab,
    pendingUsers: Int,
    pendingPayments: Int,
    onSelect: (AdminTab) -> Unit
) {
    val colors = NavigationRailItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
        unselectedIconColor = AppTheme.extended.textMuted,
        unselectedTextColor = AppTheme.extended.textMuted
    )
    NavigationRailItem(
        selected = activeTab == AdminTab.USERS,
        onClick = { onSelect(AdminTab.USERS) },
        icon = {
            BadgedBox(badge = { if (pendingUsers > 0) Badge { Text(pendingUsers.toString()) } }) {
                Icon(Icons.Rounded.Group, contentDescription = "Users")
            }
        },
        label = { Text("Users") },
        colors = colors
    )
    NavigationRailItem(
        selected = activeTab == AdminTab.PHOTOS,
        onClick = { onSelect(AdminTab.PHOTOS) },
        icon = { Icon(Icons.Rounded.Collections, contentDescription = "Folders") },
        label = { Text("Folders") },
        colors = colors
    )
    NavigationRailItem(
        selected = activeTab == AdminTab.PAYMENTS,
        onClick = { onSelect(AdminTab.PAYMENTS) },
        icon = {
            BadgedBox(badge = { if (pendingPayments > 0) Badge { Text(pendingPayments.toString()) } }) {
                Icon(Icons.Rounded.Payments, contentDescription = "Payments")
            }
        },
        label = { Text("Payments") },
        colors = colors
    )
    NavigationRailItem(
        selected = activeTab == AdminTab.SETTINGS,
        onClick = { onSelect(AdminTab.SETTINGS) },
        icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
        label = { Text("Settings") },
        colors = colors
    )
}
