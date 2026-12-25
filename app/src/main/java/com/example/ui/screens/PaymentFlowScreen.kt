package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ImageCodec
import com.example.data.PaymentConfig
import com.example.data.PaymentRequest
import com.example.data.PhotoListing
import com.example.ui.components.AppTextFieldColors
import com.example.ui.components.Base64PhotoView
import com.example.ui.components.FeedbackBanner
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientActionButton
import com.example.ui.components.MidnightBackdrop
import com.example.ui.components.StatusPill
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatAed
import com.example.ui.theme.AppTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatGreenEnd
import com.example.ui.theme.StatGreenStart
import com.example.ui.theme.StatPurpleEnd
import com.example.ui.theme.StatPurpleStart
import com.example.viewmodel.StatusFeedback
import kotlinx.coroutines.launch

@Composable
fun PaymentFlowScreen(
    photo: PhotoListing,
    paymentConfig: PaymentConfig,
    isBusy: Boolean,
    feedback: StatusFeedback?,
    onBack: () -> Unit,
    onCopyMessage: (String) -> Unit,
    onError: (String) -> Unit,
    onSubmitPayment: (method: String, proofBase64: String, note: String) -> Unit,
    onDismissFeedback: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedMethod by remember { mutableStateOf(PaymentRequest.METHOD_BOTIM) }
    var note by remember { mutableStateOf("") }
    var proofBase64 by remember { mutableStateOf("") }
    var isEncoding by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isEncoding = true
                ImageCodec.encodeUriToBase64(context, uri)
                    .onSuccess { encoded ->
                        proofBase64 = encoded
                    }
                    .onFailure { err ->
                        onError(err.message ?: "Could not load selected screenshot.")
                    }
                isEncoding = false
            }
        }
    }

    val activeNumber = if (selectedMethod == PaymentRequest.METHOD_BOTIM) {
        paymentConfig.botimNumber
    } else {
        paymentConfig.eMoneyNumber
    }
    val activeName = if (selectedMethod == PaymentRequest.METHOD_BOTIM) {
        paymentConfig.botimName
    } else {
        paymentConfig.eMoneyName
    }
    val methodLabel = if (selectedMethod == PaymentRequest.METHOD_BOTIM) "Botim" else "e& money"

    MidnightBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar with Back arrow
            Surface(
                color = AppTheme.extended.headerSurface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, AppTheme.extended.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("payment_back_button")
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
                            text = "Pay & Unlock Photo",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Step 1: Pay • Step 2: Upload Screenshot",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FeedbackBanner(feedback = feedback, onDismiss = onDismissFeedback)

                    // Folder summary & big price badge
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        listOf(StatPurpleStart, StatPurpleEnd)
                                    )
                                )
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                StatusPill(
                                    text = "LOCKED FOLDER",
                                    containerColor = Color.White.copy(alpha = 0.16f),
                                    contentColor = Color.White
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = photo.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                if (photo.area.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = photo.area,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.88f)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                com.example.ui.components.FolderContentsSummaryRow(photo = photo)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = formatAed(photo.priceAed),
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    // Step 1: Choose Botim or e& money
                    GlassCard(contentPadding = PaddingValues(18.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "1. Choose Payment Method",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PaymentMethodCard(
                                    title = "Botim",
                                    subtitle = "Botim Pay transfer",
                                    selected = selectedMethod == PaymentRequest.METHOD_BOTIM,
                                    accent = Color(0xFF42A5FF),
                                    icon = Icons.Rounded.PhoneAndroid,
                                    onClick = { selectedMethod = PaymentRequest.METHOD_BOTIM },
                                    modifier = Modifier.weight(1f),
                                    testTag = "method_botim_card"
                                )
                                PaymentMethodCard(
                                    title = "e& money",
                                    subtitle = "Etisalat wallet",
                                    selected = selectedMethod == PaymentRequest.METHOD_EMONEY,
                                    accent = AppTheme.extended.success,
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    onClick = { selectedMethod = PaymentRequest.METHOD_EMONEY },
                                    modifier = Modifier.weight(1f),
                                    testTag = "method_emoney_card"
                                )
                            }

                            // Active recipient details
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AppTheme.extended.inputSurface,
                                border = BorderStroke(1.dp, AppTheme.extended.borderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Send ${formatAed(photo.priceAed)} via $methodLabel to:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (activeNumber.isBlank()) {
                                        Text(
                                            text = "Admin has not set the $methodLabel number yet. Please contact Admin.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = AppTheme.extended.warning
                                        )
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                if (activeName.isNotBlank()) {
                                                    Text(
                                                        text = activeName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                Text(
                                                    text = activeNumber,
                                                    fontFamily = JetBrainsMono,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 18.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    copyToClipboard(context, "$methodLabel number", activeNumber)
                                                    onCopyMessage("$methodLabel number copied!")
                                                },
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("copy_payment_number_button"),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                                    contentColor = MaterialTheme.colorScheme.primary
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = "Copy number",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Copy")
                                            }
                                        }
                                    }

                                    if (paymentConfig.instructions.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = paymentConfig.instructions,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AppTheme.extended.textMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Step 2: Upload Payment Screenshot
                    GlassCard(contentPadding = PaddingValues(18.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "2. Upload Payment Screenshot",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "After sending the payment on $methodLabel, attach your payment screenshot below. Photo & location unlock as soon as Admin approves.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (proofBase64.isNotBlank()) {
                                Base64PhotoView(
                                    base64 = proofBase64,
                                    contentDescription = "Selected payment screenshot",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.dp, AppTheme.extended.success.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    imagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isEncoding && !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("pick_screenshot_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (proofBase64.isNotBlank()) AppTheme.extended.success else MaterialTheme.colorScheme.primary
                                )
                            ) {
                                if (isEncoding) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Preparing screenshot...", color = MaterialTheme.colorScheme.onSurface)
                                } else {
                                    Icon(
                                        imageVector = if (proofBase64.isNotBlank()) Icons.Rounded.CheckCircle else Icons.Rounded.CloudUpload,
                                        contentDescription = null,
                                        tint = if (proofBase64.isNotBlank()) AppTheme.extended.success else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (proofBase64.isNotBlank()) "Change Screenshot" else "Choose Screenshot from Gallery",
                                        color = if (proofBase64.isNotBlank()) AppTheme.extended.success else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = note,
                                onValueChange = { if (it.length <= 300) note = it },
                                label = { Text("Transaction Ref / Note (optional)") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.ReceiptLong,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                singleLine = true,
                                colors = AppTextFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("payment_note_input")
                            )
                        }
                    }

                    // Step 3: Submit button
                    GradientActionButton(
                        text = if (isBusy) "Submitting..." else "Submit Payment for Approval",
                        icon = Icons.Rounded.CheckCircle,
                        enabled = !isBusy && !isEncoding && proofBase64.isNotBlank(),
                        onClick = { onSubmitPayment(selectedMethod, proofBase64, note) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "submit_payment_button"
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        listOf(StatGreenStart.copy(alpha = 0.25f), StatGreenEnd.copy(alpha = 0.25f))
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .border(1.dp, AppTheme.extended.success.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "Secure Lock: Photo and exact location stay protected until Admin verifies and approves your payment.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentMethodCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else AppTheme.extended.inputSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else AppTheme.extended.borderSubtle
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.extended.textMuted
            )
        }
    }
}
