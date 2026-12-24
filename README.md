# Obsidian Launcher

### [Download Latest APK (`app-debug.apk`)](https://github.com/itsjatin080/obsidian-launcher/releases/download/latest/app-debug.apk)

Minimalist 120Hz OLED Liquid Glass Android launcher (`com.obsidian.launcher`, Android 16 / API 36, `arm64-v8a`, non-root).

## Features
- **Inter OLED Liquid Glass UI**: `#050505` pitch black, `#1A1A1D` smoked glass (`0.8.dp` `#8E8E93` hairline border), bundled `Inter` font, `tnum` tabular numerals, and `ObsidianMotion` 120Hz GPU press-scale animations.
- **Global Volume Dial & 4-Stream Mixer (`VolumeSyncRepository`)**: Two-way real-time sync between hardware volume keys, curved rotary dial, 4-stream mixer (Media/Ring/Alarm/Notif), and Control Center.
- **Global 2-Step Dynamic Island & Notification Vault**: Bubble-to-banner spring animation, swipe-to-dismiss, `RemoteInput` inline reply, 1-tap OTP copy, and Notification Masking.
- **Security & Privacy**: Post-Unlock PIN + Biometric Lock (`FLAG_SECURE`, Forgot PIN via Biometric), Keystore `AES/GCM/NoPadding` Locked Notes, Strict Biometric Mode, and Security Cooldown.
- **ObsidianCameraHub (Offline)**: Single shared `ProcessCameraProvider` for **Eye Distance Guard**, **Anti-Peek Auto-Black Shield**, and **Trusted Face Profiles** (`mobilefacenet.tflite`).
- **Obsidian Link (P2P)**: WebRTC DTLS-SRTP Voice/Video calls & encrypted chat (`OBS-XXXX-XX`, 0 bytes stored on servers).
- **Utilities & Game Safety**: Standby Desk Clock, OLED Charging, Music Player + EQ + Sleep Timer, Focus/Exam Mode, Voice Memos, Calculator/Units, Screen Time, Crash-Loop Safe Mode, and **Auto Game Mode** (pauses camera/sensors during Free Fire).

## Oppo K13x Setup
1. **Default Home**: Set **Obsidian** as Default Home.
2. **Accessibility**: Enable **Obsidian** in **Settings → Accessibility** (if blocked on sideloaded APK: App Info → ⋮ → **Allow restricted settings**).
3. **Camera, Notification Access & Battery**: Grant Camera/Notification Access and set Battery to **Unrestricted** + **Auto-Launch ON**.
