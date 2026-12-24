package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.data.PaymentRequest
import com.example.data.PhotoItem
import com.example.data.UserAccount
import com.example.data.UserProfile
import com.example.ui.components.FeedbackBanner
import com.example.ui.components.FullscreenPhotoDialog
import com.example.ui.components.MidnightBackdrop
import com.example.ui.components.StatusPill
import com.example.ui.theme.AppTheme
import com.example.viewmodel.AdminTab
import com.example.viewmodel.MainUiState
import com.example.viewmodel.PaymentFilter

private data class AdminNavItem(
    val tab: AdminTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun AdminDashboardScreen(
    account: UserAccount,
    state: MainUiState,
    onSelectTab: (AdminTab) -> Unit,
    onRefresh: () -> Unit,
    onDismissGlobalFeedback: () -> Unit,
    onCreateUser: (String, String, String, () -> Unit) -> Unit,
    onToggleUserStatus: (UserProfile) -> Unit,
    onDeleteUser: (UserProfile) -> Unit,
    onUploadPhoto: (String, String, String, Uri?, () -> Unit) -> Unit,
    onDeletePhoto: (PhotoItem) -> Unit,
    onPaymentFilterChange: (PaymentFilter) -> Unit,
    onApprovePayment: (PaymentRequest) -> Unit,
    onRejectPayment: (PaymentRequest) -> Unit,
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

    BackHandler(enabled = state.adminTab != AdminTab.USERS && viewerState == null) {
        onSelectTab(AdminTab.USERS)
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
            AdminNavItem(AdminTab.USERS, "Users", Icons.Rounded.Group, Icons.Outlined.Group, "admin_nav_users"),
            AdminNavItem(AdminTab.PHOTOS, "Photos", Icons.Rounded.PhotoLibrary, Icons.Outlined.PhotoLibrary, "admin_nav_photos"),
            AdminNavItem(AdminTab.PAYMENTS, "Payments", Icons.Rounded.Payments, Icons.Outlined.Payments, "admin_nav_payments"),
            AdminNavItem(AdminTab.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "admin_nav_settings")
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
                        subtitle = "Administrator dashboard",
                        badgeText = stringResource(R.string.admin_badge),
                        badgeColor = AppTheme.extended.violet,
                        isRefreshing = state.isRefreshing,
                        onRefresh = onRefresh,
                        onOpenSettings = { onSelectTab(AdminTab.SETTINGS) },
                        showSettingsIcon = state.adminTab != AdminTab.SETTINGS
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
                                val selected = state.adminTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onSelectTab(item.tab) },
                                    icon = {
                                        if (item.tab == AdminTab.PAYMENTS && state.pendingRequestsCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(containerColor = AppTheme.extended.warning) {
                                                        Text(state.pendingRequestsCount.toString())
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        }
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
                                val selected = state.adminTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { onSelectTab(item.tab) },
                                    icon = {
                                        if (item.tab == AdminTab.PAYMENTS && state.pendingRequestsCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(containerColor = AppTheme.extended.warning) {
                                                        Text(state.pendingRequestsCount.toString())
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        }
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
                            if (state.globalFeedback != null && state.adminTab != AdminTab.SETTINGS) {
                                FeedbackBanner(
                                    feedback = state.globalFeedback,
                                    onDismiss = onDismissGlobalFeedback,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                            AnimatedContent(
                                targetState = state.adminTab,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "admin_tab_transition"
                            ) { tab ->
                                when (tab) {
                                    AdminTab.USERS -> AdminUsersSection(
                                        state = state,
                                        onCreateUser = onCreateUser,
                                        onToggleStatus = onToggleUserStatus,
                                        onDeleteUser = onDeleteUser,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    AdminTab.PHOTOS -> AdminPhotosSection(
                                        state = state,
                                        onUploadPhoto = onUploadPhoto,
                                        onDeletePhoto = onDeletePhoto,
                                        onOpenImage = { title, url -> viewerState = title to url },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    AdminTab.PAYMENTS -> AdminPaymentsSection(
                                        state = state,
                                        onFilterChange = onPaymentFilterChange,
                                        onApprove = onApprovePayment,
                                        onReject = onRejectPayment,
                                        onOpenProof = { title, url -> viewerState = title to url },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    AdminTab.SETTINGS -> SettingsScreen(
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
internal fun DashboardTopBar(
    title: String,
    subtitle: String,
    badgeText: String,
    badgeColor: Color,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    showSettingsIcon: Boolean
) {
    Surface(
        color = AppTheme.extended.headerSurface.copy(alpha = 0.96f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0E1A36),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_photo_location_fg_1797965498832),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = AppTheme.extended.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        StatusPill(
                            text = badgeText,
                            containerColor = badgeColor.copy(alpha = 0.16f),
                            contentColor = badgeColor
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    modifier = Modifier.testTag("topbar_refresh_button")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.refresh_label),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                if (showSettingsIcon) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("topbar_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = AppTheme.extended.borderSubtle)
        }
    }
}
