package com.v2ray.ang.ui.kumo

import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.AngApplication
import com.v2ray.ang.R
import com.v2ray.ang.core.LauncherManager
import com.v2ray.ang.enums.PermissionType
import com.v2ray.ang.handler.SettingsManager
import com.v2ray.ang.ui.base.HelperBaseComponentActivity
import com.v2ray.ang.ui.kumo.components.KumoLanguageOnboardingScreen
import com.v2ray.ang.ui.kumo.components.KumoSplashScreen
import com.v2ray.ang.ui.kumo.components.KumoToastManager
import com.v2ray.ang.ui.kumo.components.ToastType
import com.v2ray.ang.ui.kumo.theme.KumoTheme
import com.v2ray.ang.ui.main.MainAction
import com.v2ray.ang.ui.main.MainRepository
import com.v2ray.ang.ui.main.MainViewModel

class KumoMainActivity : HelperBaseComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels {
        MainViewModel.Factory(application, MainRepository(application as AngApplication))
    }

    private val requestVpnPermission =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == RESULT_OK) startV2Ray()
        }

    private var wasBackgrounded = false
    private var suppressNextBackgroundRefresh = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mainViewModel.onAction(MainAction.Initialize)
        if (savedInstanceState == null) {
            mainViewModel.onAction(MainAction.RefreshSubscriptionsOnAppOpen)
        }
    }

    override fun onStart() {
        super.onStart()
        if (wasBackgrounded) {
            wasBackgrounded = false
            if (suppressNextBackgroundRefresh) {
                suppressNextBackgroundRefresh = false
            } else {
                mainViewModel.onAction(MainAction.RefreshSubscriptionsOnAppOpen)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            wasBackgrounded = true
        }
    }

    @Composable
    override fun ScreenContent() {
        BackHandler { moveTaskToBack(false) }

        KumoTheme {
            val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
            var isSplashFinished by rememberSaveable {
                mutableStateOf(false)
            }
            var hasRequestedNotificationPermission by rememberSaveable {
                mutableStateOf(false)
            }

            LaunchedEffect(uiState.requiresLanguageSelection) {
                if (!uiState.requiresLanguageSelection && !hasRequestedNotificationPermission) {
                    hasRequestedNotificationPermission = true
                    checkAndRequestPermission(PermissionType.POST_NOTIFICATIONS) {}
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                if (uiState.requiresLanguageSelection) {
                    KumoLanguageOnboardingScreen(
                        onConfirmLanguage = { languageCode ->
                            mainViewModel.onAction(MainAction.CompleteLanguageOnboarding(languageCode))
                        }
                    )
                } else {
                    KumoMainScreen(
                        mainViewModel = mainViewModel,
                        onAction = { action ->
                            when (action) {
                                MainAction.ToggleService -> handleToggleAction()
                                MainAction.ConnectSelectedServer -> connectSelectedServer()
                                MainAction.TestCurrentServer -> handlePingAction()
                                MainAction.ImportQRcode -> importQRcode()
                                is MainAction.SelectServer -> setSelectServer(action.guid)
                                else -> mainViewModel.onAction(action)
                            }
                        }
                    )
                }

                if (!isSplashFinished) {
                    KumoSplashScreen(
                        onFinished = { isSplashFinished = true }
                    )
                }
            }
        }
    }

    private fun handleToggleAction() {
        if (mainViewModel.uiState.value.isRunning) {
            LauncherManager.stopService(this)
        } else {
            requestServiceStart()
        }
    }

    private fun connectSelectedServer() {
        if (mainViewModel.uiState.value.isRunning) {
            LauncherManager.restartService(this)
        } else {
            requestServiceStart()
        }
    }

    private fun requestServiceStart() {
        if (!SettingsManager.isVpnMode()) {
            startV2Ray()
            return
        }
        val intent = VpnService.prepare(this)
        if (intent == null) {
            startV2Ray()
        } else {
            suppressNextBackgroundRefresh = true
            requestVpnPermission.launch(intent)
        }
    }

    private fun startV2Ray() {
        val state = mainViewModel.uiState.value
        val servers = mainViewModel.serversForGroup(state.selectedGroupId).value
        when (com.v2ray.ang.ui.main.resolveConnectReadiness(state.isInitialServersLoaded, state.selectedGuid, servers)) {
            com.v2ray.ang.ui.main.ConnectReadiness.LoadingServers -> {
                KumoToastManager.show(
                    getString(R.string.kumo_loading_servers),
                    ToastType.INFO
                )
                return
            }

            com.v2ray.ang.ui.main.ConnectReadiness.NoServersAvailable -> {
                KumoToastManager.show(
                    getString(R.string.kumo_no_servers),
                    ToastType.WARNING
                )
                return
            }

            com.v2ray.ang.ui.main.ConnectReadiness.RequiresExplicitSelection -> {
                KumoToastManager.show(
                    getString(R.string.kumo_no_server_selected),
                    ToastType.WARNING
                )
                return
            }

            is com.v2ray.ang.ui.main.ConnectReadiness.Ready -> {
                // Explicit valid server is selected; proceed with start.
            }
        }
        if (Build.VERSION.SDK_INT >= 37) {
            checkAndRequestPermission(PermissionType.ACCESS_LOCAL_NETWORK) {}
        }
        mainViewModel.onAction(MainAction.MarkConnecting)
        LauncherManager.startService(this)
    }

    private fun handlePingAction() {
        if (mainViewModel.uiState.value.isRunning) {
            mainViewModel.testCurrentServerRealPing()
        } else {
            mainViewModel.testAllRealPing(onlyTcp = true)
        }
    }

    private fun setSelectServer(guid: String) {
        mainViewModel.onAction(MainAction.SelectServer(guid))
        if (mainViewModel.uiState.value.isRunning) {
            LauncherManager.restartService(this)
        }
    }

    private fun importQRcode() {
        suppressNextBackgroundRefresh = true
        launchQRCodeScanner { scanResult ->
            if (scanResult != null) {
                mainViewModel.onAction(MainAction.ImportBatchConfig(scanResult))
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            moveTaskToBack(false)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
