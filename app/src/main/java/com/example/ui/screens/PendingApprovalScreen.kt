package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserProfile
import com.example.ui.components.FeedbackBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.MidnightBackdrop
import com.example.ui.components.StatusPill
import com.example.ui.components.copyToClipboard
import com.example.ui.components.sharePlainText
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMono
import com.example.viewmodel.StatusFeedback

@Composable
fun PendingApprovalScreen(
    user: UserProfile,
    feedback: StatusFeedback?,
    onCopied: (String) -> Unit,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
    onDismissFeedback: () -> Unit
) {
    val context = LocalContext.current
    val shareMessage = "Photo Location account request\nName: ${user.name}\nEmail: ${user.email}\nReference ID: ${user.referenceCode}"

    MidnightBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                GlassCard(contentPadding = PaddingValues(24.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(AppTheme.extended.warning.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HourglassTop,
                                contentDescription = "Waiting for approval",
                                tint = AppTheme.extended.warning,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        StatusPill(
                            text = "WAITING FOR ADMIN",
                            containerColor = AppTheme.extended.warning.copy(alpha = 0.16f),
                            contentColor = AppTheme.extended.warning
                        )

                        Text(
                            text = "Account Created!",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "Send your Reference Number below to the Admin so they can connect your account in 1 click. This screen opens automatically once approved.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AppTheme.extended.inputSurface,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 18.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "REFERENCE NUMBER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = user.referenceCode,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 28.sp,
                                    letterSpacing = 2.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("pending_reference_code")
                                )
                                Text(
                                    text = "${user.name} • ${user.email}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AppTheme.extended.textMuted
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GradientActionButton(
                                text = "Copy ID",
                                icon = Icons.Rounded.ContentCopy,
                                onClick = {
                                    copyToClipboard(context, "Reference ID", user.referenceCode)
                                    onCopied("Reference Number copied: ${user.referenceCode}")
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "copy_reference_button"
                            )
                            Button(
                                onClick = {
                                    sharePlainText(context, "Photo Location Reference ID", shareMessage)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("share_reference_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AppTheme.extended.success.copy(alpha = 0.2f),
                                    contentColor = AppTheme.extended.success
                                ),
                                border = BorderStroke(1.dp, AppTheme.extended.success.copy(alpha = 0.45f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        FeedbackBanner(feedback = feedback, onDismiss = onDismissFeedback)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRefresh,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pending_refresh_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AppTheme.extended.borderSubtle)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Refresh", color = MaterialTheme.colorScheme.onSurface)
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pending_sign_out_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AppTheme.extended.danger.copy(alpha = 0.45f))
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = AppTheme.extended.danger
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Logout", color = AppTheme.extended.danger)
                            }
                        }
                    }
                }
            }
        }
    }
}
