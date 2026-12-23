# Rogue Checkers — Release R8 / ProGuard Keep Rules
# Ready for Google Play release builds (safe to enable isMinifyEnabled = true in Play release).

# Preserve line numbers and source file info for Play Console crash de-obfuscation
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep Firestore data models and @Keep-annotated classes
-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.data.UserProfile { *; }
-keep class com.example.data.MatchRecord { *; }
-keep class com.example.data.LeaderboardEntry { *; }

# Keep Kotlin metadata used by reflection and serialization
-keep class kotlin.Metadata { *; }

# Firebase Firestore & Auth reflection/deserialization safety
-keepclassmembers class * {
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}
-dontwarn com.google.firebase.**
-dontwarn io.grpc.**
-dontwarn com.google.common.**

# Google Play Games Services v2
-keep class com.google.android.gms.games.** { *; }
-dontwarn com.google.android.gms.games.**

# Jetpack Credential Manager & Google Identity Services
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**
-dontwarn com.google.android.libraries.identity.googleid.**
