package com.obsidian.launcher.services

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.compose.runtime.Immutable
import com.obsidian.launcher.notifications.ObsidianNotificationListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NotificationBadgeType {
    GROUP,
    MESSAGE,
    GLOBE,
    SOCIAL,
    CALL,
    APP
}

@Immutable
data class ActiveNotificationItem(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val icon: Drawable?,
    val contentIntent: PendingIntent?,
    val replyAction: Notification.Action?,
    val remoteInput: RemoteInput?,
    val isGroup: Boolean = false,
    val category: NotificationBadgeType = NotificationBadgeType.APP,
    val postTimeMs: Long = System.currentTimeMillis()
)

data class AppNotifGroup(
    val packageName: String,
    val appIcon: Drawable?,
    val count: Int,
    val badgeType: NotificationBadgeType,
    val latestTitle: String,
    val latestText: String,
    val latestTimeMs: Long,
    val items: List<ActiveNotificationItem>
)

object NotificationRepository {
    private val _notifications = MutableStateFlow<List<ActiveNotificationItem>>(emptyList())
    val notifications: StateFlow<List<ActiveNotificationItem>> = _notifications.asStateFlow()

    private val _groupedNotifications = MutableStateFlow<List<AppNotifGroup>>(emptyList())
    val groupedNotifications: StateFlow<List<AppNotifGroup>> = _groupedNotifications.asStateFlow()

    internal var serviceInstance: ObsidianNotificationListenerService? = null

    fun updateList(items: List<ActiveNotificationItem>) {
        _notifications.value = items
        _groupedNotifications.value = items
            .groupBy { it.packageName }
            .map { (pkg, list) ->
                val sorted = list.sortedByDescending { it.postTimeMs }
                val latest = sorted.first()
                AppNotifGroup(
                    packageName = pkg,
                    appIcon = latest.icon,
                    count = sorted.size,
                    badgeType = latest.category,
                    latestTitle = latest.title,
                    latestText = latest.text,
                    latestTimeMs = latest.postTimeMs,
                    items = sorted
                )
            }
            .sortedByDescending { it.latestTimeMs }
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
