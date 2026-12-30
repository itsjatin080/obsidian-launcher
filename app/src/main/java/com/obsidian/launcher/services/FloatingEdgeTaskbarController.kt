package com.obsidian.launcher.services

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.obsidian.launcher.osbuilder.CockpitSoundEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class FloatingEdgeTaskbarController(
    private val service: AccessibilityService
) {
    private val wm = service.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    private var rootView: FrameLayout? = null
    private var scope: CoroutineScope? = null
    private var collectJob: Job? = null
    private var expanded = false
    private var showVolumePopup = false
    private var showAlertPill = false
    private var lastAlertKey: String? = null
    private var alertHideJob: Job? = null
    private var torchOn = false
    private var selectedGroup: AppNotifGroup? = null

    private fun dp(v: Int): Int = (v * service.resources.displayMetrics.density).toInt()

    fun isEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences("obsidian_edge_dock", Context.MODE_PRIVATE)
        return prefs.getBoolean("floating_taskbar_enabled", false)
    }

    fun attach() {
        val manager = wm ?: return
        if (rootView != null || !isEnabled(service)) return
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = s

        val container = FrameLayout(service)
        rootView = container

        val settings = ObsidianSettingsRepository.settings.value
        val screenH = service.resources.displayMetrics.heightPixels
        val yOffset = (settings.edgeTriggerFraction * screenH).toInt().coerceIn(dp(48), (screenH * 0.8f).toInt())
        val isRight = settings.dialSide == DialSide.RIGHT

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or (if (isRight) Gravity.END else Gravity.START)
            y = yOffset
        }

        runCatching {
            manager.addView(container, lp)
        }.onFailure {
            rootView = null
            s.cancel()
            scope = null
            return
        }

        collectJob = s.launch {
            NotificationRepository.groupedNotifications.collectLatest { groups ->
                val latest = groups.firstOrNull()
                val latestKey = latest?.items?.firstOrNull()?.key
                val isPortrait = service.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
                if (!expanded && isPortrait && latest != null && latestKey != null && latestKey != lastAlertKey) {
                    lastAlertKey = latestKey
                    showAlertPill = true
                    alertHideJob?.cancel()
                    alertHideJob = s.launch {
                        kotlinx.coroutines.delay(2600L)
                        showAlertPill = false
                        rootView?.let { render(it, NotificationRepository.groupedNotifications.value) }
                    }
                }
                render(container, groups)
            }
        }
    }

    fun detach() {
        alertHideJob?.cancel()
        alertHideJob = null
        collectJob?.cancel()
        collectJob = null
        scope?.cancel()
        scope = null
        val view = rootView ?: return
        rootView = null
        runCatching { wm?.removeViewImmediate(view) }
    }

    private fun render(container: FrameLayout, groups: List<AppNotifGroup>) {
        container.removeAllViews()
        val isLandscape = service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val totalUnread = groups.sumOf { it.count }

        if (!expanded) {
            val handleWrap = LinearLayout(service).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(6), dp(4), dp(6), dp(4))
                setOnClickListener {
                    CockpitSoundEngine.playGearShift()
                    expanded = true
                    render(container, groups)
                }
            }

            if (totalUnread > 0) {
                val badge = TextView(service).apply {
                    text = totalUnread.toString()
                    textSize = 9f
                    setTextColor(Color.parseColor("#050505"))
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.parseColor("#F5F5F7"))
                    }
                }
                handleWrap.addView(badge, LinearLayout.LayoutParams(dp(18), dp(18)).apply {
                    bottomMargin = dp(4)
                })
            }

            val pill = View(service).apply {
                val alphaVal = when {
                    isLandscape -> 0.12f
                    totalUnread > 0 -> 0.72f
                    else -> 0.28f
                }
                alpha = alphaVal
                background = GradientDrawable().apply {
                    cornerRadius = dp(999).toFloat()
                    setColor(Color.parseColor("#F5F5F7"))
                }
            }
            handleWrap.addView(pill, LinearLayout.LayoutParams(dp(6), dp(72)))
            if (showAlertPill && groups.isNotEmpty() && !isLandscape) {
                val latest = groups.first()
                val masked = PrivacySettingsRepository.state.value.notificationMasking
                val alertRow = LinearLayout(service).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(10), dp(6), dp(12), dp(6))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(999).toFloat()
                        setColor(Color.parseColor("#F00D0D10"))
                        setStroke(dp(1), Color.parseColor("#2C2C32"))
                    }
                    setOnClickListener {
                        runCatching { latest.items.firstOrNull()?.contentIntent?.send() }
                        showAlertPill = false
                        alertHideJob?.cancel()
                        render(container, groups)
                    }
                }
                val iconImg = ImageView(service).apply {
                    latest.appIcon?.let { setImageDrawable(it) }
                    scaleType = ImageView.ScaleType.CENTER_CROP
                }
                val alertTxt = TextView(service).apply {
                    text = if (masked) "New notification" else latest.latestTitle.ifBlank { latest.latestText }
                    textSize = 11f
                    setTextColor(Color.parseColor("#F5F5F7"))
                    maxLines = 1
                }
                alertRow.addView(iconImg, LinearLayout.LayoutParams(dp(20), dp(20)).apply { marginEnd = dp(8) })
                alertRow.addView(alertTxt)
                val rowWrap = LinearLayout(service).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                rowWrap.addView(alertRow, LinearLayout.LayoutParams(dp(184), LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) })
                rowWrap.addView(handleWrap)
                container.addView(rowWrap)
            } else {
                container.addView(handleWrap)
            }
            return
        }

        // Expanded Floating Taskbar Rail
        val outerRow = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }

        val activeGroup = selectedGroup?.let { sel -> groups.firstOrNull { it.packageName == sel.packageName } }
        if (activeGroup != null) {
            outerRow.addView(buildPopover(container, groups, activeGroup), LinearLayout.LayoutParams(dp(210), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(8)
            })
        }

        val rail = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(8), dp(10), dp(8), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(22).toFloat()
                setColor(Color.parseColor("#F00D0D10"))
                setStroke(dp(1), Color.parseColor("#2C2C32"))
            }
        }

        val scroll = ScrollView(service)
        val notifCol = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        groups.take(8).forEach { group ->
            val slot = FrameLayout(service).apply {
                setOnClickListener {
                    selectedGroup = if (selectedGroup?.packageName == group.packageName) null else group
                    render(container, groups)
                }
            }
            val iconView = ImageView(service).apply {
                group.appIcon?.let { setImageDrawable(it) }
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
            slot.addView(iconView, FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER))

            val countPill = TextView(service).apply {
                text = group.count.toString()
                textSize = 9f
                setTextColor(Color.parseColor("#050505"))
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#F5F5F7"))
                }
            }
            slot.addView(countPill, FrameLayout.LayoutParams(dp(15), dp(15), Gravity.TOP or Gravity.END))

            if (group.badgeType != NotificationBadgeType.APP) {
                val dotColor = when (group.badgeType) {
                    NotificationBadgeType.GROUP -> "#30D158"
                    NotificationBadgeType.MESSAGE -> "#0A84FF"
                    NotificationBadgeType.GLOBE -> "#64D2FF"
                    NotificationBadgeType.SOCIAL -> "#FF9F0A"
                    NotificationBadgeType.CALL -> "#30D158"
                    NotificationBadgeType.APP -> "#8E8E93"
                }
                val typeDot = View(service).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.parseColor(dotColor))
                        setStroke(dp(1), Color.parseColor("#050505"))
                    }
                }
                slot.addView(typeDot, FrameLayout.LayoutParams(dp(10), dp(10), Gravity.BOTTOM or Gravity.END))
            }

            notifCol.addView(slot, LinearLayout.LayoutParams(dp(42), dp(42)).apply {
                bottomMargin = dp(8)
            })
        }
        scroll.addView(notifCol)
        rail.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(220)))

        val divider = View(service).apply {
            setBackgroundColor(Color.parseColor("#26262C"))
        }
        rail.addView(divider, LinearLayout.LayoutParams(dp(36), dp(1)).apply {
            topMargin = dp(6)
            bottomMargin = dp(6)
        })

        // Quick Controls
        rail.addView(quickBtn("H") {
            service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            expanded = false
            selectedGroup = null
            render(container, groups)
        })
        rail.addView(quickBtn("R") {
            service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            expanded = false
            selectedGroup = null
            render(container, groups)
        })
        rail.addView(quickBtn("V+") {
            showVolumePopup = !showVolumePopup
            CockpitSoundEngine.playLeverToggle(showVolumePopup)
            val am = service.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
            render(container, groups)
        })
        rail.addView(quickBtn("T") {
            toggleTorch()
        })
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            rail.addView(quickBtn("L") {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
                expanded = false
                selectedGroup = null
                render(container, groups)
            })
        }
        rail.addView(quickBtn("X") {
            expanded = false
            showVolumePopup = false
            selectedGroup = null
            render(container, groups)
        })

        if (showVolumePopup) {
            val am = service.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val maxVol = (am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
            val curVol = am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0

            val volBox = LinearLayout(service).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = GradientDrawable().apply {
                    cornerRadius = dp(18).toFloat()
                    setColor(Color.parseColor("#F50D0D10"))
                    setStroke(dp(1), Color.parseColor("#2C2C32"))
                }
            }

            val pctLabel = TextView(service).apply {
                val pct = ((curVol.toFloat() / maxVol.toFloat()) * 100f).toInt()
                text = "$pct%"
                setTextColor(Color.parseColor("#F5F5F7"))
                textSize = 11f
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(6))
            }

            val seekBar = android.widget.SeekBar(service).apply {
                max = maxVol
                progress = curVol
                progressTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#64D2FF"))
                thumbTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#F5F5F7"))
                setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                        if (fromUser) {
                            val pct = ((progress.toFloat() / maxVol.toFloat()) * 100f).toInt().coerceIn(0, 100)
                            pctLabel.text = "$pct%"
                            VolumeSyncRepository.setStreamPercent(service, AudioManager.STREAM_MUSIC, pct)
                            CockpitSoundEngine.playGridTick()
                        }
                    }
                    override fun onStartTrackingTouch(sb: android.widget.SeekBar?) {
                        VolumeSyncRepository.beginUserDrag()
                    }
                    override fun onStopTrackingTouch(sb: android.widget.SeekBar?) {
                        VolumeSyncRepository.endUserDrag(service)
                    }
                })
            }

            volBox.addView(pctLabel)
            volBox.addView(seekBar, LinearLayout.LayoutParams(dp(128), LinearLayout.LayoutParams.WRAP_CONTENT))
            outerRow.addView(volBox, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(8)
            })
        }

        outerRow.addView(rail, LinearLayout.LayoutParams(dp(68), LinearLayout.LayoutParams.WRAP_CONTENT))
        container.addView(outerRow)
    }

    private fun buildPopover(
        container: FrameLayout,
        groups: List<AppNotifGroup>,
        group: AppNotifGroup
    ): LinearLayout {
        val masked = PrivacySettingsRepository.state.value.notificationMasking
        val box = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.parseColor("#F2121215"))
                setStroke(dp(1), Color.parseColor("#2C2C32"))
            }
        }
        val title = TextView(service).apply {
            text = "${group.latestTitle} (${group.count})"
            textSize = 13f
            setTextColor(Color.parseColor("#F5F5F7"))
        }
        val body = TextView(service).apply {
            text = if (masked) "New notification" else group.latestText
            textSize = 11f
            setTextColor(Color.parseColor("#8E8E93"))
            maxLines = 3
        }
        box.addView(title)
        box.addView(body, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(4)
            bottomMargin = dp(8)
        })

        val btnRow = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        btnRow.addView(actionPill("Open") {
            runCatching { group.items.firstOrNull()?.contentIntent?.send() }
            expanded = false
            selectedGroup = null
            render(container, groups)
        })
        btnRow.addView(actionPill("Clear") {
            CockpitSoundEngine.playDustWhoosh()
            group.items.forEach { NotificationRepository.dismiss(it.key) }
            selectedGroup = null
        })
        box.addView(btnRow)
        return box
    }

    private fun actionPill(label: String, onClick: () -> Unit): TextView = TextView(service).apply {
        text = label
        textSize = 11f
        setTextColor(Color.parseColor("#050505"))
        setPadding(dp(10), dp(5), dp(10), dp(5))
        background = GradientDrawable().apply {
            cornerRadius = dp(999).toFloat()
            setColor(Color.parseColor("#F5F5F7"))
        }
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(6)
        }
        setOnClickListener { onClick() }
    }

    private fun quickBtn(label: String, onClick: () -> Unit): TextView = TextView(service).apply {
        text = label
        textSize = 11f
        setTextColor(Color.parseColor("#F5F5F7"))
        gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#18181D"))
            setStroke(dp(1), Color.parseColor("#2C2C32"))
        }
        layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply {
            bottomMargin = dp(6)
        }
        setOnClickListener { onClick() }
    }

    private fun toggleTorch() {
        val cm = service.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        runCatching {
            val id = cm.cameraIdList.firstOrNull() ?: return
            torchOn = !torchOn
            cm.setTorchMode(id, torchOn)
        }
    }
}
