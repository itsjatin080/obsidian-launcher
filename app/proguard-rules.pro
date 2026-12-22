-keep class com.obsidian.launcher.services.ObsidianVolumeAccessibilityService { *; }
-keep class com.obsidian.launcher.services.ObsidianNotificationListenerService { *; }
-keep class com.obsidian.launcher.services.ObsidianKeepAliveService { *; }
-keep class com.obsidian.launcher.services.ObsidianBootReceiver { *; }
-keep class com.obsidian.launcher.services.AiAgentRepository { *; }
-keep class com.obsidian.launcher.crash.CrashRecoveryActivity { *; }

-keep class com.google.mlkit.vision.face.** { *; }
-dontwarn com.google.mlkit.**

-keep class androidx.biometric.** { *; }
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}
