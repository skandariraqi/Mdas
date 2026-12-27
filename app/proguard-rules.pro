# Mada Sadaf (مَدَى سَدْف) — Production ProGuard / R8 Release Rules

# Preserve WebView JavaScript bridge methods (LiqaaBridge inside MeetingRoomScreen)
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Preserve Firebase Firestore serialization models (@Keep & data classes)
-keep class com.example.data.cloud.** { *; }
-keepclassmembers class com.example.data.cloud.** { *; }

# Preserve Room entities, DAOs, and database classes
-keep class com.example.data.local.** { *; }

# Preserve meeting HTML/config helpers
-keep class com.example.meeting.** { *; }

# Keep stack trace line numbers for crash diagnostics while obfuscating source filenames
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
