package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.util.Log
import androidx.core.content.IntentCompat

/**
 * Receives installation status callbacks from Android's [PackageInstaller] Session API.
 * Declared with `android:exported="false"` in AndroidManifest.xml so only the OS
 * PackageInstaller can deliver status intents to this receiver.
 */
class ApkInstallStatusReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null || intent.action != GitHubUpdateChecker.ACTION_INSTALL_STATUS) return

        val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE,
        )
        val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        Log.i(TAG, "PackageInstaller status=$status message=${statusMessage.orEmpty()}")

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = IntentCompat.getParcelableExtra(
                    intent,
                    Intent.EXTRA_INTENT,
                    Intent::class.java,
                )
                if (confirmIntent == null) {
                    GitHubUpdateChecker.emitInstallEvent(
                        InstallSessionEvent.Failed("Android could not open the update confirmation dialog."),
                    )
                    return
                }
                val deliveredToUi = GitHubUpdateChecker.emitInstallEvent(
                    InstallSessionEvent.NeedsUserAction(confirmIntent),
                )
                if (!deliveredToUi) {
                    runCatching {
                        context.startActivity(confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.onFailure { err ->
                        Log.w(TAG, "Fallback launch of confirmIntent failed: ${err.message}")
                        GitHubUpdateChecker.emitInstallEvent(
                            InstallSessionEvent.Failed(
                                err.message ?: "Could not open Android's install confirmation dialog.",
                            ),
                        )
                    }
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                GitHubUpdateChecker.clearPendingInstallApk(context)
                GitHubUpdateChecker.cleanupOldUpdateApks(context)
                GitHubUpdateChecker.emitInstallEvent(InstallSessionEvent.Succeeded)
            }

            else -> {
                val friendly = GitHubUpdateChecker.formatInstallFailureMessage(status, statusMessage)
                GitHubUpdateChecker.emitInstallEvent(InstallSessionEvent.Failed(friendly))
            }
        }
    }

    companion object {
        private const val TAG = "ApkInstallReceiver"
    }
}
