package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth

/**
 * Automatically restores TRAOM's background notification sync and FCM token registration after
 * device reboot or app updates so alerts continue arriving silently like WhatsApp.
 */
class TraomBootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    if (
      action == Intent.ACTION_BOOT_COMPLETED ||
        action == Intent.ACTION_MY_PACKAGE_REPLACED ||
        action == "android.intent.action.QUICKBOOT_POWERON"
    ) {
      runCatching {
        if (FirebaseApp.getApps(context.applicationContext).isEmpty()) {
          FirebaseApp.initializeApp(context.applicationContext)
        }
      }
      if (FirebaseAuth.getInstance().currentUser != null) {
        TraomNotificationHelper.ensureChannels(context.applicationContext)
        TraomBackgroundSyncScheduler.schedule(context.applicationContext)
        TraomFirebaseMessagingService.syncCurrentFcmToken(context.applicationContext)
      }
    }
  }
}
