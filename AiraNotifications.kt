package com.aira.ai

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class AiraNotifications : NotificationListenerService() {
    companion object {
        private val recent = ArrayList<String>()
        fun summary(): String = synchronized(recent) { if (recent.isEmpty()) "Koi naya notification nahi." else recent.takeLast(12).joinToString("\n") }
    }
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val ex = sbn.notification.extras
        val title = ex.getCharSequence("android.title")?.toString() ?: return
        val text = ex.getCharSequence("android.text")?.toString() ?: ""
        val app = try { packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString() } catch (e: Exception) { sbn.packageName }
        synchronized(recent) { recent.add("$app - $title: $text"); if (recent.size > 40) recent.removeAt(0) }
    }
}
