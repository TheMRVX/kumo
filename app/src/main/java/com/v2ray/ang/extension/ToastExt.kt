package com.v2ray.ang.extension

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.v2ray.ang.ui.compose.ToastType
import com.v2ray.ang.ui.kumo.components.KumoToastManager
import com.v2ray.ang.ui.kumo.components.ToastType as KumoToastType

private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

private fun runOnMain(block: () -> Unit) {
    if (Looper.myLooper() == Looper.getMainLooper()) {
        block()
    } else {
        mainHandler.post(block)
    }
}

internal fun normalizeToastMessage(
    message: CharSequence,
    type: ToastType,
    fallbackErrorMessage: String
): String? {
    val trimmed = message.toString().trim()
    if (trimmed.isNotEmpty()) return trimmed
    return if (type == ToastType.ERROR) fallbackErrorMessage.trim().takeIf { it.isNotEmpty() } else null
}

internal fun dispatchInAppToast(
    message: CharSequence,
    type: ToastType,
    long: Boolean = false,
    fallbackErrorMessage: String = "",
    tryKumoToast: (String, KumoToastType, Boolean) -> Boolean = KumoToastManager::tryShow
): Boolean {
    val resolvedMessage = normalizeToastMessage(
        message = message,
        type = type,
        fallbackErrorMessage = fallbackErrorMessage
    ) ?: return true

    val kumoType = when (type) {
        ToastType.SUCCESS -> KumoToastType.SUCCESS
        ToastType.ERROR -> KumoToastType.ERROR
        ToastType.INFO, ToastType.NORMAL -> KumoToastType.INFO
    }
    return tryKumoToast(resolvedMessage, kumoType, long)
}

private fun Context.dispatchMessage(
    message: CharSequence,
    type: ToastType,
    long: Boolean = false
) {
    val fallbackError = if (type == ToastType.ERROR) getString(com.v2ray.ang.R.string.toast_failure) else ""
    val resolvedMessage = normalizeToastMessage(
        message = message,
        type = type,
        fallbackErrorMessage = fallbackError
    ) ?: return

    if (dispatchInAppToast(
            message = resolvedMessage,
            type = type,
            long = long,
            fallbackErrorMessage = fallbackError
        )
    ) {
        return
    }

    val appContext = applicationContext
    val duration = if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
    runOnMain {
        Toast.makeText(appContext, resolvedMessage, duration).show()
    }
}

/**
 * Shows a toast message with the given resource ID.
 *
 * @param message The resource ID of the message to show.
 * @param long Whether to display the message for a longer duration.
 */
fun Context.toast(message: Int, long: Boolean = false) {
    dispatchMessage(getString(message), ToastType.NORMAL, long)
}

/**
 * Shows a toast message with the given text.
 *
 * @param message The text of the message to show.
 * @param long Whether to display the message for a longer duration.
 */
fun Context.toast(message: CharSequence, long: Boolean = false) {
    dispatchMessage(message, ToastType.NORMAL, long)
}

/**
 * Shows a success toast message with the given resource ID.
 *
 * @param message The resource ID of the message to show.
 * @param long Whether to display the message for a longer duration.
 */
fun Context.toastSuccess(message: Int, long: Boolean = false) {
    dispatchMessage(getString(message), ToastType.SUCCESS, long)
}

/**
 * Shows a success toast message with the given text.
 *
 * @param message The text of the message to show.
 * @param long Whether to display the message for a longer duration.
 */
fun Context.toastSuccess(message: CharSequence, long: Boolean = false) {
    dispatchMessage(message, ToastType.SUCCESS, long)
}

/**
 * Shows an error toast message with the given resource ID.
 *
 * @param message The resource ID of the message to show.
 * @param long Whether to display the message for a longer duration.
 */
fun Context.toastError(message: Int, long: Boolean = false) {
    dispatchMessage(getString(message), ToastType.ERROR, long)
}

/**
 * Shows an error toast message with the given text.
 *
 * @param message The text of the message to show.
 * @param long Whether to display the message for a longer duration.
 */
fun Context.toastError(message: CharSequence, long: Boolean = false) {
    dispatchMessage(message, ToastType.ERROR, long)
}

/**
 * Shows an info toast message with the given resource ID.
 *
 * @param message The resource ID of the message to show.
 * @param long Whether to display the message for a longer duration.
 */
fun Context.toastInfo(message: Int, long: Boolean = false) {
    dispatchMessage(getString(message), ToastType.INFO, long)
}

/**
 * Shows an info toast message with the given text.
 *
 * @param message The text of the message to show.
 * @param long Whether to display the message for a longer duration.
 */
fun Context.toastInfo(message: CharSequence, long: Boolean = false) {
    dispatchMessage(message, ToastType.INFO, long)
}
