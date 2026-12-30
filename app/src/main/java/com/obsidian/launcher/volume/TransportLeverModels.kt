package com.obsidian.launcher.volume

import androidx.compose.ui.graphics.Color

enum class TransportLeverStyle(
    val displayName: String,
    val shortLabel: String,
    val accentHex: Long,
    val peakHex: Long,
    val detentCount: Int,
    val topTag: String,
    val bottomTag: String
) {
    JET_THROTTLE(
        displayName = "Aeroplane Jet Throttle",
        shortLabel = "Jet",
        accentHex = 0xFF64D2FF,
        peakHex = 0xFFFF9F0A,
        detentCount = 5,
        topTag = "TOGA",
        bottomTag = "IDLE"
    ),
    ROCKET_BOOSTER(
        displayName = "Rocket Booster Lever",
        shortLabel = "Rocket",
        accentHex = 0xFFFF9F0A,
        peakHex = 0xFFFF453A,
        detentCount = 6,
        topTag = "MAX-Q",
        bottomTag = "OFF"
    ),
    CAR_GEAR_STICK(
        displayName = "Car Gear Shifter",
        shortLabel = "Gear",
        accentHex = 0xFFF5F5F7,
        peakHex = 0xFFFF453A,
        detentCount = 7,
        topTag = "G6",
        bottomTag = "N"
    ),
    TRAIN_BRAKE(
        displayName = "Train Notch Brake",
        shortLabel = "Train",
        accentHex = 0xFF30D158,
        peakHex = 0xFFFF9F0A,
        detentCount = 10,
        topTag = "RUN 8",
        bottomTag = "STOP"
    ),
    STUDIO_FADER(
        displayName = "Studio Console Fader",
        shortLabel = "Fader",
        accentHex = 0xFFF5F5F7,
        peakHex = 0xFF30D158,
        detentCount = 10,
        topTag = "0 dB",
        bottomTag = "-∞"
    ),
    SUBMARINE_DEPTH(
        displayName = "Submarine Depth Wheel",
        shortLabel = "Sub",
        accentHex = 0xFF0A84FF,
        peakHex = 0xFF64D2FF,
        detentCount = 8,
        topTag = "MAX",
        bottomTag = "0M"
    ),
    REACTOR_CORE(
        displayName = "Reactor Energy Core",
        shortLabel = "Core",
        accentHex = 0xFFBF5AF2,
        peakHex = 0xFF64D2FF,
        detentCount = 8,
        topTag = "100%",
        bottomTag = "0%"
    ),
    HYDRAULIC_VALVE(
        displayName = "Hydraulic Pressure Valve",
        shortLabel = "Valve",
        accentHex = 0xFFFFD60A,
        peakHex = 0xFFFF453A,
        detentCount = 6,
        topTag = "HIGH",
        bottomTag = "LOW"
    );

    val accentColor: Color get() = Color(accentHex)
    val peakColor: Color get() = Color(peakHex)
}
