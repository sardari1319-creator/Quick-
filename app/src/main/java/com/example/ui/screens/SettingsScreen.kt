package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppSettings
import com.example.data.PaymentConfig
import com.example.data.UserProfile
import com.example.ui.components.AppTextFieldColors
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StatusPill
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMono

@Composable
fun SettingsSection(
    user: UserProfile?,
    isAdmin: Boolean,
    paymentConfig: PaymentConfig,
    settings: AppSettings,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSavePaymentConfig: (
        botimNumber: String,
        botimName: String,
        eMoneyNumber: String,
        eMoneyName: String,
        instructions: String
    ) -> Unit,
    onUpdateSettings: (AppSettings) -> Unit,
    onCopied: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Explicit Back header so user never feels trapped in settings
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("settings_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isAdmin) "Payment accounts & preferences" else "Account & display preferences",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Account card
        if (user != null) {
            GlassCard(contentPadding = PaddingValues(18.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Badge,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column {
                                Text(
                                    text = user.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = user.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StatusPill(
                            text = if (isAdmin) "ADMIN" else "ACTIVE",
                            containerColor = if (isAdmin) AppTheme.extended.violet.copy(alpha = 0.2f) else AppTheme.extended.success.copy(alpha = 0.2f),
                            contentColor = if (isAdmin) AppTheme.extended.violet else AppTheme.extended.success
                        )
                    }

                    if (user.referenceCode.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AppTheme.extended.inputSurface,
                            border = BorderStroke(1.dp, AppTheme.extended.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Reference Number",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AppTheme.extended.textMuted
                                    )
                                    Text(
                                        text = user.referenceCode,
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        copyToClipboard(context, "Reference ID", user.referenceCode)
                                        onCopied("Reference Number copied!")
                                    },
                                    modifier = Modifier.testTag("settings_copy_ref_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy reference number",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Admin-only Botim & e& money Payment Settings
        if (isAdmin) {
            AdminPaymentConfigCard(
                paymentConfig = paymentConfig,
                isBusy = isBusy,
                onSave = onSavePaymentConfig
            )
        }

        // Display toggles (no server/backend options anywhere!)
        GlassCard(contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Display Preferences",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }

                SettingsToggleRow(
                    title = "Compact photo cards",
                    subtitle = "Use shorter previews for faster scrolling",
                    checked = settings.compactPhotoCards,
                    onCheckedChange = { onUpdateSettings(settings.copy(compactPhotoCards = it)) },
                    testTag = "toggle_compact_cards"
                )
                SettingsToggleRow(
                    title = "Show reference codes",
                    subtitle = "Display IDs on lists and payment records",
                    checked = settings.showDocumentIds,
                    onCheckedChange = { onUpdateSettings(settings.copy(showDocumentIds = it)) },
                    testTag = "toggle_show_ids"
                )
                if (isAdmin) {
                    SettingsToggleRow(
                        title = "Confirm before delete",
                        subtitle = "Ask before removing users or photos",
                        checked = settings.confirmBeforeDelete,
                        onCheckedChange = { onUpdateSettings(settings.copy(confirmBeforeDelete = it)) },
                        testTag = "toggle_confirm_delete"
                    )
                }
            }
        }

        // Version + Logout
        GlassCard(contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Photo Location",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.extended.textMuted
                    )
                }

                Button(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("settings_logout_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppTheme.extended.dangerButton,
                        contentColor = Color.White
                    )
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
        }
    }
}

@Composable
private fun AdminPaymentConfigCard(
    paymentConfig: PaymentConfig,
    isBusy: Boolean,
    onSave: (String, String, String, String, String) -> Unit
) {
    var botimNumber by remember { mutableStateOf(paymentConfig.botimNumber) }
    var botimName by remember { mutableStateOf(paymentConfig.botimName) }
    var eMoneyNumber by remember { mutableStateOf(paymentConfig.eMoneyNumber) }
    var eMoneyName by remember { mutableStateOf(paymentConfig.eMoneyName) }
    var instructions by remember { mutableStateOf(paymentConfig.instructions) }

    LaunchedEffect(paymentConfig) {
        botimNumber = paymentConfig.botimNumber
        botimName = paymentConfig.botimName
        eMoneyNumber = paymentConfig.eMoneyNumber
        eMoneyName = paymentConfig.eMoneyName
        instructions = paymentConfig.instructions
    }

    GlassCard(contentPadding = PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = AppTheme.extended.success,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Botim & e& money Accounts",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Shown to customers when they tap Pay",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = botimName,
                onValueChange = { if (it.length <= 100) botimName = it },
                label = { Text("Botim account name") },
                leadingIcon = {
                    Icon(Icons.Rounded.PhoneAndroid, null, tint = Color(0xFF42A5FF))
                },
                singleLine = true,
                colors = AppTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_botim_name_input")
            )
            OutlinedTextField(
                value = botimNumber,
                onValueChange = { if (it.length <= 64) botimNumber = it },
                label = { Text("Botim phone number") },
                leadingIcon = {
                    Icon(Icons.Rounded.PhoneAndroid, null, tint = Color(0xFF42A5FF))
                },
                singleLine = true,
                colors = AppTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_botim_number_input")
            )

            OutlinedTextField(
                value = eMoneyName,
                onValueChange = { if (it.length <= 100) eMoneyName = it },
                label = { Text("e& money account name") },
                leadingIcon = {
                    Icon(Icons.Rounded.AccountBalanceWallet, null, tint = AppTheme.extended.success)
                },
                singleLine = true,
                colors = AppTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_emoney_name_input")
            )
            OutlinedTextField(
                value = eMoneyNumber,
                onValueChange = { if (it.length <= 64) eMoneyNumber = it },
                label = { Text("e& money wallet number") },
                leadingIcon = {
                    Icon(Icons.Rounded.AccountBalanceWallet, null, tint = AppTheme.extended.success)
                },
                singleLine = true,
                colors = AppTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_emoney_number_input")
            )

            OutlinedTextField(
                value = instructions,
                onValueChange = { if (it.length <= 500) instructions = it },
                label = { Text("Payment note / instructions") },
                minLines = 2,
                maxLines = 4,
                colors = AppTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_payment_instructions_input")
            )

            GradientActionButton(
                text = if (isBusy) "Saving..." else "Save Payment Details",
                icon = Icons.Rounded.Save,
                enabled = !isBusy,
                onClick = {
                    onSave(botimNumber, botimName, eMoneyNumber, eMoneyName, instructions)
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "admin_save_payment_config_button"
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.extended.textMuted
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}
