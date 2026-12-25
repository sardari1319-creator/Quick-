package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.example.BuildConfig
import com.example.data.AppSettings
import com.example.data.AppwriteConfig
import com.example.data.BackendConfig
import com.example.data.SettingsStore
import com.example.data.UserAccount
import com.example.ui.components.BackendConfigDialog
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.FeedbackBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMono
import com.example.viewmodel.StatusFeedback
import androidx.compose.material.icons.rounded.Tune

@OptIn(ExperimentalCoilApi::class)
@Composable
fun SettingsScreen(
    account: UserAccount,
    settings: AppSettings,
    backendConfig: BackendConfig,
    isVerifyingSession: Boolean,
    isTestingConnection: Boolean,
    feedback: StatusFeedback?,
    backendConfigFeedback: StatusFeedback?,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onVerifySession: () -> Unit,
    onTestConnection: () -> Unit,
    onTestBackendConfig: (endpoint: String, projectId: String, apiKey: String) -> Unit,
    onSaveBackendConfig: (endpoint: String, projectId: String, apiKey: String, onSaved: (Boolean) -> Unit) -> Unit,
    onClearBackendApiKey: () -> Unit,
    onResetBackendConfig: (onResetDone: (Boolean) -> Unit) -> Unit,
    onDismissBackendConfigFeedback: () -> Unit,
    onShowFeedback: (String, Boolean) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showBackendConfigDialog by remember { mutableStateOf(false) }

    if (showLogoutDialog) {
        ConfirmActionDialog(
            title = "Sign out of Photo Location?",
            message = "Your saved session on this device will be cleared and you will need to sign in again next time.",
            confirmText = "Sign out",
            isDestructive = true,
            onConfirm = {
                showLogoutDialog = false
                onLogout()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }

    if (showBackendConfigDialog && account.isAdmin) {
        BackendConfigDialog(
            currentConfig = backendConfig,
            isAuthenticated = true,
            isTestingConnection = isTestingConnection,
            feedback = backendConfigFeedback,
            onTestConnection = onTestBackendConfig,
            onSave = onSaveBackendConfig,
            onClearApiKey = onClearBackendApiKey,
            onReset = onResetBackendConfig,
            onDismiss = {
                showBackendConfigDialog = false
                onDismissBackendConfigFeedback()
            }
        )
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (account.isAdmin) {
                        "Manage login persistence, display options, cache, and backend settings."
                    } else {
                        "Manage login persistence, display options, and cache."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (feedback != null) {
            item { FeedbackBanner(feedback = feedback) }
        }

        // Account card
        item {
            GlassCard {
                SettingsSectionHeader(
                    icon = Icons.Rounded.Person,
                    title = "Account & Profile",
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = account.name.ifBlank { account.email },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = account.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        text = if (account.isAdmin) "ADMIN" else "USER",
                        containerColor = (if (account.isAdmin) AppTheme.extended.violet else AppTheme.extended.info).copy(alpha = 0.18f),
                        contentColor = if (account.isAdmin) AppTheme.extended.violet else AppTheme.extended.info
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AppTheme.extended.inputSurface,
                    border = BorderStroke(1.dp, AppTheme.extended.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "User ID",
                                style = MaterialTheme.typography.bodySmall,
                                color = AppTheme.extended.textMuted
                            )
                            Text(
                                text = account.id,
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("User ID", account.id))
                                onShowFeedback("User ID copied to clipboard.", false)
                            },
                            modifier = Modifier.testTag("settings_copy_uid_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy user ID",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Session & Auto-refresh card
        item {
            GlassCard {
                SettingsSectionHeader(
                    icon = Icons.Rounded.Security,
                    title = "Session & Sync",
                    tint = AppTheme.extended.success
                )
                Spacer(modifier = Modifier.height(10.dp))

                SettingsSwitchRow(
                    icon = Icons.Rounded.VerifiedUser,
                    title = "Keep me signed in",
                    subtitle = "Save session securely on this device so you don't need to log in every time",
                    checked = settings.keepSignedIn,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(keepSignedIn = checked) }
                        onShowFeedback(
                            if (checked) {
                                "Stay signed in enabled. Your session will remain active."
                            } else {
                                "Stay signed in turned off for future app restarts."
                            },
                            false
                        )
                    },
                    testTag = "settings_keep_signed_in_switch"
                )

                HorizontalDivider(
                    color = AppTheme.extended.borderSubtle,
                    modifier = Modifier.padding(vertical = 10.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockClock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Auto-refresh interval",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Automatically sync photos, users, and payment updates",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppTheme.extended.textMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsStore.ALLOWED_INTERVALS.forEach { seconds ->
                        val label = if (seconds == 0) "Off" else "${seconds}s"
                        val selected = settings.autoRefreshSeconds == seconds
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onUpdateSettings { it.copy(autoRefreshSeconds = seconds) }
                            },
                            label = {
                                Text(
                                    text = label,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("settings_interval_$seconds")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onVerifySession,
                    enabled = !isVerifyingSession,
                    border = BorderStroke(1.dp, AppTheme.extended.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_verify_session_button")
                ) {
                    if (isVerifyingSession) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Verifying session…")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Verify saved session now")
                    }
                }
            }
        }

        // Display & Preferences card
        item {
            GlassCard {
                SettingsSectionHeader(
                    icon = Icons.Rounded.DisplaySettings,
                    title = "Display & Preferences",
                    tint = AppTheme.extended.info
                )
                Spacer(modifier = Modifier.height(10.dp))

                SettingsSwitchRow(
                    icon = Icons.Rounded.ViewAgenda,
                    title = "Compact photo cards",
                    subtitle = "Use a tighter image height to fit more items on screen",
                    checked = settings.compactPhotoCards,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(compactPhotoCards = checked) }
                    },
                    testTag = "settings_compact_cards_switch"
                )

                HorizontalDivider(
                    color = AppTheme.extended.borderSubtle,
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                SettingsSwitchRow(
                    icon = Icons.Rounded.Badge,
                    title = "Show document IDs",
                    subtitle = "Display photo and user IDs on payment cards",
                    checked = settings.showDocumentIds,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(showDocumentIds = checked) }
                    },
                    testTag = "settings_show_ids_switch"
                )

                if (account.isAdmin) {
                    HorizontalDivider(
                        color = AppTheme.extended.borderSubtle,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    SettingsSwitchRow(
                        icon = Icons.Rounded.WarningAmber,
                        title = "Confirm before delete",
                        subtitle = "Ask before deleting users or photos from the library",
                        checked = settings.confirmBeforeDelete,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(confirmBeforeDelete = checked) }
                        },
                        testTag = "settings_confirm_delete_switch"
                    )
                }

                HorizontalDivider(
                    color = AppTheme.extended.borderSubtle,
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                SettingsSwitchRow(
                    icon = Icons.Rounded.NotificationsNone,
                    title = "Auto-dismiss alerts",
                    subtitle = "Automatically hide success messages after 4 seconds",
                    checked = settings.autoDismissBanners,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(autoDismissBanners = checked) }
                    },
                    testTag = "settings_auto_dismiss_switch"
                )
            }
        }

        // Storage & Cache card
        item {
            GlassCard {
                SettingsSectionHeader(
                    icon = Icons.Rounded.Storage,
                    title = "Storage & Cache",
                    tint = AppTheme.extended.warning
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Clear cached photo thumbnails and proof previews to free space or force fresh downloads.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        val imageLoader = Coil.imageLoader(context)
                        imageLoader.memoryCache?.clear()
                        imageLoader.diskCache?.clear()
                        onShowFeedback("Image cache cleared successfully.", false)
                    },
                    border = BorderStroke(1.dp, AppTheme.extended.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_clear_cache_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Clear image cache")
                }
            }
        }

        // Backend (Admin only) & About card
        item {
            GlassCard {
                SettingsSectionHeader(
                    icon = Icons.Rounded.Info,
                    title = if (account.isAdmin) "App & Backend" else "About",
                    tint = AppTheme.extended.violet
                )
                Spacer(modifier = Modifier.height(12.dp))
                InfoKeyValueRow(label = "Version", value = BuildConfig.VERSION_NAME)
                if (account.isAdmin) {
                    InfoKeyValueRow(label = "Endpoint", value = backendConfig.endpoint)
                    InfoKeyValueRow(label = "Project ID", value = backendConfig.projectId)
                    InfoKeyValueRow(label = "Database", value = AppwriteConfig.DATABASE_ID)
                    InfoKeyValueRow(
                        label = "API Key",
                        value = if (backendConfig.hasApiKey) "${backendConfig.maskedApiKey} (Encrypted)" else "Not set"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onDismissBackendConfigFeedback()
                            showBackendConfigDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_configure_backend_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Configure Endpoint, Project ID & API Key")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onTestConnection,
                        enabled = !isTestingConnection,
                        border = BorderStroke(1.dp, AppTheme.extended.borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_test_connection_button")
                    ) {
                        if (isTestingConnection) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Testing connection…")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Test backend connection")
                        }
                    }
                }
            }
        }

        // Sign out button
        item {
            Button(
                onClick = { showLogoutDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppTheme.extended.dangerButton,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("settings_logout_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign out", style = MaterialTheme.typography.labelLarge)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun SettingsSectionHeader(
    icon: ImageVector,
    title: String,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.extended.textMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun InfoKeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = AppTheme.extended.textMuted
        )
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
