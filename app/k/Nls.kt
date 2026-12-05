package x

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

// Доступ к уведомлениям: счётчик для экрана блокировки и доступ к плееру (медиа-сессиям)
class Nls : NotificationListenerService() {

    companion object {
        @Volatile var count = 0
        var onChange: (() -> Unit)? = null

        fun granted(c: Context): Boolean {
            val s = Settings.Secure.getString(c.contentResolver, "enabled_notification_listeners") ?: return false
            return s.contains(c.packageName)
        }
    }

    private fun upd() {
        count = try {
            activeNotifications.count { !it.isOngoing && it.packageName != packageName }
        } catch (e: Exception) {
            0
        }
        Handler(Looper.getMainLooper()).post { onChange?.invoke() }
    }

    override fun onListenerConnected() {
        upd()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        upd()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        upd()
    }
}
