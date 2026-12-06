package com.v2ray.ang.ui.base

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import com.v2ray.ang.handler.AppLocaleManager
import com.v2ray.ang.ui.compose.AppTheme
import com.v2ray.ang.ui.kumo.components.KumoToastManager

abstract class BaseComponentActivity : AppCompatActivity() {

    private var isForegroundToastTracked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enterForegroundToastWindow()
        AppLocaleManager.onActivityCreated(this)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                ScreenContent()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        enterForegroundToastWindow()
    }

    override fun onStop() {
        exitForegroundToastWindow()
        super.onStop()
    }

    override fun onDestroy() {
        exitForegroundToastWindow()
        super.onDestroy()
    }

    private fun enterForegroundToastWindow() {
        if (!isForegroundToastTracked) {
            isForegroundToastTracked = true
            KumoToastManager.onForegroundActivityEntered()
        }
    }

    private fun exitForegroundToastWindow() {
        if (isForegroundToastTracked) {
            isForegroundToastTracked = false
            KumoToastManager.onForegroundActivityExited()
        }
    }

    @Composable
    protected abstract fun ScreenContent()
}