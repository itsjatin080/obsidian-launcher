package com.obsidian.launcher.notifications

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.obsidian.launcher.services.ActiveNotificationItem
import com.obsidian.launcher.services.NotificationFilterRepository
import com.obsidian.launcher.services.NotificationRepository
import com.obsidian.launcher.services.NotificationVaultRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ObsidianNotif(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val timestamp: Long,
    val category: String?,
    val isMasked: Boolean,
    val rule: NotifAppRule,
    val contentIntent: PendingIntent?,
    val replyAction: Notification.Action?,
    val remoteInput: RemoteInput?
)

class ObsidianNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        NotificationVaultRepository.init(this)
        NotificationFilterRepository.init(this)
        NotificationRepository.serviceInstance = this
        refreshFromSystem()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        if (instance === this) instance = null
        if (NotificationRepository.serviceInstance === this) {
            NotificationRepository.serviceInstance = null
        }
        NotificationRepository.updateList(emptyList())
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return
        val settings = NotificationSettingsStore.settings.value
        if (!settings.enabled) return

        // Filter out ongoing low-priority media/system spam
        if (sbn.isOngoing) return
        val rule = settings.ruleFor(sbn.packageName)
        if (rule == NotifAppRule.MUTE_IGNORE) return

        val item = toObsidianNotif(sbn, settings, rule) ?: return

        if (settings.historyEnabled) {
            val cutoff = System.currentTimeMillis() - settings.historyRetentionDays * 86_400_000L
            val updatedHist = (listOf(item) + _historyNotifications.value)
                .distinctBy { it.key + "_" + it.timestamp }
                .filter { it.timestamp >= cutoff }
                .take(150)
            _historyNotifications.value = updatedHist
        }

        if (settings.digestEnabled && rule == NotifAppRule.DIGEST_BATCH) {
            _digestNotifications.value = (listOf(item) + _digestNotifications.value.filterNot { it.key == item.key }).take(50)
        } else {
            _activeNotifications.value = (listOf(item) + _activeNotifications.value.filterNot { it.key == item.key }).take(50)
        }
        if (!NotificationFilterRepository.isQuiet(sbn.packageName)) {
            NotificationVaultRepository.record(item.packageName, item.title, item.text, item.contentIntent)
        }
        syncLegacyNotificationRepo()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        if (sbn == null) return
        _activeNotifications.value = _activeNotifications.value.filterNot { it.key == sbn.key }
        _digestNotifications.value = _digestNotifications.value.filterNot { it.key == sbn.key }
        syncLegacyNotificationRepo()
    }

    private fun syncLegacyNotificationRepo() {
        val browserPkgs = setOf(
            "com.android.chrome",
            "org.mozilla.firefox",
            "com.brave.browser",
            "com.microsoft.emmx",
            "com.sec.android.app.sbrowser",
            "com.opera.browser"
        )
        val socialPkgs = setOf(
            "com.instagram.android",
            "com.facebook.katana",
            "com.facebook.orca",
            "com.twitter.android",
            "com.google.android.youtube",
            "com.reddit.frontpage",
            "com.snapchat.android"
        )
        val sysMap = runCatching { activeNotifications?.associateBy { it.key } }.getOrNull().orEmpty()
        val items = _activeNotifications.value
            .filterNot { NotificationFilterRepository.isQuiet(it.packageName) }
            .map { n ->
                val sbn = sysMap[n.key]
                val notif = sbn?.notification
                val extras = notif?.extras
                val isGroup = extras?.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false) == true ||
                    !extras?.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE).isNullOrBlank()
                val badgeType = when {
                    notif?.category == Notification.CATEGORY_CALL -> com.obsidian.launcher.services.NotificationBadgeType.CALL
                    isGroup -> com.obsidian.launcher.services.NotificationBadgeType.GROUP
                    notif?.category == Notification.CATEGORY_MESSAGE -> com.obsidian.launcher.services.NotificationBadgeType.MESSAGE
                    n.packageName in browserPkgs ||
                        (notif?.category == Notification.CATEGORY_STATUS && n.packageName.contains("browser")) ->
                        com.obsidian.launcher.services.NotificationBadgeType.GLOBE
                    n.packageName in socialPkgs -> com.obsidian.launcher.services.NotificationBadgeType.SOCIAL
                    else -> com.obsidian.launcher.services.NotificationBadgeType.APP
                }
                val appIcon = runCatching { packageManager.getApplicationIcon(n.packageName) }.getOrNull()
                ActiveNotificationItem(
                    key = n.key,
                    packageName = n.packageName,
                    title = n.title,
                    text = n.text,
                    icon = appIcon,
                    contentIntent = n.contentIntent,
                    replyAction = n.replyAction,
                    remoteInput = n.remoteInput,
                    isGroup = isGroup,
                    category = badgeType,
                    postTimeMs = n.timestamp
                )
            }
        NotificationRepository.updateList(items)
    }

    fun refreshFromSystem() {
        runCatching {
            val settings = NotificationSettingsStore.settings.value
            val list = activeNotifications?.mapNotNull { sbn ->
                if (sbn.isOngoing) return@mapNotNull null
                val rule = settings.ruleFor(sbn.packageName)
                if (rule == NotifAppRule.MUTE_IGNORE) return@mapNotNull null
                toObsidianNotif(sbn, settings, rule)
            } ?: emptyList()
            _activeNotifications.value = list
            syncLegacyNotificationRepo()
        }
    }

    private fun toObsidianNotif(
        sbn: StatusBarNotification,
        settings: NotificationSettings,
        rule: NotifAppRule
    ): ObsidianNotif? = runCatching {
        val notif = sbn.notification ?: return null
        val extras = notif.extras ?: Bundle.EMPTY
        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val rawText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (rawTitle.isEmpty() && rawText.isEmpty()) return null

        val appLabel = runCatching {
            val ai = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(ai).toString()
        }.getOrDefault(sbn.packageName)

        val maskByRule = rule == NotifAppRule.MASK_PRIVATE
        val maskByPrivacy = settings.privacyMode != NotifPrivacyMode.SHOW_ALL
        val isMasked = maskByRule || maskByPrivacy

        val displayTitle = when {
            settings.privacyMode == NotifPrivacyMode.HIDE_SENDER_AND_TEXT || maskByRule -> appLabel
            else -> rawTitle.ifEmpty { appLabel }
        }
        val displayText = when {
            isMasked -> "New Notification"
            else -> rawText
        }

        var replyAct: Notification.Action? = null
        var replyInput: RemoteInput? = null
        notif.actions?.forEach { action ->
            val ri = action.remoteInputs?.firstOrNull()
            if (ri != null && replyAct == null) {
                replyAct = action
                replyInput = ri
            }
        }

        ObsidianNotif(
            key = sbn.key,
            packageName = sbn.packageName,
            appLabel = appLabel,
            title = displayTitle,
            text = displayText,
            timestamp = sbn.postTime,
            category = notif.category,
            isMasked = isMasked,
            rule = rule,
            contentIntent = notif.contentIntent,
            replyAction = replyAct,
            remoteInput = replyInput
        )
    }.getOrNull()

    companion object {
        @Volatile
        var instance: ObsidianNotificationListenerService? = null
            private set

        private val _activeNotifications = MutableStateFlow<List<ObsidianNotif>>(emptyList())
        val activeNotifications: StateFlow<List<ObsidianNotif>> = _activeNotifications.asStateFlow()

        private val _digestNotifications = MutableStateFlow<List<ObsidianNotif>>(emptyList())
        val digestNotifications: StateFlow<List<ObsidianNotif>> = _digestNotifications.asStateFlow()

        private val _historyNotifications = MutableStateFlow<List<ObsidianNotif>>(emptyList())
        val historyNotifications: StateFlow<List<ObsidianNotif>> = _historyNotifications.asStateFlow()

        fun isListenerEnabled(context: Context): Boolean {
            return runCatching {
                val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
                val cn = ComponentName(context, ObsidianNotificationListenerService::class.java).flattenToString()
                flat.contains(cn)
            }.getOrDefault(false)
        }

        fun dismiss(key: String) {
            runCatching { instance?.cancelNotification(key) }
            _activeNotifications.value = _activeNotifications.value.filterNot { it.key == key }
            _digestNotifications.value = _digestNotifications.value.filterNot { it.key == key }
        }

        fun dismissAll() {
            runCatching { instance?.cancelAllNotifications() }
            _activeNotifications.value = emptyList()
            _digestNotifications.value = emptyList()
        }

        fun clearHistory() {
            _historyNotifications.value = emptyList()
        }

        fun openApp(context: Context, notif: ObsidianNotif) {
            val pi = notif.contentIntent
            val launched = if (pi != null) {
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        val opts = ActivityOptions.makeBasic().apply {
                            pendingIntentBackgroundActivityStartMode =
                                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        }.toBundle()
                        pi.send(context, 0, null, null, null, null, opts)
                    } else {
                        pi.send()
                    }
                    true
                }.getOrDefault(false)
            } else {
                false
            }
            if (!launched) {
                runCatching {
                    context.packageManager.getLaunchIntentForPackage(notif.packageName)
                        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        ?.let { context.startActivity(it) }
                }
            }
        }

        fun sendInlineReply(context: Context, notif: ObsidianNotif, replyText: String): Boolean {
            val action = notif.replyAction ?: return false
            val ri = notif.remoteInput ?: return false
            return runCatching {
                val intent = Intent()
                val bundle = Bundle().apply { putCharSequence(ri.resultKey, replyText) }
                RemoteInput.addResultsToIntent(arrayOf(ri), intent, bundle)
                action.actionIntent.send(context, 0, intent)
                true
            }.getOrDefault(false)
        }
    }
}
