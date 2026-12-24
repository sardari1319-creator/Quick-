package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppwriteConfig
import com.example.data.BackendConfig
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMono
import com.example.viewmodel.StatusFeedback

@Composable
fun BackendConfigDialog(
    currentConfig: BackendConfig,
    isAuthenticated: Boolean,
    isTestingConnection: Boolean,
    feedback: StatusFeedback?,
    onTestConnection: (endpoint: String, projectId: String, apiKey: String) -> Unit,
    onSave: (endpoint: String, projectId: String, apiKey: String, onSaved: (Boolean) -> Unit) -> Unit,
    onClearApiKey: () -> Unit,
    onReset: (onResetDone: (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var endpoint by rememberSaveable(currentConfig.endpoint) { mutableStateOf(currentConfig.endpoint) }
    var projectId by rememberSaveable(currentConfig.projectId) { mutableStateOf(currentConfig.projectId) }
    var apiKey by rememberSaveable(currentConfig.apiKey) { mutableStateOf(currentConfig.apiKey) }
    var apiKeyVisible by rememberSaveable { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val serverWillChange = isAuthenticated && (
        !BackendConfig.normalizeEndpoint(endpoint).equals(currentConfig.endpoint, ignoreCase = true) ||
            projectId.trim() != currentConfig.projectId
        )

    if (showResetConfirm) {
        ConfirmActionDialog(
            title = "Reset Appwrite settings?",
            message = if (isAuthenticated) {
                "Endpoint, Project ID, and any stored API key will revert to defaults. You will be signed out if the server changes."
            } else {
                "Endpoint, Project ID, and any stored API key will revert to the default Appwrite project."
            },
            confirmText = "Reset",
            isDestructive = true,
            onConfirm = {
                showResetConfirm = false
                onReset { sessionCleared ->
                    endpoint = AppwriteConfig.ENDPOINT
                    projectId = AppwriteConfig.PROJECT_ID
                    apiKey = ""
                    if (sessionCleared) {
                        onDismiss()
                    }
                }
            },
            onDismiss = { showResetConfirm = false }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = AppTheme.extended.cardElevated,
            border = BorderStroke(1.dp, AppTheme.extended.borderSubtle),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Header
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
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Dns,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Appwrite Configuration",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Endpoint, Project ID & encrypted API key",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("backend_config_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close configuration",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Status badges
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = if (currentConfig.hasCustomEndpointOrProject) "CUSTOM SERVER" else "DEFAULT SERVER",
                        icon = Icons.Rounded.CloudQueue,
                        containerColor = (if (currentConfig.hasCustomEndpointOrProject) AppTheme.extended.violet else AppTheme.extended.info)
                            .copy(alpha = 0.16f),
                        contentColor = if (currentConfig.hasCustomEndpointOrProject) AppTheme.extended.violet else AppTheme.extended.info
                    )
                    StatusPill(
                        text = if (currentConfig.hasApiKey) "KEY ENCRYPTED" else "NO API KEY",
                        icon = Icons.Rounded.Key,
                        containerColor = (if (currentConfig.hasApiKey) AppTheme.extended.success else AppTheme.extended.textMuted)
                            .copy(alpha = 0.16f),
                        contentColor = if (currentConfig.hasApiKey) AppTheme.extended.success else AppTheme.extended.textMuted
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Endpoint field
                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = { Text("Appwrite Endpoint URL") },
                    placeholder = { Text(AppwriteConfig.ENDPOINT) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Dns,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    supportingText = {
                        Text(
                            text = "Must use HTTPS (e.g. https://cloud.appwrite.io/v1)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next
                    ),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                    shape = RoundedCornerShape(12.dp),
                    colors = AppTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backend_config_endpoint_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Project ID field
                OutlinedTextField(
                    value = projectId,
                    onValueChange = { projectId = it },
                    label = { Text("Project ID") },
                    placeholder = { Text(AppwriteConfig.PROJECT_ID) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Tag,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Next
                    ),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                    shape = RoundedCornerShape(12.dp),
                    colors = AppTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backend_config_project_id_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Optional API Key field
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key (optional)") },
                    placeholder = { Text("standard_…") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (apiKey.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        apiKey = ""
                                        if (currentConfig.hasApiKey) {
                                            onClearApiKey()
                                        }
                                    },
                                    modifier = Modifier.testTag("backend_config_clear_key_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Clear API key",
                                        tint = AppTheme.extended.danger,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { apiKeyVisible = !apiKeyVisible },
                                modifier = Modifier.testTag("backend_config_toggle_key_button")
                            ) {
                                Icon(
                                    imageVector = if (apiKeyVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (apiKeyVisible) "Hide API key" else "Show API key",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    },
                    visualTransformation = if (apiKeyVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                    shape = RoundedCornerShape(12.dp),
                    colors = AppTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backend_config_api_key_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Security info banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AppTheme.extended.warning.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, AppTheme.extended.warning.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = AppTheme.extended.warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (serverWillChange) {
                                "Saving a different Endpoint or Project ID will sign you out so you can log in on the new server."
                            } else {
                                "API keys are encrypted with Android Keystore on this device. Only use scoped keys and never share them publicly."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (feedback != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FeedbackBanner(feedback = feedback)
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Test connection button
                OutlinedButton(
                    onClick = { onTestConnection(endpoint, projectId, apiKey) },
                    enabled = !isTestingConnection,
                    border = BorderStroke(1.dp, AppTheme.extended.borderSubtle),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("backend_config_test_button")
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
                        Text("Test connection")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Save button
                GradientActionButton(
                    text = if (serverWillChange) "Save & switch server" else "Save configuration",
                    icon = Icons.Rounded.Save,
                    onClick = {
                        onSave(endpoint, projectId, apiKey) { sessionCleared ->
                            if (sessionCleared) {
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "backend_config_save_button"
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Reset defaults action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("backend_config_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Reset to defaults",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
