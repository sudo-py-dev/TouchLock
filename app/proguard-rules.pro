# ProGuard rules for TouchLock

# ── Kotlin ────────────────────────────────────────────────────────────────────
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
-keepclassmembers class **$WhenMappings { <fields>; }

# ── Jetpack Compose ───────────────────────────────────────────────────────────
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# ── Hilt ─────────────────────────────────────────────────────────────────────
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keepclasseswithmembernames class * { @dagger.* <fields>; @dagger.* <methods>; }

# ── Room ──────────────────────────────────────────────────────────────────────
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.**

# ── jBCrypt ───────────────────────────────────────────────────────────────────
-keep class org.mindrot.jbcrypt.** { *; }

# ── EncryptedSharedPreferences ────────────────────────────────────────────────
-keep class androidx.security.crypto.** { *; }

# ── Models — preserve field names for Room type converters & JSON ─────────────
-keepclassmembers class com.touchlock.data.local.entity.** { *; }
-keepclassmembers class com.touchlock.domain.model.** { *; }

# ── Enums ─────────────────────────────────────────────────────────────────────
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
