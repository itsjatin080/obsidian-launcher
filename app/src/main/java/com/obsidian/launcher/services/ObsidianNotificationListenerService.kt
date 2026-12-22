package com.obsidian.launcher.services

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class ActiveNotificationItem(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val icon: Drawable?,
    val contentIntent: PendingIntent?,
    val replyAction: Notification.Action?,
    val remoteInput: RemoteInput?
)

object NotificationRepository {
    private val _notifications = MutableStateFlow<List<ActiveNotificationItem>>(emptyList())
    val notifications: StateFlow<List<ActiveNotificationItem>> = _notifications.asStateFlow()

    internal var serviceInstance: ObsidianNotificationListenerService? = null

    fun updateList(items: List<ActiveNotificationItem>) {
        _notifications.value = items
    }

    fun dismiss(key: String) {
        serviceInstance?.cancelNotification(key)
        _notifications.value = _notifications.value.filterNot { it.key == key }
    }

    fun sendInlineReply(item: ActiveNotificationItem, replyText: String): Boolean {
        val action = item.replyAction ?: return false
        val remoteInput = item.remoteInput ?: return false
        return runCatching {
            val intent = Intent()
            val bundle = Bundle().apply {
                putCharSequence(remoteInput.resultKey, replyText)
            }
            RemoteInput.addResultsToIntent(arrayOf(remoteInput), intent, bundle)
            action.actionIntent.send(serviceInstance, 0, intent)
            true
        }.getOrDefault(false)
    }
}

class ObsidianNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationVaultRepository.init(this)
        NotificationFilterRepository.init(this)
        NotificationRepository.serviceInstance = this
        refreshNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        NotificationRepository.serviceInstance = null
        NotificationRepository.updateList(emptyList())
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    private fun refreshNotifications() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val items = active
            .asSequence()
            .filter { sbn ->
                val flags = sbn.notification.flags
                val isOngoing = sbn.isOngoing ||
                    (flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
                    (flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
                !isOngoing && sbn.packageName != packageName
            }
            .distinctBy { it.key }
            .mapNotNull { sbn ->
                val extras = sbn.notification.extras
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                if (title.isEmpty() && text.isEmpty()) return@mapNotNull null

                val icon = runCatching {
                    sbn.notification.smallIcon?.loadDrawable(this)
                        ?: packageManager.getApplicationIcon(sbn.packageName)
                }.getOrNull()

                var foundAction: Notification.Action? = null
                var foundRemoteInput: RemoteInput? = null
                sbn.notification.actions?.forEach { action ->
                    val ri = action.remoteInputs?.firstOrNull()
                    if (ri != null && foundAction == null) {
                        foundAction = action
                        foundRemoteInput = ri
                    }
                }

                val finalTitle = title.ifEmpty { sbn.packageName }
                NotificationVaultRepository.record(sbn.packageName, finalTitle, text, sbn.notification.contentIntent)
                if (NotificationFilterRepository.isQuiet(sbn.packageName)) return@mapNotNull null

                ActiveNotificationItem(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    title = finalTitle,
                    text = text,
                    icon = icon,
                    contentIntent = sbn.notification.contentIntent,
                    replyAction = foundAction,
                    remoteInput = foundRemoteInput
                )
            }
            .toList()
        NotificationRepository.updateList(items)
    }
}
