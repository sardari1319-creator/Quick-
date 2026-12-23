package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.PaymentRequest
import com.example.data.PhotoItem
import com.example.data.UserProfile
import com.example.ui.components.AppTextFieldColors
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyVaultCard
import com.example.ui.components.FeedbackBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StatKpiCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatAed
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatBlueEnd
import com.example.ui.theme.StatBlueStart
import com.example.ui.theme.StatCyanEnd
import com.example.ui.theme.StatCyanStart
import com.example.ui.theme.StatGreenEnd
import com.example.ui.theme.StatGreenStart
import com.example.ui.theme.StatOrangeEnd
import com.example.ui.theme.StatOrangeStart
import com.example.ui.theme.StatPurpleEnd
import com.example.ui.theme.StatPurpleStart
import com.example.viewmodel.MainUiState
import com.example.viewmodel.PaymentFilter

@Composable
fun AdminUsersSection(
    state: MainUiState,
    onCreateUser: (name: String, email: String, password: String, onSuccess: () -> Unit) -> Unit,
    onToggleStatus: (UserProfile) -> Unit,
    onDeleteUser: (UserProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var newName by rememberSaveable { mutableStateOf("") }
    var newEmail by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var pendingDeleteUser by remember { mutableStateOf<UserProfile?>(null) }

    pendingDeleteUser?.let { user ->
        ConfirmActionDialog(
            title = "Delete user account?",
            message = "Delete ${user.name.ifBlank { user.email }}? This action cannot be undone.",
            confirmText = "Delete",
            onConfirm = {
                pendingDeleteUser = null
                onDeleteUser(user)
            },
            onDismiss = { pendingDeleteUser = null }
        )
    }

    val filteredUsers = remember(state.users, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) state.users
        else state.users.filter {
            it.name.lowercase().contains(q) ||
                it.email.lowercase().contains(q) ||
                it.id.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.dashboard_overview),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.dashboard_overview_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2x2 vibrant KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatKpiCard(
                        icon = Icons.Rounded.Group,
                        value = state.totalUsers.toString(),
                        label = "Total users",
                        startColor = StatBlueStart,
                        endColor = StatBlueEnd,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        icon = Icons.Rounded.PhotoLibrary,
                        value = state.totalPhotos.toString(),
                        label = "Photos in library",
                        startColor = StatCyanStart,
                        endColor = StatCyanEnd,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatKpiCard(
                        icon = Icons.Rounded.HourglassTop,
                        value = state.pendingRequestsCount.toString(),
                        label = "Pending requests",
                        startColor = StatPurpleStart,
                        endColor = StatPurpleEnd,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        icon = Icons.Rounded.AttachMoney,
                        value = formatAed(state.approvedEarningsAed),
                        label = "Approved earnings",
                        startColor = StatGreenStart,
                        endColor = StatGreenEnd,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AppTheme.extended.cardElevated.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, AppTheme.extended.borderSubtle)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AppTheme.extended.info,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.dashboard_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Create User Form
        item {
            GlassCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.create_user_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Name") },
                    placeholder = { Text("User name") },
                    singleLine = true,
                    colors = AppTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_new_user_name_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = newEmail,
                    onValueChange = { newEmail = it },
                    label = { Text("Email") },
                    placeholder = { Text("User email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = AppTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_new_user_email_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("Temporary password (min 6 chars)") },
                    placeholder = { Text("Temporary password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = AppTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_new_user_password_input")
                )
                Spacer(modifier = Modifier.height(14.dp))
                GradientActionButton(
                    text = if (state.creatingUser) "Creating user…" else "Create user",
                    icon = Icons.Rounded.PersonAdd,
                    enabled = !state.creatingUser,
                    onClick = {
                        onCreateUser(newName, newEmail, newPassword) {
                            newName = ""
                            newEmail = ""
                            newPassword = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "admin_create_user_button"
                )
                if (state.userFeedback != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FeedbackBanner(feedback = state.userFeedback)
                }
            }
        }

        // Users List Header + Search
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.users_list_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StatusPill(
                    text = "${filteredUsers.size} ACCOUNTS",
                    containerColor = AppTheme.extended.cardElevated,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (state.users.size > 3) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search users by name or email") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    singleLine = true,
                    colors = AppTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_users_search_input")
                )
            }
        }

        if (state.isLoadingUsers && state.users.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        } else if (filteredUsers.isEmpty()) {
            item {
                EmptyVaultCard(
                    title = "No users found",
                    subtitle = "Create a new customer account above to grant access."
                )
            }
        } else {
            items(filteredUsers, key = { it.id }) { user ->
                val isMutating = user.id in state.mutatingUserIds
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
                                text = user.name.ifBlank { user.email.ifBlank { user.id } },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = user.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (state.settings.showDocumentIds) {
                                Text(
                                    text = "ID: ${user.id}",
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppTheme.extended.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(
                            text = if (user.active) "ACTIVE" else "INACTIVE",
                            containerColor = (if (user.active) AppTheme.extended.success else AppTheme.extended.danger).copy(alpha = 0.16f),
                            contentColor = if (user.active) AppTheme.extended.success else AppTheme.extended.danger
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onToggleStatus(user) },
                            enabled = !isMutating,
                            border = BorderStroke(1.dp, AppTheme.extended.borderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_user_toggle_${user.id}")
                        ) {
                            Text(if (user.active) "Deactivate" else "Activate")
                        }
                        Button(
                            onClick = {
                                if (state.settings.confirmBeforeDelete) {
                                    pendingDeleteUser = user
                                } else {
                                    onDeleteUser(user)
                                }
                            },
                            enabled = !isMutating,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppTheme.extended.dangerButton,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_user_delete_${user.id}")
                        ) {
                            if (isMutating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delete")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
fun AdminPhotosSection(
    state: MainUiState,
    onUploadPhoto: (name: String, location: String, priceText: String, uri: Uri?, onSuccess: () -> Unit) -> Unit,
    onDeletePhoto: (PhotoItem) -> Unit,
    onOpenImage: (title: String, url: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var photoName by rememberSaveable { mutableStateOf("") }
    var photoLocation by rememberSaveable { mutableStateOf("") }
    var photoPrice by rememberSaveable { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var pendingDeletePhoto by remember { mutableStateOf<PhotoItem?>(null) }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedUri = uri
    }

    pendingDeletePhoto?.let { photo ->
        ConfirmActionDialog(
            title = "Delete photo?",
            message = "Remove \"${photo.name}\" from the photo library and storage?",
            confirmText = "Delete",
            onConfirm = {
                pendingDeletePhoto = null
                onDeletePhoto(photo)
            },
            onDismiss = { pendingDeletePhoto = null }
        )
    }

    val imageHeight = if (state.settings.compactPhotoCards) 140.dp else 210.dp

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatKpiCard(
                    icon = Icons.Rounded.PhotoLibrary,
                    value = state.totalPhotos.toString(),
                    label = "Photo library",
                    startColor = StatCyanStart,
                    endColor = StatCyanEnd,
                    modifier = Modifier.weight(1f)
                )
                StatKpiCard(
                    icon = Icons.Rounded.LocationOn,
                    value = "GPS",
                    label = "Location details",
                    startColor = StatOrangeStart,
                    endColor = StatOrangeEnd,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Upload photo card
        item {
            GlassCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Upload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.upload_photo_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = photoName,
                    onValueChange = { photoName = it },
                    label = { Text("Photo name") },
                    placeholder = { Text("Photo name") },
                    singleLine = true,
                    colors = AppTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_photo_name_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = photoLocation,
                    onValueChange = { photoLocation = it },
                    label = { Text("Location / details") },
                    placeholder = { Text("Coordinates or location notes") },
                    minLines = 2,
                    maxLines = 4,
                    colors = AppTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_photo_location_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = photoPrice,
                    onValueChange = { photoPrice = it },
                    label = { Text("Price (AED)") },
                    placeholder = { Text("0.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = AppTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_photo_price_input")
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Zero-permission Photo Picker button & preview
                if (selectedUri != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    ) {
                        SubcomposeAsyncImage(
                            model = selectedUri,
                            contentDescription = "Selected photo preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(150.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                OutlinedButton(
                    onClick = {
                        pickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    border = BorderStroke(1.dp, AppTheme.extended.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_pick_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (selectedUri == null) "Choose photo (max 12 MB)" else "Change selected photo")
                }

                Spacer(modifier = Modifier.height(12.dp))
                GradientActionButton(
                    text = if (state.uploadingPhoto) "Uploading photo…" else "Upload photo",
                    icon = Icons.Rounded.Upload,
                    enabled = !state.uploadingPhoto,
                    onClick = {
                        onUploadPhoto(photoName, photoLocation, photoPrice, selectedUri) {
                            photoName = ""
                            photoLocation = ""
                            photoPrice = ""
                            selectedUri = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "admin_upload_photo_button"
                )
                if (state.photoFeedback != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FeedbackBanner(feedback = state.photoFeedback)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.photo_library_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StatusPill(
                    text = "ADMIN PREVIEW",
                    containerColor = AppTheme.extended.cardElevated,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                    title = "No photos uploaded yet",
                    subtitle = "Upload a location photo above to make it available for purchase."
                )
            }
        } else {
            items(state.photos, key = { it.id }) { photo ->
                val isDeleting = photo.id in state.deletingPhotoIds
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
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (photo.imageUrl.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        SubcomposeAsyncImage(
                            model = photo.imageUrl,
                            contentDescription = photo.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(imageHeight)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, AppTheme.extended.borderSubtle, RoundedCornerShape(12.dp))
                                .clickable { onOpenImage(photo.name, photo.imageUrl) },
                            loading = {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(imageHeight)
                                        .background(AppTheme.extended.inputSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (state.settings.confirmBeforeDelete) {
                                pendingDeletePhoto = photo
                            } else {
                                onDeletePhoto(photo)
                            }
                        },
                        enabled = !isDeleting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppTheme.extended.dangerButton,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_delete_photo_${photo.id}")
                    ) {
                        if (isDeleting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete photo")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
fun AdminPaymentsSection(
    state: MainUiState,
    onFilterChange: (PaymentFilter) -> Unit,
    onApprove: (PaymentRequest) -> Unit,
    onReject: (PaymentRequest) -> Unit,
    onOpenProof: (title: String, url: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val photoMap = remember(state.photos) { state.photoById }
    val userMap = remember(state.users) { state.userById }
    val filteredPayments = remember(state.adminPayments, state.adminPaymentFilter) {
        when (state.adminPaymentFilter) {
            PaymentFilter.ALL -> state.adminPayments
            PaymentFilter.PENDING -> state.adminPayments.filter { it.isPending }
            PaymentFilter.APPROVED -> state.adminPayments.filter { it.isApproved }
            PaymentFilter.REJECTED -> state.adminPayments.filter { it.isRejected }
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatKpiCard(
                    icon = Icons.Rounded.Payments,
                    value = state.pendingRequestsCount.toString(),
                    label = "Pending requests",
                    startColor = StatPurpleStart,
                    endColor = StatPurpleEnd,
                    modifier = Modifier.weight(1f)
                )
                StatKpiCard(
                    icon = Icons.Rounded.AttachMoney,
                    value = formatAed(state.approvedEarningsAed),
                    label = "Approved earnings",
                    startColor = StatGreenStart,
                    endColor = StatGreenEnd,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.payments_title),
                    style = MaterialTheme.typography.titleLarge,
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
                            selected = state.adminPaymentFilter == filter,
                            onClick = { onFilterChange(filter) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("admin_payment_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (state.isLoadingPayments && state.adminPayments.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        } else if (filteredPayments.isEmpty()) {
            item {
                EmptyVaultCard(
                    title = "No payment requests",
                    subtitle = "Customer payment proof submissions will appear here for review."
                )
            }
        } else {
            items(filteredPayments, key = { it.id }) { payment ->
                val photoName = photoMap[payment.photoId]?.name ?: payment.photoId
                val userLabel = userMap[payment.uid]?.let { u ->
                    u.name.ifBlank { u.email }
                } ?: payment.uid
                val isMutating = payment.id in state.mutatingPaymentIds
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
                                text = "User: $userLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (state.settings.showDocumentIds) {
                                Text(
                                    text = "Photo ID: ${payment.photoId} • UID: ${payment.uid}",
                                    fontFamily = JetBrainsMono,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AppTheme.extended.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(
                            text = payment.status.uppercase(),
                            containerColor = badgeBg,
                            contentColor = badgeFg
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    StatusPill(
                        text = formatAed(payment.price),
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        contentColor = MaterialTheme.colorScheme.primary
                    )

                    if (payment.proofUrl.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onOpenProof("Proof • $photoName", payment.proofUrl) },
                            border = BorderStroke(1.dp, AppTheme.extended.borderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_view_proof_${payment.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("View payment proof")
                        }
                    }

                    if (payment.isPending) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GradientActionButton(
                                text = if (isMutating) "Working…" else "Approve",
                                icon = Icons.Rounded.Check,
                                enabled = !isMutating,
                                onClick = { onApprove(payment) },
                                modifier = Modifier.weight(1f),
                                testTag = "admin_approve_payment_${payment.id}"
                            )
                            Button(
                                onClick = { onReject(payment) },
                                enabled = !isMutating,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AppTheme.extended.dangerButton,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("admin_reject_payment_${payment.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reject")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
