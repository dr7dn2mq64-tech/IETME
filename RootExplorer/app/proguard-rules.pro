# RootExplorer ProGuard Rules

# Keep Root service
-keep class com.rootexplorer.util.RootService { *; }

# Keep APK parser
-keep class com.google.android.apkparser.** { *; }

# libsu
-keep class com.topjohnwu.superuser.** { *; }
-dontwarn com.topjohnwu.superuser.**