package com.v2ray.ang.ui.compose

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.v2ray.ang.ui.kumo.components.KumoToastHost
import com.v2ray.ang.ui.kumo.components.KumoToastManager
import com.v2ray.ang.ui.kumo.components.ToastType as KumoToastType
import kotlinx.coroutines.CoroutineScope

enum class ToastType {
    NORMAL, SUCCESS, ERROR, INFO
}

data class AppSnackbarMessage(
    val message: CharSequence,
    val type: ToastType = ToastType.NORMAL,
    val long: Boolean = false,
)

internal fun ToastType.toKumoToastType(): KumoToastType = when (this) {
    ToastType.SUCCESS -> KumoToastType.SUCCESS
    ToastType.ERROR -> KumoToastType.ERROR
    ToastType.INFO, ToastType.NORMAL -> KumoToastType.INFO
}

/**
 * Compatibility facade forwarding all snackbar requests directly to the unified [KumoToastManager].
 */
object AppSnackbarManager {
    fun hasActiveHost(): Boolean = KumoToastManager.hasActiveHostOrForegroundUi()

    fun show(
        message: CharSequence,
        type: ToastType = ToastType.NORMAL,
        long: Boolean = false,
    ): Boolean = KumoToastManager.tryShow(
        message = message.toString(),
        type = type.toKumoToastType(),
        long = long
    )
}

class AppSnackbarController(
    val hostState: SnackbarHostState,
    @Suppress("unused")
    private val scope: CoroutineScope,
) {
    fun show(message: CharSequence, type: ToastType = ToastType.NORMAL, long: Boolean = false) {
        KumoToastManager.show(
            message = message.toString(),
            type = type.toKumoToastType(),
            long = long
        )
    }
}

val LocalAppSnackbar = staticCompositionLocalOf<AppSnackbarController> {
    error("AppSnackbarController not provided. Wrap your content in AppTheme.")
}

@Composable
fun rememberAppSnackbarController(): AppSnackbarController {
    val hostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    return remember(hostState, scope) { AppSnackbarController(hostState, scope) }
}

@Composable
fun AppSnackbarHost(
    @Suppress("UNUSED_PARAMETER")
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    KumoToastHost(modifier = modifier)
}
