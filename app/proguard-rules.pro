# TouchLock release rules. Library consumer rules (Hilt, Room, Tink) still apply.
# These rules only name classes this app looks up by name or stores by name.

# Manifest components. R8 already sees the manifest; the names stay explicit so a
# shrink pass cannot drop the overlay, the accessibility service, or boot startup.
-keep class com.touchlock.TouchLockApp
-keep class com.touchlock.presentation.setup.SetupActivity
-keep class com.touchlock.presentation.overlay.OverlayService
-keep class com.touchlock.service.TouchLockAccessibilityService
-keep class com.touchlock.receiver.BootReceiver
-keep class com.touchlock.presentation.recovery.RecoveryActivity

# Room stores these enum constants as their source names (PIN, SYSTEM, iw, …).
-keep enum com.touchlock.domain.model.AuthMethod {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    **[] $VALUES;
    *;
}
-keep enum com.touchlock.domain.model.AppTheme {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    **[] $VALUES;
    *;
}
-keep enum com.touchlock.domain.model.AppLanguage {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    **[] $VALUES;
    *;
}

# The single persisted row. Room's generated _Impl calls this constructor and its fields.
-keep class com.touchlock.data.local.entity.PinConfig { *; }

# Tink references Error Prone annotations that are not packaged. They are compile-time
# markers only, so R8 can ignore the missing classes.
-dontwarn com.google.errorprone.annotations.CanIgnoreReturnValue
-dontwarn com.google.errorprone.annotations.CheckReturnValue
-dontwarn com.google.errorprone.annotations.Immutable
-dontwarn com.google.errorprone.annotations.RestrictedApi

# Drop verbose and debug logs from release. Warnings and errors stay.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
