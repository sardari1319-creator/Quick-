package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.DraftMediaAttachment
import com.example.data.FolderMediaItem
import com.example.data.ImageCodec
import com.example.data.MediaCodec
import com.example.data.PaymentRequest
import com.example.data.PhotoAsset
import com.example.data.PhotoListing
import com.example.data.UserProfile
import com.example.data.VoiceNoteRecorder
import com.example.data.methodDisplayName
import com.example.ui.components.AppTextFieldColors
import com.example.ui.components.AudioPlaybackCard
import com.example.ui.components.Base64PhotoView
import com.example.ui.components.FolderContentsSummaryRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StatusPill
import com.example.ui.components.VideoPlaybackCard
import com.example.ui.components.formatAed
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMono
import com.example.viewmodel.PaymentFilter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun AdminUsersHeaderAndSearch(
    query: String,
    totalCount: Int,
    pendingCount: Int,
    onQueryChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column {
            Text(
                text = "Users & Connections",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Customers sign in with Google and send their Reference ID. Tap Connect in 1 click.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusPill(
                text = "$totalCount TOTAL",
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                contentColor = MaterialTheme.colorScheme.primary
            )
            if (pendingCount > 0) {
                StatusPill(
                    text = "$pendingCount WAITING",
                    containerColor = AppTheme.extended.warning.copy(alpha = 0.18f),
                    contentColor = AppTheme.extended.warning
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text("Search name, email or Ref # (PL-...)") },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            singleLine = true,
            colors = AppTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_user_search_input")
        )
    }
}

@Composable
fun AdminUserCard(
    user: UserProfile,
    isSelf: Boolean,
    showRef: Boolean,
    isBusy: Boolean,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
) {
    GlassCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.name + if (isSelf) " (You)" else "",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (showRef && user.referenceCode.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ref: ${user.referenceCode}",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                StatusPill(
                    text = when {
                        isSelf -> "ADMIN"
                        user.active -> "CONNECTED"
                        else -> "WAITING"
                    },
                    containerColor = when {
                        isSelf -> AppTheme.extended.violet.copy(alpha = 0.2f)
                        user.active -> AppTheme.extended.success.copy(alpha = 0.18f)
                        else -> AppTheme.extended.warning.copy(alpha = 0.18f)
                    },
                    contentColor = when {
                        isSelf -> AppTheme.extended.violet
                        user.active -> AppTheme.extended.success
                        else -> AppTheme.extended.warning
                    }
                )
            }

            if (!isSelf) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onToggleActive,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_toggle_user_${user.userId}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (user.active) {
                                AppTheme.extended.inputSurface
                            } else {
                                AppTheme.extended.success
                            },
                            contentColor = if (user.active) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                Color(0xFF042214)
                            }
                        ),
                        border = if (user.active) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null
                    ) {
                        Icon(
                            imageVector = if (user.active) Icons.Rounded.LinkOff else Icons.Rounded.Link,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (user.active) "Disconnect" else "Connect",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = onDelete,
                        enabled = !isBusy,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_delete_user_${user.userId}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AppTheme.extended.danger.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete user",
                            tint = AppTheme.extended.danger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminUploadPhotoCard(
    isBusy: Boolean,
    uploadProgress: String?,
    onError: (String) -> Unit,
    onPublish: (
        title: String,
        area: String,
        priceText: String,
        locationDetails: String,
        coverImageBase64: String,
        attachments: List<DraftMediaAttachment>,
        onComplete: () -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("100") }
    var locationDetails by remember { mutableStateOf("") }
    var coverImageBase64 by remember { mutableStateOf("") }
    val attachments = remember { mutableStateListOf<DraftMediaAttachment>() }
    var isProcessingMedia by remember { mutableStateOf(false) }

    // Voice recorder state
    val recorder = remember(context) { VoiceNoteRecorder(context) }
    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }
    var showVideoLinkDialog by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { recorder.stopAndDiscard() }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordSeconds = 0
            while (isRecording) {
                delay(1000)
                recordSeconds++
            }
        }
    }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingMedia = true
                ImageCodec.encodeUriToBase64(context, uri)
                    .onSuccess { encoded -> coverImageBase64 = encoded }
                    .onFailure { err -> onError(err.message ?: "Could not load selected photo.") }
                isProcessingMedia = false
            }
        }
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isProcessingMedia = true
                uris.forEach { uri ->
                    if (coverImageBase64.isBlank()) {
                        ImageCodec.encodeUriToBase64(context, uri)
                            .onSuccess { encoded -> coverImageBase64 = encoded }
                            .onFailure { err -> onError(err.message ?: "Could not load photo.") }
                    } else {
                        ImageCodec.encodeUriToBase64(context, uri)
                            .onSuccess { encoded ->
                                val idx = attachments.count { it.type == FolderMediaItem.TYPE_PHOTO } + 2
                                attachments += DraftMediaAttachment(
                                    localId = UUID.randomUUID().toString(),
                                    type = FolderMediaItem.TYPE_PHOTO,
                                    title = "Photo $idx",
                                    mimeType = "image/jpeg",
                                    inlineBase64 = encoded,
                                    sizeBytes = encoded.length.toLong()
                                )
                            }
                            .onFailure { err -> onError(err.message ?: "Could not load photo.") }
                    }
                }
                isProcessingMedia = false
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingMedia = true
                MediaCodec.copyUriToDraft(
                    context = context,
                    uri = uri,
                    type = FolderMediaItem.TYPE_VIDEO,
                    fallbackTitle = "Location Video"
                ).onSuccess { draft ->
                    attachments += draft
                }.onFailure { err ->
                    onError(err.message ?: "Could not attach video.")
                }
                isProcessingMedia = false
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingMedia = true
                MediaCodec.copyUriToDraft(
                    context = context,
                    uri = uri,
                    type = FolderMediaItem.TYPE_AUDIO,
                    fallbackTitle = "Audio Note"
                ).onSuccess { draft ->
                    attachments += draft
                }.onFailure { err ->
                    onError(err.message ?: "Could not attach audio.")
                }
                isProcessingMedia = false
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            recorder.start()
                .onSuccess { isRecording = true }
                .onFailure { err -> onError(err.message ?: "Could not start voice recording.") }
        } else {
            onError("Microphone permission is needed to record a voice note.")
        }
    }

    GlassCard(contentPadding = PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Create Locked Media Folder",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Add photos, video, audio/voice & location in one folder. Free storage — locked until paid & approved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Cover photo preview
            if (coverImageBase64.isNotBlank()) {
                Box {
                    Base64PhotoView(
                        base64 = coverImageBase64,
                        contentDescription = "Cover photo preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "COVER PHOTO",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        IconButton(
                            onClick = { coverImageBase64 = "" },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove cover", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Action chips to add Photos, Video, Audio, or Record Voice
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (coverImageBase64.isBlank()) {
                            coverPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        } else {
                            multiPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    },
                    enabled = !isProcessingMedia && !isBusy && !isRecording,
                    modifier = Modifier.height(48.dp).testTag("admin_add_photos_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (coverImageBase64.isBlank()) "Add Photos" else "+ More Photos")
                }

                OutlinedButton(
                    onClick = {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    enabled = !isProcessingMedia && !isBusy && !isRecording,
                    modifier = Modifier.height(48.dp).testTag("admin_add_video_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AppTheme.extended.violet.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Rounded.Videocam, null, tint = AppTheme.extended.violet, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Video", color = AppTheme.extended.violet)
                }

                OutlinedButton(
                    onClick = { showVideoLinkDialog = true },
                    enabled = !isProcessingMedia && !isBusy && !isRecording,
                    modifier = Modifier.height(48.dp).testTag("admin_add_video_link_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AppTheme.extended.violet.copy(alpha = 0.45f))
                ) {
                    Icon(Icons.Rounded.Link, null, tint = AppTheme.extended.violet, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Video Link", color = MaterialTheme.colorScheme.onSurface)
                }

                OutlinedButton(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    enabled = !isProcessingMedia && !isBusy && !isRecording,
                    modifier = Modifier.height(48.dp).testTag("admin_add_audio_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AppTheme.extended.warning.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Rounded.Audiotrack, null, tint = AppTheme.extended.warning, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Audio", color = AppTheme.extended.warning)
                }

                Button(
                    onClick = {
                        if (isRecording) {
                            isRecording = false
                            recorder.stopAndBuildDraft("Voice Note ${attachments.count { it.type == FolderMediaItem.TYPE_AUDIO } + 1}")
                                .onSuccess { draft -> attachments += draft }
                                .onFailure { err -> onError(err.message ?: "Could not save voice note.") }
                        } else {
                            val hasMic = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                recorder.start()
                                    .onSuccess { isRecording = true }
                                    .onFailure { err -> onError(err.message ?: "Could not start recording.") }
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    enabled = !isProcessingMedia && !isBusy,
                    modifier = Modifier.height(48.dp).testTag("admin_record_voice_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRecording) AppTheme.extended.dangerButton else AppTheme.extended.warning.copy(alpha = 0.22f),
                        contentColor = if (isRecording) Color.White else AppTheme.extended.warning
                    )
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (isRecording) "Stop (${MediaCodec.formatDuration(recordSeconds)})" else "Record Voice"
                    )
                }
            }

            if (isProcessingMedia) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("Preparing media file...", style = MaterialTheme.typography.bodySmall)
                }
            }

            // Attached items preview list
            if (attachments.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Inside this locked folder (${attachments.size} extra item${if (attachments.size == 1) "" else "s"}):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    attachments.forEach { draft ->
                        val (icon, tint) = when (draft.type) {
                            FolderMediaItem.TYPE_VIDEO -> Icons.Rounded.Videocam to AppTheme.extended.violet
                            FolderMediaItem.TYPE_AUDIO -> Icons.Rounded.Audiotrack to AppTheme.extended.warning
                            else -> Icons.Rounded.PhotoLibrary to MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AppTheme.extended.inputSurface,
                            border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = draft.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val meta = buildList {
                                        add(draft.type.uppercase())
                                        if (draft.durationSec > 0) add(MediaCodec.formatDuration(draft.durationSec))
                                        if (draft.sizeBytes > 0L) add(MediaCodec.formatFileSize(draft.sizeBytes))
                                        if (draft.externalUrl.isNotBlank()) add("LINK")
                                    }.joinToString(" • ")
                                    Text(
                                        text = meta,
                                        fontFamily = JetBrainsMono,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AppTheme.extended.textMuted
                                    )
                                }
                                IconButton(onClick = { attachments.remove(draft) }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Remove item",
                                        tint = AppTheme.extended.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("Folder title (e.g. Al Gheil Plot)") },
                singleLine = true,
                colors = AppTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_photo_title_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = area,
                    onValueChange = { if (it.length <= 160) area = it },
                    label = { Text("Area / City") },
                    singleLine = true,
                    colors = AppTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("admin_photo_area_input")
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { if (it.length <= 10) priceText = it },
                    label = { Text("Price (AED)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = AppTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_photo_price_input")
                )
            }

            OutlinedTextField(
                value = locationDetails,
                onValueChange = { if (it.length <= 600) locationDetails = it },
                label = { Text("Exact location / Google Maps link (locked until paid)") },
                minLines = 2,
                maxLines = 4,
                colors = AppTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_photo_location_input")
            )

            if (!uploadProgress.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = uploadProgress,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            GradientActionButton(
                text = if (isBusy) "Publishing Locked Folder..." else "Lock & Publish Folder",
                icon = Icons.Rounded.CheckCircle,
                enabled = !isBusy && !isProcessingMedia && !isRecording,
                onClick = {
                    onPublish(
                        title,
                        area,
                        priceText,
                        locationDetails,
                        coverImageBase64,
                        attachments.toList()
                    ) {
                        title = ""
                        area = ""
                        priceText = "100"
                        locationDetails = ""
                        coverImageBase64 = ""
                        attachments.clear()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "admin_publish_photo_button"
            )
        }
    }

    if (showVideoLinkDialog) {
        var linkTitle by remember { mutableStateOf("Location Video") }
        var linkUrl by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showVideoLinkDialog = false },
            containerColor = AppTheme.extended.cardElevated,
            title = { Text("Add Free Video Link") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "For large videos (over 9 MB), paste a Google Drive or YouTube link (stays locked until paid).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = linkTitle,
                        onValueChange = { if (it.length <= 100) linkTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        colors = AppTextFieldColors()
                    )
                    OutlinedTextField(
                        value = linkUrl,
                        onValueChange = { if (it.length <= 500) linkUrl = it },
                        label = { Text("https:// link") },
                        singleLine = true,
                        colors = AppTextFieldColors()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = linkUrl.trim()
                        if (!clean.startsWith("https://", ignoreCase = true)) {
                            onError("Please enter a valid https:// video link.")
                        } else {
                            attachments += DraftMediaAttachment(
                                localId = UUID.randomUUID().toString(),
                                type = FolderMediaItem.TYPE_VIDEO,
                                title = linkTitle.trim().ifBlank { "Location Video" },
                                mimeType = "text/uri-list",
                                externalUrl = clean
                            )
                            showVideoLinkDialog = false
                        }
                    }
                ) {
                    Text("Add Link")
                }
            },
            dismissButton = {
                TextButton(onClick = { showVideoLinkDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun AdminPhotoCard(
    photo: PhotoListing,
    asset: PhotoAsset?,
    mediaItems: List<FolderMediaItem>,
    playableFiles: Map<String, String>,
    loadingMediaKeys: Set<String>,
    isBusy: Boolean,
    onLoadAsset: () -> Unit,
    onLoadPlayableMedia: (FolderMediaItem) -> Unit,
    onViewFullscreen: (String, String) -> Unit,
    onPlayVideo: (String, String) -> Unit,
    onDelete: () -> Unit
) {
    LaunchedEffect(photo.id) {
        if (asset == null) {
            onLoadAsset()
        }
    }

    GlassCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = photo.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    if (photo.area.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = photo.area,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusPill(
                        text = formatAed(photo.priceAed),
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                    if (photo.soldToUserId.isNotBlank()) {
                        StatusPill(
                            text = "SOLD: ${photo.soldToUserName.ifBlank { "USER" }}",
                            containerColor = AppTheme.extended.success.copy(alpha = 0.18f),
                            contentColor = AppTheme.extended.success
                        )
                    }
                }
            }

            FolderContentsSummaryRow(photo = photo)

            if (asset != null) {
                Base64PhotoView(
                    base64 = asset.imageBase64,
                    contentDescription = photo.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onViewFullscreen(photo.title, asset.imageBase64) }
                        .border(1.dp, AppTheme.extended.borderSubtle, RoundedCornerShape(12.dp))
                )

                // Extra photos strip
                val extraPhotos = mediaItems.filter { it.type == FolderMediaItem.TYPE_PHOTO && it.inlineBase64.isNotBlank() }
                if (extraPhotos.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        extraPhotos.forEach { extra ->
                            Base64PhotoView(
                                base64 = extra.inlineBase64,
                                contentDescription = extra.title,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onViewFullscreen(extra.title, extra.inlineBase64) }
                                    .border(1.dp, AppTheme.extended.borderSubtle, RoundedCornerShape(10.dp))
                            )
                        }
                    }
                }

                // Videos & Audio
                mediaItems.filter { it.type == FolderMediaItem.TYPE_VIDEO }.forEach { video ->
                    val key = "${video.photoId}_${video.id}"
                    VideoPlaybackCard(
                        media = video,
                        cachedFilePath = playableFiles[key],
                        isLoading = key in loadingMediaKeys,
                        onRequestLoad = { onLoadPlayableMedia(video) },
                        onPlayFullscreen = onPlayVideo
                    )
                }
                mediaItems.filter { it.type == FolderMediaItem.TYPE_AUDIO }.forEach { audio ->
                    val key = "${audio.photoId}_${audio.id}"
                    AudioPlaybackCard(
                        media = audio,
                        cachedFilePath = playableFiles[key],
                        isLoading = key in loadingMediaKeys,
                        onRequestLoad = { onLoadPlayableMedia(audio) }
                    )
                }

                if (asset.locationDetails.isNotBlank()) {
                    Text(
                        text = asset.locationDetails,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedButton(
                onClick = onDelete,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_delete_photo_${photo.id}"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AppTheme.extended.danger.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = AppTheme.extended.danger,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete Folder", color = AppTheme.extended.danger)
            }
        }
    }
}

@Composable
fun AdminPaymentFilterRow(
    selectedFilter: PaymentFilter,
    onSelect: (PaymentFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PaymentFilter.entries.forEach { filter ->
            FilterChip(
                selected = selectedFilter == filter,
                onClick = { onSelect(filter) },
                label = { Text(filter.label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                    selectedLabelColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
fun AdminPaymentCard(
    payment: PaymentRequest,
    showRef: Boolean,
    isBusy: Boolean,
    onViewProof: (String, String) -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val (statusLabel, statusColor) = when (payment.status) {
        PaymentRequest.STATUS_APPROVED -> "APPROVED" to AppTheme.extended.success
        PaymentRequest.STATUS_REJECTED -> "REJECTED" to AppTheme.extended.danger
        else -> "PENDING" to AppTheme.extended.warning
    }
    val methodColor = if (payment.method == PaymentRequest.METHOD_EMONEY) {
        AppTheme.extended.success
    } else {
        Color(0xFF42A5FF)
    }

    GlassCard(contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = payment.photoTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${payment.userName} • ${formatAed(payment.amountAed)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (showRef && payment.referenceCode.isNotBlank()) {
                        Text(
                            text = "Ref: ${payment.referenceCode}",
                            fontFamily = JetBrainsMono,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        text = statusLabel,
                        containerColor = statusColor.copy(alpha = 0.16f),
                        contentColor = statusColor
                    )
                    StatusPill(
                        text = payment.methodDisplayName().uppercase(),
                        containerColor = methodColor.copy(alpha = 0.16f),
                        contentColor = methodColor
                    )
                }
            }

            if (payment.note.isNotBlank()) {
                Text(
                    text = "Note: ${payment.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (payment.proofBase64.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onViewProof("Proof — ${payment.userName}", payment.proofBase64)
                        }
                        .border(1.dp, AppTheme.extended.borderSubtle, RoundedCornerShape(12.dp))
                ) {
                    Base64PhotoView(
                        base64 = payment.proofBase64,
                        contentDescription = "Payment screenshot",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (payment.status == PaymentRequest.STATUS_PENDING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onApprove,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("admin_approve_payment_${payment.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppTheme.extended.success,
                            contentColor = Color(0xFF042214)
                        )
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Approve & Unlock", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = onReject,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(0.9f)
                            .height(48.dp)
                            .testTag("admin_reject_payment_${payment.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppTheme.extended.dangerButton,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.Close, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reject", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
