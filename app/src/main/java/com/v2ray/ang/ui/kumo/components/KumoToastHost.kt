package com.v2ray.ang.ui.kumo.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.ui.kumo.modifiers.kumoCard
import com.v2ray.ang.ui.kumo.theme.KumoBorder
import com.v2ray.ang.ui.kumo.theme.KumoColor
import com.v2ray.ang.ui.kumo.theme.KumoLayout
import com.v2ray.ang.ui.kumo.theme.KumoMotion
import com.v2ray.ang.ui.kumo.theme.KumoRadius
import com.v2ray.ang.ui.kumo.theme.KumoSpacing
import com.v2ray.ang.ui.kumo.theme.LocalReducedMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

enum class ToastType(val severity: Int) {
    INFO(0),
    SUCCESS(1),
    WARNING(2),
    ERROR(3)
}

data class KumoToastItem(
    val id: Long,
    val message: String,
    val type: ToastType = ToastType.INFO,
    val isVisible: Boolean = true,
    val isPaused: Boolean = false,
    val durationMs: Long = KumoToastDefaults.SHORT_DURATION_MS
)

internal object KumoToastDefaults {
    const val MAX_VISIBLE_TOASTS = 3
    const val SHORT_DURATION_MS = 3_200L
    const val LONG_DURATION_MS = 5_500L
    const val MIN_RESUME_DURATION_MS = 1_500L
    const val MAX_MESSAGE_LINES = 6
}

internal fun resolveToastDurationMs(type: ToastType, long: Boolean): Long =
    if (long || type == ToastType.ERROR) {
        KumoToastDefaults.LONG_DURATION_MS
    } else {
        KumoToastDefaults.SHORT_DURATION_MS
    }

internal data class ToastEnqueueResult(
    val updatedToasts: List<KumoToastItem>,
    val accepted: Boolean,
    val evictedIds: List<Long>
)

/**
 * Pure, deterministic severity-aware eviction reducer for [KumoToastManager].
 *
 * When the visible cap is reached, evicts the oldest lowest-severity visible toast whose severity
 * is less than or equal to the incoming toast's severity. Never evicts a higher-severity toast
 * (such as [ToastType.ERROR]) for a lower-severity incoming toast (such as [ToastType.INFO]).
 */
internal fun enqueueToastWithSeverityEviction(
    current: List<KumoToastItem>,
    incoming: KumoToastItem,
    maxVisible: Int = KumoToastDefaults.MAX_VISIBLE_TOASTS
): ToastEnqueueResult {
    val mutable = current.toMutableList()
    val evicted = mutableListOf<Long>()

    while (mutable.count { it.isVisible } >= maxVisible) {
        val lowestVisible = mutable
            .withIndex()
            .filter { it.value.isVisible }
            .minWithOrNull(compareBy<IndexedValue<KumoToastItem>> { it.value.type.severity }.thenBy { it.index })
            ?: break

        if (lowestVisible.value.type.severity > incoming.type.severity) {
            return ToastEnqueueResult(
                updatedToasts = current,
                accepted = false,
                evictedIds = emptyList()
            )
        }

        evicted += lowestVisible.value.id
        mutable.removeAt(lowestVisible.index)
    }

    mutable.add(incoming)
    return ToastEnqueueResult(
        updatedToasts = mutable,
        accepted = true,
        evictedIds = evicted
    )
}

object KumoToastManager {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val lock = Any()
    private val nextId = AtomicLong(1L)

    private val _toasts = MutableStateFlow<List<KumoToastItem>>(emptyList())
    val toasts = _toasts.asStateFlow()

    private val timerJobs = mutableMapOf<Long, Job>()
    private val removalJobs = mutableMapOf<Long, Job>()
    private val remainingDurationsMs = mutableMapOf<Long, Long>()
    private val timerStartedAtMs = mutableMapOf<Long, Long>()

    private var activeHostCount = 0
    private var foregroundActivityCount = 0

    internal fun onForegroundActivityEntered() {
        synchronized(lock) {
            foregroundActivityCount++
        }
    }

    internal fun onForegroundActivityExited() {
        synchronized(lock) {
            foregroundActivityCount = (foregroundActivityCount - 1).coerceAtLeast(0)
        }
    }

    internal fun registerHost() {
        val pendingToSchedule = synchronized(lock) {
            activeHostCount++
            if (activeHostCount == 1) {
                _toasts.value.filter { it.isVisible && !it.isPaused && it.id !in timerJobs }
            } else {
                emptyList()
            }
        }
        pendingToSchedule.forEach { item ->
            scheduleAutoDismissLockedSafe(item.id, remainingDurationsMs[item.id] ?: item.durationMs)
        }
    }

    internal fun unregisterHost() {
        synchronized(lock) {
            activeHostCount = (activeHostCount - 1).coerceAtLeast(0)
            if (activeHostCount == 0) {
                // Pause active auto-dismiss timers while no host is attached so queued toasts don't vanish unseen.
                val now = System.currentTimeMillis()
                timerJobs.entries.toList().forEach { (id, job) ->
                    job.cancel()
                    val startedAt = timerStartedAtMs.remove(id)
                    if (startedAt != null) {
                        val elapsed = (now - startedAt).coerceAtLeast(0L)
                        val previous = remainingDurationsMs[id] ?: KumoToastDefaults.SHORT_DURATION_MS
                        remainingDurationsMs[id] = (previous - elapsed).coerceAtLeast(KumoToastDefaults.MIN_RESUME_DURATION_MS)
                    }
                }
                timerJobs.clear()
            }
        }
    }

    fun hasActiveHostOrForegroundUi(): Boolean = synchronized(lock) {
        activeHostCount > 0 || foregroundActivityCount > 0
    }

    fun tryShow(
        message: String,
        type: ToastType = ToastType.INFO,
        long: Boolean = false
    ): Boolean {
        if (message.isBlank()) return false
        val canHandleInApp = synchronized(lock) { activeHostCount > 0 || foregroundActivityCount > 0 }
        if (!canHandleInApp) return false
        show(message = message, type = type, long = long)
        return true
    }

    fun show(
        message: String,
        type: ToastType = ToastType.INFO,
        long: Boolean = false
    ) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return

        val durationMs = resolveToastDurationMs(type = type, long = long)
        val item = KumoToastItem(
            id = nextId.getAndIncrement(),
            message = trimmed,
            type = type,
            isVisible = true,
            isPaused = false,
            durationMs = durationMs
        )

        val shouldStartTimer = synchronized(lock) {
            val result = enqueueToastWithSeverityEviction(_toasts.value, item)
            if (!result.accepted) {
                return
            }
            result.evictedIds.forEach { evictedId ->
                cancelJobsLocked(evictedId)
                remainingDurationsMs.remove(evictedId)
                timerStartedAtMs.remove(evictedId)
            }
            remainingDurationsMs[item.id] = durationMs
            _toasts.value = result.updatedToasts
            activeHostCount > 0
        }

        if (shouldStartTimer) {
            scheduleAutoDismissLockedSafe(item.id, durationMs)
        }
    }

    fun pause(id: Long) {
        synchronized(lock) {
            val existing = _toasts.value.firstOrNull { it.id == id && it.isVisible } ?: return
            if (existing.isPaused) return

            timerJobs.remove(id)?.cancel()
            val startedAt = timerStartedAtMs.remove(id)
            if (startedAt != null) {
                val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L)
                val previous = remainingDurationsMs[id] ?: existing.durationMs
                remainingDurationsMs[id] = (previous - elapsed).coerceAtLeast(KumoToastDefaults.MIN_RESUME_DURATION_MS)
            }
            _toasts.value = _toasts.value.map { if (it.id == id) it.copy(isPaused = true) else it }
        }
    }

    fun resume(id: Long) {
        val durationToResume = synchronized(lock) {
            val existing = _toasts.value.firstOrNull { it.id == id && it.isVisible } ?: return
            if (!existing.isPaused) return

            _toasts.value = _toasts.value.map { if (it.id == id) it.copy(isPaused = false) else it }
            if (activeHostCount > 0) {
                remainingDurationsMs[id] ?: existing.durationMs
            } else {
                null
            }
        }
        if (durationToResume != null) {
            scheduleAutoDismissLockedSafe(id, durationToResume)
        }
    }

    fun togglePause(id: Long) {
        val currentlyPaused = synchronized(lock) {
            _toasts.value.firstOrNull { it.id == id && it.isVisible }?.isPaused
        } ?: return
        if (currentlyPaused) resume(id) else pause(id)
    }

    fun dismiss(id: Long) {
        val shouldScheduleRemoval = synchronized(lock) {
            val current = _toasts.value
            if (current.none { it.id == id && it.isVisible }) return
            timerJobs.remove(id)?.cancel()
            timerStartedAtMs.remove(id)
            remainingDurationsMs.remove(id)
            _toasts.value = current.map { if (it.id == id) it.copy(isVisible = false, isPaused = false) else it }
            true
        }
        if (shouldScheduleRemoval) {
            val removalJob = scope.launch {
                delay(KumoMotion.StandardMs.toLong() + 40L)
                synchronized(lock) {
                    removalJobs.remove(id)
                    _toasts.value = _toasts.value.filterNot { it.id == id }
                }
            }
            synchronized(lock) {
                removalJobs.put(id, removalJob)?.cancel()
            }
        }
    }

    internal fun resetForTest() {
        synchronized(lock) {
            timerJobs.values.forEach { it.cancel() }
            timerJobs.clear()
            removalJobs.values.forEach { it.cancel() }
            removalJobs.clear()
            remainingDurationsMs.clear()
            timerStartedAtMs.clear()
            activeHostCount = 0
            foregroundActivityCount = 0
            _toasts.value = emptyList()
        }
    }

    private fun scheduleAutoDismissLockedSafe(id: Long, durationMs: Long) {
        val job = scope.launch {
            delay(durationMs)
            dismiss(id)
        }
        synchronized(lock) {
            val stillActive = _toasts.value.any { it.id == id && it.isVisible && !it.isPaused }
            if (!stillActive || activeHostCount <= 0) {
                job.cancel()
                return
            }
            timerJobs.put(id, job)?.cancel()
            timerStartedAtMs[id] = System.currentTimeMillis()
            remainingDurationsMs[id] = durationMs
        }
    }

    private fun cancelJobsLocked(id: Long) {
        timerJobs.remove(id)?.cancel()
        removalJobs.remove(id)?.cancel()
    }
}

@Composable
fun KumoToastHost(
    modifier: Modifier = Modifier
) {
    DisposableEffect(Unit) {
        KumoToastManager.registerHost()
        onDispose { KumoToastManager.unregisterHost() }
    }
    val toasts by KumoToastManager.toasts.collectAsStateWithLifecycle()
    val reducedMotion = LocalReducedMotion.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = KumoSpacing.xl, vertical = KumoSpacing.sm),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = KumoLayout.ToastMaxWidth),
            verticalArrangement = Arrangement.spacedBy(KumoSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            toasts.forEach { toast ->
                key(toast.id) {
                    AnimatedVisibility(
                        visible = toast.isVisible,
                        enter = if (reducedMotion) {
                            fadeIn(animationSpec = snap())
                        } else {
                            slideInVertically(
                                initialOffsetY = { -it / 2 },
                                animationSpec = tween(KumoMotion.StandardMs)
                            ) + fadeIn(animationSpec = tween(KumoMotion.StandardMs))
                        },
                        exit = if (reducedMotion) {
                            fadeOut(animationSpec = snap())
                        } else {
                            slideOutVertically(
                                targetOffsetY = { -it / 2 },
                                animationSpec = tween(KumoMotion.FastMs)
                            ) + fadeOut(animationSpec = tween(KumoMotion.FastMs))
                        }
                    ) {
                        ToastCapsule(
                            toast = toast,
                            onTogglePause = { KumoToastManager.togglePause(toast.id) },
                            onDismiss = { KumoToastManager.dismiss(toast.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToastCapsule(
    toast: KumoToastItem,
    onTogglePause: () -> Unit,
    onDismiss: () -> Unit
) {
    val icon = when (toast.type) {
        ToastType.SUCCESS -> Icons.Default.CheckCircle
        ToastType.WARNING -> Icons.Default.Warning
        ToastType.ERROR -> Icons.Default.Error
        ToastType.INFO -> Icons.Default.Info
    }

    val iconColor = when (toast.type) {
        ToastType.SUCCESS -> KumoColor.StatusConnected
        ToastType.WARNING -> KumoColor.StatusTesting
        ToastType.ERROR -> KumoColor.PingBad
        ToastType.INFO -> KumoColor.AkatsukiRedVibrant
    }

    val borderColor = when {
        toast.type == ToastType.ERROR -> KumoColor.ErrorBorder
        toast.isPaused -> KumoColor.AkatsukiBorderActive
        else -> KumoColor.WhiteHairline
    }

    val announcementMode = if (toast.type == ToastType.ERROR) {
        LiveRegionMode.Assertive
    } else {
        LiveRegionMode.Polite
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = KumoLayout.MinTouchTarget)
            .testTag("kumo_toast_capsule")
            .kumoCard(
                shape = KumoRadius.surfaceShape,
                backgroundColor = KumoColor.ObsidianCard,
                borderColor = borderColor,
                borderWidth = KumoBorder.active
            )
            // Tapping the body pauses/resumes reading without accidentally dismissing or
            // registering a conflicting clickable semantics node on the live-region container.
            .pointerInput(toast.id) {
                detectTapGestures(onTap = { onTogglePause() })
            }
            .padding(start = KumoSpacing.lg, end = KumoSpacing.xs, top = KumoSpacing.xs, bottom = KumoSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (toast.isPaused) Icons.Default.Pause else icon,
            contentDescription = null,
            tint = if (toast.isPaused) KumoColor.StatusTesting else iconColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(KumoSpacing.md))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = KumoSpacing.sm)
        ) {
            Text(
                text = toast.message,
                style = MaterialTheme.typography.bodyMedium,
                color = KumoColor.TextPrimary,
                maxLines = KumoToastDefaults.MAX_MESSAGE_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics {
                    liveRegion = announcementMode
                }
            )
            if (toast.isPaused) {
                Text(
                    text = stringResource(R.string.kumo_toast_paused_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = KumoColor.TextTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .size(KumoLayout.MinTouchTarget)
                .testTag("kumo_toast_dismiss_button")
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.kumo_acc_dismiss_toast),
                tint = KumoColor.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
