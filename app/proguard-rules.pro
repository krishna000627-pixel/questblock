# QuestBlock R8 / ProGuard hardening rules

# Preserve line numbers and source file names for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Room entities, DAOs, and database classes
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep Walkman & SmarterPhone services, receivers, and data models
-keep class com.krishna.questblock.service.WalkmanPlaybackService { *; }
-keep class com.krishna.questblock.service.WalkmanMediaReceiver { *; }
-keep class com.krishna.questblock.service.WalkmanMediaController { *; }
-keep class com.krishna.questblock.data.YtTrack { *; }
-keep class com.krishna.questblock.data.YtPlaylist { *; }
-keep class com.krishna.questblock.data.YtMusicEngine { *; }
-keep class com.krishna.questblock.data.SmarterPrefs { *; }
-keep class com.krishna.questblock.data.SmarterLcdColors { *; }

# Keep MediaSession / Notification callbacks invoked via Binder
-keepclassmembers class * extends android.media.session.MediaSession$Callback {
    public *;
}

# Keep JavaScript / WebView interfaces if used
-keepattributes *Annotation*
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Suppress benign warnings for optional Android/Kotlin reflection references
-dontwarn kotlin.reflect.**
-dontwarn org.slf4j.**
