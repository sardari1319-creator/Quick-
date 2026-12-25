package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppSettings
import com.example.data.FolderMediaItem
import com.example.data.PaymentRequest
import com.example.data.PhotoAsset
import com.example.data.PhotoListing
import com.example.data.methodDisplayName
import com.example.ui.components.AudioPlaybackCard
import com.example.ui.components.Base64FullscreenPhotoDialog
import com.example.ui.components.Base64PhotoView
import com.example.ui.components.EmptyVaultCard
import com.example.ui.components.FeedbackBanner
import com.example.ui.components.FolderContentsSummaryRow
import com.example.ui.components.FullscreenVideoDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.MidnightBackdrop
import com.example.ui.components.StatKpiCard
import com.example.ui.components.StatusPill
import com.example.ui.components.VideoPlaybackCard
import com.example.ui.components.copyToClipboard
import com.example.ui.components.extractFirstHttpsUrl
import com.example.ui.components.formatAed
import com.example.ui.components.openSafeExternalUrl
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatBlueEnd
import com.example.ui.theme.StatBlueStart
import com.example.ui.theme.StatGreenEnd
import com.example.ui.theme.StatGreenStart
import com.example.ui.theme.StatPurpleEnd
import com.example.ui.theme.StatPurpleStart
import com.example.viewmodel.AppUiState
import com.example.viewmodel.PaymentFilter
import com.example.viewmodel.UserTab

@Composable
fun UserDashboardScreen(
    state: AppUiState,
    onSelectTab: (UserTab) -> Unit,
    onOpenPayment: (PhotoListing) -> Unit,
    onLoadPhotoAsset: (String) -> Unit,
    onLoadPlayableMedia: (FolderMediaItem) -> Unit,
    onPaymentFilterChange: (PaymentFilter) -> Unit,
    onUpdateSettings: (AppSettings) -> Unit,
    onDismissFeedback: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(enabled = state.activeUserTab != UserTab.PHOTOS) {
        onSelectTab(UserTab.PHOTOS)
    }

    var viewerImage by remember { mutableStateOf<Pair<String, String>?>(null) }
    var viewerVideo by remember { mutableStateOf<Pair<String, String>?>(null) }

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
                        UserNavRailItems(state.activeUserTab, onSelectTab)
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
                                    text = "Hi, ${state.currentUser?.name ?: "Member"}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = state.currentUser?.referenceCode ?: "",
                                        fontFamily = JetBrainsMono,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    StatusPill(
                                        text = "CONNECTED",
                                        containerColor = AppTheme.extended.success.copy(alpha = 0.16f),
                                        contentColor = AppTheme.extended.success
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onSelectTab(UserTab.SETTINGS) },
                                modifier = Modifier.testTag("user_header_settings_button")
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
                                    .widthIn(max = 720.dp)
                            ) {
                                FeedbackBanner(feedback = state.feedback, onDismiss = onDismissFeedback)
                            }
                        }

                        when (state.activeUserTab) {
                            UserTab.PHOTOS -> {
                                item {
                                    val availableCount = state.photos.count { it.id !in state.unlockedPhotoIds }
                                    val ownedCount = state.photos.count { it.id in state.unlockedPhotoIds }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 720.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            StatKpiCard(
                                                icon = Icons.Rounded.Collections,
                                                value = availableCount.toString(),
                                                label = "Available",
                                                startColor = StatBlueStart,
                                                endColor = StatBlueEnd,
                                                modifier = Modifier.weight(1f)
                                            )
                                            StatKpiCard(
                                                icon = Icons.Rounded.LockOpen,
                                                value = ownedCount.toString(),
                                                label = "My Unlocked",
                                                startColor = StatGreenStart,
                                                endColor = StatGreenEnd,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Text(
                                            text = "Once approved, a folder belongs exclusively to you and is automatically removed from everyone else's account.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (state.photos.isEmpty()) {
                                    item {
                                        EmptyVaultCard(
                                            title = "No folders available right now",
                                            subtitle = "New folders uploaded by the Admin will appear here automatically.",
                                            modifier = Modifier.widthIn(max = 720.dp)
                                        )
                                    }
                                } else {
                                    items(state.photos, key = { it.id }) { photo ->
                                        val isMyExclusive = photo.soldToUserId.isNotBlank() &&
                                            photo.soldToUserId == state.currentUser?.userId
                                        val unlocked = isMyExclusive || photo.id in state.unlockedPhotoIds
                                        val pendingPayment = state.payments.any {
                                            it.photoId == photo.id && it.status == PaymentRequest.STATUS_PENDING
                                        }
                                        val asset = state.loadedAssets[photo.id]
                                        val mediaItems = state.loadedMediaByPhoto[photo.id].orEmpty()
                                        val isLoadingAsset = photo.id in state.loadingAssetIds

                                        LaunchedEffect(unlocked, photo.id) {
                                            if (unlocked && asset == null) {
                                                onLoadPhotoAsset(photo.id)
                                            }
                                        }

                                        UserPhotoFolderCard(
                                            photo = photo,
                                            unlocked = unlocked,
                                            isExclusiveOwned = isMyExclusive,
                                            hasPendingPayment = pendingPayment,
                                            asset = asset,
                                            mediaItems = mediaItems,
                                            playableFiles = state.playableFiles,
                                            loadingMediaKeys = state.loadingMediaKeys,
                                            isLoadingAsset = isLoadingAsset,
                                            compact = state.settings.compactPhotoCards,
                                            onPayClick = { onOpenPayment(photo) },
                                            onLoadPlayableMedia = onLoadPlayableMedia,
                                            onViewFullscreen = { t, b -> viewerImage = t to b },
                                            onPlayVideo = { t, p -> viewerVideo = t to p },
                                            onCopied = onShowMessage,
                                            modifier = Modifier.widthIn(max = 720.dp)
                                        )
                                    }
                                }
                            }

                            UserTab.PAYMENTS -> {
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 720.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { onSelectTab(UserTab.PHOTOS) },
                                            modifier = Modifier.testTag("user_payments_back_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = "Back to Photos",
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "My Payments",
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Track Botim & e& money approvals",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 720.dp)
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PaymentFilter.entries.forEach { filter ->
                                            FilterChip(
                                                selected = state.userPaymentFilter == filter,
                                                onClick = { onPaymentFilterChange(filter) },
                                                label = { Text(filter.label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                                )
                                            )
                                        }
                                    }
                                }

                                val filtered = state.payments.filter { p ->
                                    when (state.userPaymentFilter) {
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
                                            subtitle = "When you pay via Botim or e& money, your receipt status will show here.",
                                            modifier = Modifier.widthIn(max = 720.dp)
                                        )
                                    }
                                } else {
                                    items(filtered, key = { it.id }) { payment ->
                                        UserPaymentStatusCard(
                                            payment = payment,
                                            showRef = state.settings.showDocumentIds,
                                            onViewProof = { t, b -> viewerImage = t to b },
                                            modifier = Modifier.widthIn(max = 720.dp)
                                        )
                                    }
                                }
                            }

                            UserTab.SETTINGS -> {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(max = 720.dp)
                                    ) {
                                        SettingsSection(
                                            user = state.currentUser,
                                            isAdmin = false,
                                            paymentConfig = state.paymentConfig,
                                            settings = state.settings,
                                            isBusy = state.isBusy,
                                            onBack = { onSelectTab(UserTab.PHOTOS) },
                                            onSavePaymentConfig = { _, _, _, _, _ -> },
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
                            UserNavBarItems(state.activeUserTab, onSelectTab)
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
}

@Composable
private fun UserPhotoFolderCard(
    photo: PhotoListing,
    unlocked: Boolean,
    isExclusiveOwned: Boolean,
    hasPendingPayment: Boolean,
    asset: PhotoAsset?,
    mediaItems: List<FolderMediaItem>,
    playableFiles: Map<String, String>,
    loadingMediaKeys: Set<String>,
    isLoadingAsset: Boolean,
    compact: Boolean,
    onPayClick: () -> Unit,
    onLoadPlayableMedia: (FolderMediaItem) -> Unit,
    onViewFullscreen: (String, String) -> Unit,
    onPlayVideo: (String, String) -> Unit,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val previewHeight = if (compact) 150.dp else 210.dp

    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Top section: Title + Area + Price ALWAYS visible FIRST
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = photo.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    if (photo.area.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = photo.area,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (unlocked) {
                        AppTheme.extended.success.copy(alpha = 0.18f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (unlocked) AppTheme.extended.success.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    )
                ) {
                    Text(
                        text = when {
                            isExclusiveOwned -> "YOURS ONLY"
                            unlocked -> "UNLOCKED"
                            else -> formatAed(photo.priceAed)
                        },
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (unlocked) AppTheme.extended.success else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            // Show summary badges of everything inside the folder
            FolderContentsSummaryRow(photo = photo)

            // LOCKED: Prominent Pay button ABOVE locked folder preview
            if (!unlocked) {
                if (hasPendingPayment) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AppTheme.extended.warning.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, AppTheme.extended.warning.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.HourglassTop,
                                contentDescription = null,
                                tint = AppTheme.extended.warning,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Payment sent — waiting for Admin approval to unlock everything inside.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AppTheme.extended.warning,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onPayClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("user_resubmit_pay_button_${photo.id}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text("Pay Again / Send New Proof", color = MaterialTheme.colorScheme.onSurface)
                    }
                } else {
                    GradientActionButton(
                        text = "Pay ${formatAed(photo.priceAed)} (Botim / e& money)",
                        icon = Icons.Rounded.Payments,
                        onClick = onPayClick,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "user_pay_button_${photo.id}"
                    )
                }

                // Locked folder visual BELOW Pay button
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 110.dp else 135.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onPayClick)
                        .border(1.dp, AppTheme.extended.borderSubtle, RoundedCornerShape(14.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        StatPurpleStart.copy(alpha = 0.35f),
                                        StatPurpleEnd.copy(alpha = 0.45f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderZip,
                                contentDescription = "Locked folder",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(34.dp)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = AppTheme.extended.warning,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "All photos, video, audio & location locked inside — tap Pay to unlock",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                }
            } else {
                // UNLOCKED: Cover photo + extra photos + videos + audio/voice notes + exact location!
                if (isLoadingAsset && asset == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(previewHeight)
                            .clip(RoundedCornerShape(14.dp))
                            .background(AppTheme.extended.inputSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else if (asset != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(previewHeight)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onViewFullscreen(photo.title, asset.imageBase64) }
                            .border(1.dp, AppTheme.extended.success.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    ) {
                        Base64PhotoView(
                            base64 = asset.imageBase64,
                            contentDescription = photo.title,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.6f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ZoomIn,
                                    contentDescription = "Zoom",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text("Full View", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }

                    // Extra photos strip
                    val extraPhotos = mediaItems.filter { it.type == FolderMediaItem.TYPE_PHOTO && it.inlineBase64.isNotBlank() }
                    if (extraPhotos.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "More Photos (${extraPhotos.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                extraPhotos.forEach { extra ->
                                    Base64PhotoView(
                                        base64 = extra.inlineBase64,
                                        contentDescription = extra.title,
                                        modifier = Modifier
                                            .size(92.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onViewFullscreen(extra.title, extra.inlineBase64) }
                                            .border(1.dp, AppTheme.extended.success.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    )
                                }
                            }
                        }
                    }

                    // Unlocked videos
                    val videos = mediaItems.filter { it.type == FolderMediaItem.TYPE_VIDEO }
                    videos.forEach { video ->
                        val key = "${video.photoId}_${video.id}"
                        VideoPlaybackCard(
                            media = video,
                            cachedFilePath = playableFiles[key],
                            isLoading = key in loadingMediaKeys,
                            onRequestLoad = { onLoadPlayableMedia(video) },
                            onPlayFullscreen = onPlayVideo
                        )
                    }

                    // Unlocked audio / voice notes
                    val audios = mediaItems.filter { it.type == FolderMediaItem.TYPE_AUDIO }
                    audios.forEach { audio ->
                        val key = "${audio.photoId}_${audio.id}"
                        AudioPlaybackCard(
                            media = audio,
                            cachedFilePath = playableFiles[key],
                            isLoading = key in loadingMediaKeys,
                            onRequestLoad = { onLoadPlayableMedia(audio) }
                        )
                    }

                    // Exact location details
                    if (asset.locationDetails.isNotBlank()) {
                        val mapUrl = extractFirstHttpsUrl(asset.locationDetails)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AppTheme.extended.inputSurface,
                            border = BorderStroke(1.dp, AppTheme.extended.success.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = AppTheme.extended.success,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Unlocked Location Details (Private to You)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AppTheme.extended.success
                                    )
                                }
                                Text(
                                    text = asset.locationDetails,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            copyToClipboard(context, "Location", asset.locationDetails)
                                            onCopied("Location copied!")
                                        },
                                        modifier = Modifier.height(48.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, AppTheme.extended.borderSubtle)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Copy")
                                    }
                                    if (mapUrl != null) {
                                        Button(
                                            onClick = { openSafeExternalUrl(context, mapUrl) },
                                            modifier = Modifier.height(48.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Open Map")
                                        }
                                    }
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
private fun UserPaymentStatusCard(
    payment: PaymentRequest,
    showRef: Boolean,
    onViewProof: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val (statusLabel, statusColor) = when (payment.status) {
        PaymentRequest.STATUS_APPROVED -> "APPROVED" to AppTheme.extended.success
        PaymentRequest.STATUS_REJECTED -> "REJECTED" to AppTheme.extended.danger
        else -> "PENDING" to AppTheme.extended.warning
    }

    GlassCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = payment.photoTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${payment.methodDisplayName()} • ${formatAed(payment.amountAed)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = statusLabel,
                    containerColor = statusColor.copy(alpha = 0.16f),
                    contentColor = statusColor
                )
            }
            if (showRef && payment.referenceCode.isNotBlank()) {
                Text(
                    text = "Ref: ${payment.referenceCode}",
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.extended.textMuted
                )
            }
            if (payment.note.isNotBlank()) {
                Text(
                    text = "Note: ${payment.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (payment.proofBase64.isNotBlank()) {
                Base64PhotoView(
                    base64 = payment.proofBase64,
                    contentDescription = "Payment screenshot",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onViewProof("Proof — ${payment.photoTitle}", payment.proofBase64) }
                        .border(1.dp, AppTheme.extended.borderSubtle, RoundedCornerShape(12.dp))
                )
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.UserNavBarItems(
    activeTab: UserTab,
    onSelect: (UserTab) -> Unit
) {
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
        unselectedIconColor = AppTheme.extended.textMuted,
        unselectedTextColor = AppTheme.extended.textMuted
    )
    NavigationBarItem(
        selected = activeTab == UserTab.PHOTOS,
        onClick = { onSelect(UserTab.PHOTOS) },
        icon = { Icon(Icons.Rounded.Collections, contentDescription = "Folders") },
        label = { Text("Folders") },
        colors = colors,
        modifier = Modifier.testTag("user_tab_photos")
    )
    NavigationBarItem(
        selected = activeTab == UserTab.PAYMENTS,
        onClick = { onSelect(UserTab.PAYMENTS) },
        icon = { Icon(Icons.Rounded.Payments, contentDescription = "Payments") },
        label = { Text("Payments") },
        colors = colors,
        modifier = Modifier.testTag("user_tab_payments")
    )
    NavigationBarItem(
        selected = activeTab == UserTab.SETTINGS,
        onClick = { onSelect(UserTab.SETTINGS) },
        icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
        label = { Text("Settings") },
        colors = colors,
        modifier = Modifier.testTag("user_tab_settings")
    )
}

@Composable
private fun UserNavRailItems(
    activeTab: UserTab,
    onSelect: (UserTab) -> Unit
) {
    val colors = NavigationRailItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
        unselectedIconColor = AppTheme.extended.textMuted,
        unselectedTextColor = AppTheme.extended.textMuted
    )
    NavigationRailItem(
        selected = activeTab == UserTab.PHOTOS,
        onClick = { onSelect(UserTab.PHOTOS) },
        icon = { Icon(Icons.Rounded.Collections, contentDescription = "Folders") },
        label = { Text("Folders") },
        colors = colors
    )
    NavigationRailItem(
        selected = activeTab == UserTab.PAYMENTS,
        onClick = { onSelect(UserTab.PAYMENTS) },
        icon = { Icon(Icons.Rounded.Payments, contentDescription = "Payments") },
        label = { Text("Payments") },
        colors = colors
    )
    NavigationRailItem(
        selected = activeTab == UserTab.SETTINGS,
        onClick = { onSelect(UserTab.SETTINGS) },
        icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
        label = { Text("Settings") },
        colors = colors
    )
}
