package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.Coil
import coil.ImageLoader
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.UserDashboardScreen
import com.example.ui.theme.PhotoLocationTheme
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.SessionState

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Coil globally with the authenticated OkHttpClient so protected
        // Appwrite storage photos and payment proofs load cleanly with session cookies.
        Coil.setImageLoader(
            ImageLoader.Builder(applicationContext)
                .okHttpClient(viewModel.imageOkHttpClient)
                .crossfade(true)
                .build()
        )

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            PhotoLocationTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current

                // Pause background polling when app goes to background, resume cleanly when visible.
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_START -> viewModel.startPolling()
                            Lifecycle.Event.ON_STOP -> viewModel.stopPolling()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                AnimatedContent(
                    targetState = state.session,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "root_session_transition"
                ) { session ->
                    when (session) {
                        is SessionState.Checking -> LoginScreen(
                            isCheckingSession = true,
                            isLoggingIn = false,
                            initialKeepSignedIn = state.settings.keepSignedIn,
                            backendConfig = state.backendConfig,
                            isTestingConnection = state.isTestingConnection,
                            feedback = state.loginMessage,
                            backendConfigFeedback = state.backendConfigFeedback,
                            onLogin = viewModel::login,
                            onTestBackendConfig = { endpoint, projectId, apiKey ->
                                viewModel.testBackendConfig(endpoint, projectId, apiKey, forModal = true)
                            },
                            onSaveBackendConfig = viewModel::saveBackendConfig,
                            onClearBackendApiKey = viewModel::clearBackendApiKey,
                            onResetBackendConfig = viewModel::resetBackendConfig,
                            onDismissBackendConfigFeedback = viewModel::clearBackendConfigFeedback
                        )
                        is SessionState.LoggedOut -> LoginScreen(
                            isCheckingSession = false,
                            isLoggingIn = state.isLoggingIn,
                            initialKeepSignedIn = state.settings.keepSignedIn,
                            backendConfig = state.backendConfig,
                            isTestingConnection = state.isTestingConnection,
                            feedback = state.loginMessage,
                            backendConfigFeedback = state.backendConfigFeedback,
                            onLogin = viewModel::login,
                            onTestBackendConfig = { endpoint, projectId, apiKey ->
                                viewModel.testBackendConfig(endpoint, projectId, apiKey, forModal = true)
                            },
                            onSaveBackendConfig = viewModel::saveBackendConfig,
                            onClearBackendApiKey = viewModel::clearBackendApiKey,
                            onResetBackendConfig = viewModel::resetBackendConfig,
                            onDismissBackendConfigFeedback = viewModel::clearBackendConfigFeedback
                        )
                        is SessionState.Authenticated -> {
                            if (session.account.isAdmin) {
                                AdminDashboardScreen(
                                    account = session.account,
                                    state = state,
                                    onSelectTab = viewModel::selectAdminTab,
                                    onRefresh = { viewModel.refreshAll(silent = false) },
                                    onDismissGlobalFeedback = viewModel::dismissGlobalFeedback,
                                    onCreateUser = viewModel::createUser,
                                    onToggleUserStatus = viewModel::toggleUserStatus,
                                    onDeleteUser = viewModel::deleteUser,
                                    onUploadPhoto = viewModel::uploadPhoto,
                                    onDeletePhoto = viewModel::deletePhoto,
                                    onPaymentFilterChange = viewModel::setAdminPaymentFilter,
                                    onApprovePayment = viewModel::approvePayment,
                                    onRejectPayment = viewModel::rejectPayment,
                                    onUpdateSettings = viewModel::updateSettings,
                                    onVerifySession = viewModel::verifySessionNow,
                                    onTestConnection = viewModel::testConnection,
                                    onTestBackendConfig = { endpoint, projectId, apiKey ->
                                        viewModel.testBackendConfig(endpoint, projectId, apiKey, forModal = true)
                                    },
                                    onSaveBackendConfig = viewModel::saveBackendConfig,
                                    onClearBackendApiKey = viewModel::clearBackendApiKey,
                                    onResetBackendConfig = viewModel::resetBackendConfig,
                                    onDismissBackendConfigFeedback = viewModel::clearBackendConfigFeedback,
                                    onShowSettingsFeedback = viewModel::showSettingsFeedback,
                                    onLogout = viewModel::logout
                                )
                            } else {
                                UserDashboardScreen(
                                    account = session.account,
                                    state = state,
                                    onSelectTab = viewModel::selectUserTab,
                                    onRefresh = { viewModel.refreshAll(silent = false) },
                                    onDismissGlobalFeedback = viewModel::dismissGlobalFeedback,
                                    onSubmitPaymentProof = viewModel::submitPaymentProof,
                                    onPaymentFilterChange = viewModel::setUserPaymentFilter,
                                    onUpdateSettings = viewModel::updateSettings,
                                    onVerifySession = viewModel::verifySessionNow,
                                    onTestConnection = viewModel::testConnection,
                                    onTestBackendConfig = { endpoint, projectId, apiKey ->
                                        viewModel.testBackendConfig(endpoint, projectId, apiKey, forModal = true)
                                    },
                                    onSaveBackendConfig = viewModel::saveBackendConfig,
                                    onClearBackendApiKey = viewModel::clearBackendApiKey,
                                    onResetBackendConfig = viewModel::resetBackendConfig,
                                    onDismissBackendConfigFeedback = viewModel::clearBackendConfigFeedback,
                                    onShowSettingsFeedback = viewModel::showSettingsFeedback,
                                    onLogout = viewModel::logout
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
