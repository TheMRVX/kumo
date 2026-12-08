package com.v2ray.ang.handler

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkerParameters
import androidx.work.multiprocess.RemoteWorkManager
import androidx.work.workDataOf
import com.v2ray.ang.AngApplication
import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.entities.SubscriptionCache
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

internal fun resolveEffectiveAutoUpdateIntervalMinutes(
    configuredMinutes: Long,
    defaultMinutes: Long = AppConfig.SUBSCRIPTION_DEFAULT_INTERVAL_MINUTES,
    minMinutes: Long = AppConfig.SUBSCRIPTION_MIN_INTERVAL_MINUTES
): Long {
    val normalized = if (configuredMinutes <= 0L || configuredMinutes > defaultMinutes) {
        defaultMinutes
    } else {
        configuredMinutes
    }
    return maxOf(minMinutes, normalized)
}

internal fun computeInitialDelayMillis(
    lastUpdatedMillis: Long,
    intervalMinutes: Long,
    nowMillis: Long,
    isReplacePolicy: Boolean
): Long {
    val intervalMillis = intervalMinutes * 60_000L
    var initialDelayMillis = if (lastUpdatedMillis <= 0L) {
        0L
    } else {
        maxOf(0L, lastUpdatedMillis + intervalMillis - nowMillis)
    }
    if (isReplacePolicy && initialDelayMillis < 5_000L) {
        initialDelayMillis = 5_000L
    }
    return initialDelayMillis
}

object SubscriptionUpdater {

    private const val MAX_AUTO_UPDATE_RETRIES = 3

    // -------------------------------------------------------------------------
    // Public API — the only methods external callers should ever use
    // -------------------------------------------------------------------------

    /**
     * Sync all subscription tasks with current settings.
     *
     * Ensures every enabled subscription link has automatic 12-hour periodic refresh enabled
     * and scheduled via WorkManager.
     *
     * Startup/boot callers should use the default mode so existing periodic work is kept.
     * Use forceReschedule=true when the next run time needs to be recalculated from the
     * latest persisted subscription state (for example after a manual or app-open refresh).
     */
    fun sync(
        context: Context = AngApplication.application,
        forceReschedule: Boolean = false
    ) {
        MmkvManager.decodeSubscriptions()
            .filter { it.subscription.enabled && it.subscription.url.isNotBlank() }
            .forEach { sub ->
                val item = sub.subscription
                val targetInterval = resolveEffectiveAutoUpdateIntervalMinutes(item.updateInterval)
                val needsMigration = !item.autoUpdate || item.updateInterval != targetInterval
                if (needsMigration) {
                    item.autoUpdate = true
                    item.updateInterval = targetInterval
                    MmkvManager.encodeSubscription(sub.guid, item)
                }
                val policy = if (forceReschedule || needsMigration) {
                    ExistingPeriodicWorkPolicy.REPLACE
                } else {
                    ExistingPeriodicWorkPolicy.KEEP
                }
                scheduleOne(
                    context = context,
                    subId = sub.guid,
                    existingWorkPolicy = policy
                )
            }
        LogUtil.i(
            AppConfig.TAG,
            "SubscriptionUpdater: sync complete forceReschedule=$forceReschedule"
        )
    }

    /**
     * Sync a single subscription's task.
     * Call from: SubEditActivity after saving, after a manual or import update (to reset the timer).
     */
    fun syncOne(context: Context = AngApplication.application, subId: String) {
        scheduleOne(
            context = context,
            subId = subId,
            existingWorkPolicy = ExistingPeriodicWorkPolicy.REPLACE
        )
    }

    /**
     * Cancel the auto-update task for a single subscription.
     * Call from: when a subscription is deleted.
     */
    fun cancelOne(context: Context = AngApplication.application, subId: String) {
        RemoteWorkManager.getInstance(context)
            .cancelUniqueWork(taskName(subId))
    }

    /**
     * Update the last updated timestamp and reschedule the task.
     * This is used to reset the periodic timer and prevent rapid rescheduling loops.
     */
    fun updateLastUpdatedAndReschedule(context: Context = AngApplication.application, subId: String) {
        val subItem = MmkvManager.decodeSubscription(subId) ?: return
        subItem.lastUpdated = System.currentTimeMillis()
        MmkvManager.encodeSubscription(subId, subItem)
        syncOne(context, subId)
    }

    // -------------------------------------------------------------------------
    // Internal scheduling logic
    // -------------------------------------------------------------------------

    private fun taskName(subId: String) = "${AppConfig.SUBSCRIPTION_UPDATE_TASK_NAME}_$subId"

    private fun scheduleOne(
        context: Context,
        subId: String,
        existingWorkPolicy: ExistingPeriodicWorkPolicy
    ) {
        val subItem = MmkvManager.decodeSubscription(subId) ?: return
        val rw = RemoteWorkManager.getInstance(context)
        if (!subItem.autoUpdate || !subItem.enabled) {
            cancelOne(context, subId)
            LogUtil.d(AppConfig.TAG, "SubscriptionUpdater: cancelled task for sub=$subId")
            return
        }

        if (subItem.url.isBlank()) {
            LogUtil.i(AppConfig.TAG, "SubscriptionUpdater: url isEmpty for sub=$subId, skip")
            return
        }

        val intervalMinutes = resolveEffectiveAutoUpdateIntervalMinutes(subItem.updateInterval)
        val initialDelayMillis = computeInitialDelayMillis(
            lastUpdatedMillis = subItem.lastUpdated,
            intervalMinutes = intervalMinutes,
            nowMillis = System.currentTimeMillis(),
            isReplacePolicy = existingWorkPolicy == ExistingPeriodicWorkPolicy.REPLACE
        )

        val request = PeriodicWorkRequestBuilder<UpdateTask>(intervalMinutes, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setInputData(workDataOf(KEY_SUB_ID to subId))
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .addTag(AppConfig.SUBSCRIPTION_UPDATE_TASK_NAME)
            .build()

        rw.enqueueUniquePeriodicWork(
            taskName(subId),
            existingWorkPolicy,
            request
        )

        LogUtil.i(
            AppConfig.TAG,
            "SubscriptionUpdater: scheduled sub=$subId interval=${intervalMinutes}min " +
                "initialDelay=${initialDelayMillis / 1000}s policy=$existingWorkPolicy"
        )
    }

    // -------------------------------------------------------------------------
    // Worker
    // -------------------------------------------------------------------------

    private const val KEY_SUB_ID = "subId"

    class UpdateTask(context: Context, params: WorkerParameters) :
        CoroutineWorker(context, params) {

        override suspend fun doWork(): Result {
            val subId = inputData.getString(KEY_SUB_ID)
            if (subId.isNullOrEmpty()) {
                LogUtil.w(AppConfig.TAG, "SubscriptionUpdater: missing subId in worker input")
                return Result.success()
            }

            val subItem = MmkvManager.decodeSubscription(subId)
            if (subItem == null || !subItem.enabled || subItem.url.isBlank()) {
                LogUtil.i(AppConfig.TAG, "SubscriptionUpdater: skipping inactive or missing sub=$subId")
                return Result.success()
            }

            LogUtil.i(AppConfig.TAG, "SubscriptionUpdater: running 12h background update for sub=$subId")
            val result = withContext(Dispatchers.IO) {
                AngConfigManager.updateConfigViaSub(SubscriptionCache(subId, subItem))
            }

            return if (result.successCount > 0 || result.skipCount > 0) {
                LogUtil.i(
                    AppConfig.TAG,
                    "SubscriptionUpdater: background update completed for sub=$subId configs=${result.configCount}"
                )
                Result.success()
            } else if (runAttemptCount < MAX_AUTO_UPDATE_RETRIES) {
                LogUtil.w(
                    AppConfig.TAG,
                    "SubscriptionUpdater: background update failed for sub=$subId attempt=$runAttemptCount, retrying"
                )
                Result.retry()
            } else {
                LogUtil.e(
                    AppConfig.TAG,
                    "SubscriptionUpdater: background update exhausted retries for sub=$subId error=${result.lastError}"
                )
                Result.success()
            }
        }
    }
}
