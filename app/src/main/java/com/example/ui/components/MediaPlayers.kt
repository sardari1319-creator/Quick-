package com.example.ui.components

import android.media.MediaPlayer
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.FolderMediaItem
import com.example.data.MediaCodec
import com.example.data.PhotoListing
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MidnightBgDeep
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FolderContentsSummaryRow(
    photo: PhotoListing,
    modifier: Modifier = Modifier
) {
    val photoCount = photo.photoCount.coerceAtLeast(1)
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        StatusPill(
            text = if (photoCount == 1) "1 PHOTO" else "$photoCount PHOTOS",
            icon = Icons.Rounded.PhotoLibrary,
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            contentColor = MaterialTheme.colorScheme.primary
        )
        if (photo.videoCount > 0) {
            StatusPill(
                text = if (photo.videoCount == 1) "1 VIDEO" else "${photo.videoCount} VIDEOS",
                icon = Icons.Rounded.Videocam,
                containerColor = AppTheme.extended.violet.copy(alpha = 0.18f),
                contentColor = AppTheme.extended.violet
            )
        }
        if (photo.audioCount > 0) {
            StatusPill(
                text = if (photo.audioCount == 1) "1 AUDIO" else "${photo.audioCount} AUDIOS",
                icon = Icons.Rounded.Audiotrack,
                containerColor = AppTheme.extended.warning.copy(alpha = 0.18f),
                contentColor = AppTheme.extended.warning
            )
        }
        if (photo.hasLocation) {
            StatusPill(
                text = "LOCATION",
                icon = Icons.Rounded.LocationOn,
                containerColor = AppTheme.extended.success.copy(alpha = 0.16f),
                contentColor = AppTheme.extended.success
            )
        }
    }
}

@Composable
fun AudioPlaybackCard(
    media: FolderMediaItem,
    cachedFilePath: String?,
    isLoading: Boolean,
    onRequestLoad: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isPlaying by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var positionSec by remember { mutableIntStateOf(0) }
    var durationSec by remember { mutableIntStateOf(media.durationSec) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(media.id) {
        onDispose {
            runCatching { player?.stop() }
            runCatching { player?.release() }
            player = null
            isPlaying = false
        }
    }

    LaunchedEffect(isPlaying, player) {
        while (isPlaying && player != null) {
            val mp = player ?: break
            runCatching {
                if (mp.isPlaying) {
                    val dur = mp.duration.coerceAtLeast(1)
                    val pos = mp.currentPosition.coerceIn(0, dur)
                    progress = pos.toFloat() / dur.toFloat()
                    positionSec = pos / 1000
                    durationSec = dur / 1000
                } else {
                    isPlaying = false
                }
            }
            delay(250)
        }
    }

    // Auto-start playback once file finishes loading if user tapped play earlier
    var autoStartWhenReady by remember { mutableStateOf(false) }
    LaunchedEffect(cachedFilePath, autoStartWhenReady) {
        if (autoStartWhenReady && cachedFilePath != null) {
            autoStartWhenReady = false
            runCatching {
                player?.release()
                val mp = MediaPlayer().apply {
                    setDataSource(cachedFilePath)
                    prepare()
                    setOnCompletionListener {
                        isPlaying = false
                        progress = 0f
                        positionSec = 0
                    }
                    start()
                }
                player = mp
                durationSec = (mp.duration / 1000).coerceAtLeast(media.durationSec)
                isPlaying = true
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = AppTheme.extended.inputSurface,
        border = BorderStroke(1.dp, AppTheme.extended.warning.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = AppTheme.extended.warning.copy(alpha = 0.2f),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (cachedFilePath == null) {
                                autoStartWhenReady = true
                                onRequestLoad()
                            } else {
                                val existing = player
                                if (existing != null) {
                                    runCatching {
                                        if (existing.isPlaying) {
                                            existing.pause()
                                            isPlaying = false
                                        } else {
                                            existing.start()
                                            isPlaying = true
                                        }
                                    }
                                } else {
                                    runCatching {
                                        val mp = MediaPlayer().apply {
                                            setDataSource(cachedFilePath)
                                            prepare()
                                            setOnCompletionListener {
                                                isPlaying = false
                                                progress = 0f
                                                positionSec = 0
                                            }
                                            start()
                                        }
                                        player = mp
                                        durationSec = (mp.duration / 1000).coerceAtLeast(media.durationSec)
                                        isPlaying = true
                                    }
                                }
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier.testTag("audio_play_button_${media.id}")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = AppTheme.extended.warning
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause audio" else "Play audio",
                                tint = AppTheme.extended.warning
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = media.title.ifBlank { "Audio Note" },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${MediaCodec.formatDuration(positionSec)} / ${MediaCodec.formatDuration(durationSec)}" +
                            if (media.sizeBytes > 0L) " • ${MediaCodec.formatFileSize(media.sizeBytes)}" else "",
                        fontFamily = JetBrainsMono,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.extended.textMuted
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Audiotrack,
                    contentDescription = null,
                    tint = AppTheme.extended.warning.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                color = AppTheme.extended.warning,
                trackColor = AppTheme.extended.borderSubtle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
fun VideoPlaybackCard(
    media: FolderMediaItem,
    cachedFilePath: String?,
    isLoading: Boolean,
    onRequestLoad: () -> Unit,
    onPlayFullscreen: (title: String, filePath: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var openWhenReady by remember { mutableStateOf(false) }

    LaunchedEffect(cachedFilePath, openWhenReady) {
        if (openWhenReady && cachedFilePath != null) {
            openWhenReady = false
            onPlayFullscreen(media.title.ifBlank { "Location Video" }, cachedFilePath)
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = AppTheme.extended.inputSurface,
        border = BorderStroke(1.dp, AppTheme.extended.violet.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppTheme.extended.violet.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = "Video",
                    tint = AppTheme.extended.violet
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = media.title.ifBlank { "Location Video" },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildList {
                    if (media.durationSec > 0) add(MediaCodec.formatDuration(media.durationSec))
                    if (media.sizeBytes > 0L) add(MediaCodec.formatFileSize(media.sizeBytes))
                    if (media.externalUrl.isNotBlank()) add("Video Link")
                }.joinToString(" • ")
                Text(
                    text = meta.ifBlank { "Tap to watch video" },
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.extended.textMuted
                )
            }
            if (media.externalUrl.isNotBlank()) {
                Button(
                    onClick = { openSafeExternalUrl(context, media.externalUrl) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("video_open_link_${media.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppTheme.extended.violet,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Watch")
                }
            } else {
                Button(
                    onClick = {
                        if (cachedFilePath != null) {
                            onPlayFullscreen(media.title.ifBlank { "Location Video" }, cachedFilePath)
                        } else {
                            openWhenReady = true
                            onRequestLoad()
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("video_play_button_${media.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppTheme.extended.violet,
                        contentColor = Color.White
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isLoading) "Loading" else "Play")
                }
            }
        }
    }
}

@Composable
fun FullscreenVideoDialog(
    title: String,
    filePath: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MidnightBgDeep)
        ) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        val controller = MediaController(ctx)
                        controller.setAnchorView(this)
                        setMediaController(controller)
                        setVideoURI(Uri.fromFile(java.io.File(filePath)))
                        setOnPreparedListener { mp ->
                            mp.isLooping = false
                            start()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.65f)) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("video_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.65f)) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("video_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}
