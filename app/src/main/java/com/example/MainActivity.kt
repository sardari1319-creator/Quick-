package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.initializer
import com.example.auth.AuthResult
import com.example.auth.GoogleAuthHelper
import com.example.auth.authStateFlow
import com.example.data.FirebaseRepository
import com.example.data.SettingsStore
import com.example.ui.components.MidnightBackdrop
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.PaymentFlowScreen
import com.example.ui.screens.PendingApprovalScreen
import com.example.ui.screens.UserDashboardScreen
import com.example.ui.theme.PhotoLocationTheme
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.StatusFeedback
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            PhotoLocationTheme {
                PhotoLocationRoot()
            }
        }
    }
}

@Composable
private fun PhotoLocationRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var isSigningIn by remember { mutableStateOf(false) }
    var authFeedback by remember { mutableStateOf<StatusFeedback?>(null) }
    var attemptedAutoSignIn by remember { mutableStateOf(false) }

    LaunchedEffect(currentUser) {
        if (currentUser == null && !attemptedAutoSignIn) {
            attemptedAutoSignIn = true
            isSigningIn = true
            when (val res = GoogleAuthHelper.attemptAutoSignIn(context)) {
                is AuthResult.Success -> authFeedback = null
                is AuthResult.Error -> authFeedback = StatusFeedback(res.message, isError = true)
                AuthResult.Cancelled, AuthResult.NoCredential -> Unit
            }
            isSigningIn = false
        }
    }

    AnimatedContent(
        targetState = currentUser,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "auth_root"
    ) { user ->
        if (user == null) {
            AuthScreen(
                isSigningIn = isSigningIn,
                feedback = authFeedback,
                onGoogleSignIn = {
                    scope.launch {
                        isSigningIn = true
                        authFeedback = null
                        when (val res = GoogleAuthHelper.signInWithGoogle(context)) {
                            is AuthResult.Success -> authFeedback = null
                            AuthResult.Cancelled -> Unit
                            AuthResult.NoCredential -> {
                                authFeedback = StatusFeedback("No Google account found on device.", isError = true)
                            }
                            is AuthResult.Error -> {
                                authFeedback = StatusFeedback(res.message, isError = true)
                            }
                        }
                        isSigningIn = false
                    }
                },
                onDismissFeedback = { authFeedback = null }
            )
        } else {
            key(user.uid) {
                AuthenticatedAppContent(
                    firebaseUser = user,
                    onSignOut = {
                        scope.launch {
                            GoogleAuthHelper.signOut(context)
                            authFeedback = StatusFeedback("Signed out successfully.")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedAppContent(
    firebaseUser: FirebaseUser,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val databaseId = remember(appContext) {
        appContext.getString(R.string.firestore_database_id)
    }

    val viewModel: AppViewModel = viewModel(
        key = firebaseUser.uid,
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(databaseId)
                AppViewModel(
                    firebaseUser = firebaseUser,
                    repository = FirebaseRepository(db),
                    settingsStore = SettingsStore(appContext)
                )
            }
        }
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when {
        state.isBootstrapping -> {
            MidnightBackdrop {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Loading your account...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        state.errorMessage != null && state.currentUser == null -> {
            MidnightBackdrop {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = state.errorMessage ?: "Connection error",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(onClick = viewModel::bootstrap) {
                            Text("Retry")
                        }
                        Button(onClick = onSignOut) {
                            Text("Sign out")
                        }
                    }
                }
            }
        }

        state.isAdmin -> {
            AdminDashboardScreen(
                state = state,
                onSelectTab = viewModel::selectAdminTab,
                onToggleUserActive = viewModel::setUserActive,
                onDeleteUser = viewModel::deleteUser,
                onUploadPhotoFolder = viewModel::uploadPhotoFolder,
                onLoadPhotoAsset = { viewModel.loadPhotoAsset(it) },
                onLoadPlayableMedia = { media -> viewModel.loadPlayableMedia(context, media) },
                onDeletePhoto = viewModel::deletePhoto,
                onPaymentFilterChange = viewModel::setAdminPaymentFilter,
                onApprovePayment = viewModel::approvePayment,
                onRejectPayment = viewModel::rejectPayment,
                onSavePaymentConfig = viewModel::savePaymentConfig,
                onUpdateSettings = viewModel::updateSettings,
                onDismissFeedback = viewModel::dismissFeedback,
                onShowError = { viewModel.showFeedback(it, isError = true) },
                onShowMessage = { viewModel.showFeedback(it, isError = false) },
                onSignOut = onSignOut
            )
        }

        state.currentUser != null && !state.currentUser!!.active -> {
            PendingApprovalScreen(
                user = state.currentUser!!,
                feedback = state.feedback,
                onCopied = { viewModel.showFeedback(it) },
                onRefresh = viewModel::bootstrap,
                onSignOut = onSignOut,
                onDismissFeedback = viewModel::dismissFeedback
            )
        }

        state.selectedPhotoForPayment != null -> {
            val selected = state.selectedPhotoForPayment!!
            PaymentFlowScreen(
                photo = selected,
                paymentConfig = state.paymentConfig,
                isBusy = state.isBusy,
                feedback = state.feedback,
                onBack = viewModel::closePaymentFlow,
                onCopyMessage = { viewModel.showFeedback(it) },
                onError = { viewModel.showFeedback(it, isError = true) },
                onSubmitPayment = { method, proofBase64, note ->
                    viewModel.submitPayment(
                        photo = selected,
                        method = method,
                        proofBase64 = proofBase64,
                        note = note,
                        onSubmitted = {}
                    )
                },
                onDismissFeedback = viewModel::dismissFeedback
            )
        }

        else -> {
            UserDashboardScreen(
                state = state,
                onSelectTab = viewModel::selectUserTab,
                onOpenPayment = viewModel::openPaymentFlow,
                onLoadPhotoAsset = { viewModel.loadPhotoAsset(it) },
                onLoadPlayableMedia = { media -> viewModel.loadPlayableMedia(context, media) },
                onPaymentFilterChange = viewModel::setUserPaymentFilter,
                onUpdateSettings = viewModel::updateSettings,
                onDismissFeedback = viewModel::dismissFeedback,
                onShowMessage = { viewModel.showFeedback(it) },
                onSignOut = onSignOut
            )
        }
    }
}
