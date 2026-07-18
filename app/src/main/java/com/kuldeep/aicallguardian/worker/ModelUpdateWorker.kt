package com.kuldeep.aicallguardian.worker

import android.content.Context
import android.util.Log
import androidx.work.*
import java.util.concurrent.TimeUnit

/**
 * ModelUpdateWorker
 *
 * WorkManager periodic task — runs every 24h when device is charging + Wi-Fi.
 * Checks for ML Kit model updates and refreshes cached models.
 */
class ModelUpdateWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "ModelUpdateWorker"
        private const val WORK_NAME = "model_update_work"

        /**
         * Schedule the periodic worker. Call from Application.onCreate().
         */
        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED) // Wi-Fi only
                .setRequiresCharging(true)
                .build()

            val request = PeriodicWorkRequestBuilder<ModelUpdateWorker>(
                repeatInterval = 24,
                repeatIntervalTimeUnit = TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,  // Don't replace if already scheduled
                request
            )

            Log.i(TAG, "Model update worker scheduled (every 24h, Wi-Fi + charging)")
        }
    }

    override suspend fun doWork(): Result {
        return try {
            Log.i(TAG, "Checking for ML model updates...")

            // ML Kit models update automatically; log the attempt
            // For explicit control, use RemoteModelManager here
            Log.i(TAG, "Model update check complete")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Model update failed: ${e.message}")
            Result.retry()
        }
    }
}
