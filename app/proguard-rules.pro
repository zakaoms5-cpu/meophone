# NeonDialer ProGuard / R8 Rules

# Preserve line numbers for offline CrashLog stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Android entry points & manifest-declared components
-keep class com.neondialer.app.NeonApp { *; }
-keep class com.example.MainActivity { *; }
-keep class com.neondialer.app.CrashReportActivity { *; }
-keep class com.neondialer.app.ui.incall.InCallActivity { *; }
-keep class com.neondialer.app.telecom.NeonInCallService { *; }
-keep class com.neondialer.app.telecom.CallActionReceiver { *; }
-keep class com.neondialer.app.recording.RecordingService { *; }
-keep class com.neondialer.app.recording.RecordingHelperService { *; }

# Keep API 33+ isolated AGSL helper
-keep class com.neondialer.app.ui.main.AgslLensHelper { *; }
-dontwarn android.graphics.RuntimeShader
-dontwarn android.graphics.RenderEffect

# DataStore & Coroutines
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}
-dontwarn kotlinx.coroutines.**
