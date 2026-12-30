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

# Keep line numbers for readable crash recovery logs (obfuscates class/method names safely)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Core Activities & Application
-keep class com.obsidian.launcher.ObsidianApplication { *; }
-keep class com.obsidian.launcher.MainActivity { *; }
-keep class com.obsidian.launcher.StudioActivity { *; }
-keep class com.obsidian.launcher.LauncherLockActivity { *; }

# Keep Enum values()/valueOf() for ALL persisted JSON & SharedPreferences enums
-keepclassmembers enum com.obsidian.launcher.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep data models / JSON helpers & Keystore crypto helpers safe
-keep class com.obsidian.launcher.osbuilder.OsBlueprintStore { *; }
-keep class com.obsidian.launcher.osbuilder.OsBlueprint { *; }
-keep class com.obsidian.launcher.osbuilder.OsScreenPage { *; }
-keep class com.obsidian.launcher.osbuilder.OsModuleNode { *; }
-keep class com.obsidian.launcher.vault.ZeroKnowledgeVaultManager { *; }
-keep class com.obsidian.launcher.services.ObsidianSecurePrefs { *; }
-keep class com.obsidian.launcher.services.LauncherLockStore { *; }

# org.json safety
-keep class org.json.** { *; }
-dontwarn org.json.**

# Kotlinx Coroutines & Compose reflection safety
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn androidx.compose.**
