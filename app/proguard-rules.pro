-keep class com.obsidian.launcher.services.ObsidianVolumeAccessibilityService { *; }
-keep class com.obsidian.launcher.notifications.ObsidianNotificationListenerService { *; }
-keep class com.obsidian.launcher.services.ObsidianKeepAliveService { *; }
-keep class com.obsidian.launcher.services.ObsidianBootReceiver { *; }
-keep class com.obsidian.launcher.crash.CrashRecoveryActivity { *; }

-keep class com.google.mlkit.vision.face.** { *; }
-dontwarn com.google.mlkit.**

-keep class androidx.biometric.** { *; }
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# WebRTC (io.getstream:stream-webrtc-android)
-keep class org.webrtc.** { *; }
-keepclassmembers class org.webrtc.** {
    native <methods>;
}
-dontwarn org.webrtc.**

# OkHttp & Okio
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

# ZXing QR
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# DataStore
-keep class androidx.datastore.** { *; }
