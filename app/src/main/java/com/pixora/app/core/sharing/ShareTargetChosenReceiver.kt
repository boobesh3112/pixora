package com.pixora.app.core.sharing

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.content.IntentCompat
import com.pixora.app.PixoraApplication
import com.pixora.app.data.repository.ShareHistoryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receives the Android Sharesheet's chosen destination component callback (API 22+)
 * and updates the corresponding local Room share history entry with the human-readable
 * destination app label, without requiring package visibility queries or hardcoding app IDs.
 */
class ShareTargetChosenReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val historyId = intent.getLongExtra(EXTRA_HISTORY_ID, INVALID_HISTORY_ID)
        if (historyId <= 0L) return

        val chosenComponent: ComponentName = IntentCompat.getParcelableExtra(
            intent,
            Intent.EXTRA_CHOSEN_COMPONENT,
            ComponentName::class.java,
        ) ?: return

        val resolvedLabel = resolveDestinationLabel(context, chosenComponent)
        if (resolvedLabel.isBlank()) return

        val app = context.applicationContext as? PixoraApplication ?: return
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                app.appContainer.shareHistoryRepository.updateDestinationLabel(
                    historyId = historyId,
                    destinationLabel = resolvedLabel,
                )
            } catch (_: Exception) {
                // Keep default "Android Sharesheet" label if updating fails
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun resolveDestinationLabel(
        context: Context,
        componentName: ComponentName,
    ): String {
        val pm = context.packageManager
        val appLabel = runCatching {
            val appInfo = pm.getApplicationInfo(componentName.packageName, 0)
            pm.getApplicationLabel(appInfo).toString().trim()
        }.getOrNull()

        if (!appLabel.isNullOrBlank()) {
            return appLabel
        }

        val activityLabel = runCatching {
            val activityInfo = pm.getActivityInfo(componentName, 0)
            activityInfo.loadLabel(pm).toString().trim()
        }.getOrNull()

        return activityLabel?.takeIf { it.isNotBlank() }
            ?: ShareHistoryRepository.DEFAULT_DESTINATION
    }

    companion object {
        const val EXTRA_HISTORY_ID = "com.pixora.app.extra.SHARE_HISTORY_ID"
        private const val INVALID_HISTORY_ID = -1L
    }
}
