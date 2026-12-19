# Add project specific ProGuard rules here.
# Keep Shizuku reflection methods (Shizuku.newProcess)
-keep class rikka.shizuku.** { *; }
-keep class dev.rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**

# Keep NetCordon data models, enums & Shizuku bridge
-keep class com.sachinmandawi.netcordon.AppIsolationMode { *; }
-keep class com.sachinmandawi.netcordon.AppInfo { *; }
-keep class com.sachinmandawi.netcordon.FirewallSchedule { *; }
-keep class com.sachinmandawi.netcordon.ProfileImportSummary { *; }
-keep class com.sachinmandawi.netcordon.UpdateCheckResult { *; }
-keep class com.sachinmandawi.netcordon.ShizukuManager { *; }
-keep class com.sachinmandawi.netcordon.themes.ThemeMode { *; }
-keep class com.sachinmandawi.netcordon.themes.ThemeSpec { *; }
-keep class com.sachinmandawi.netcordon.themes.ThemeSelection { *; }
