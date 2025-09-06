#-dontshrink
#-keepclasseswithmembernames class com.nvidia.devtech.*, com.wardrumstudios.utils.*

-keep class com.nvidia.devtech.* { *; }

-keep class com.wardrumstudios.utils.* { *; }

-keep class com.newcityrp.launcher.* { *; }

-dontwarn javax.servlet.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Keep your entry packages (activities/services/receivers used by OS / reflection)
-keep class com.newcityrp.launcher.** { *; }

# Keep native methods (important for JNI)
-keepclasseswithmembernames class * {
    native <methods>;
}

# WorkManager / androidx
-keep class androidx.work.** { *; }
-keep class androidx.work.impl.background.systemjob.** { *; }
-keep class androidx.work.impl.foreground.SystemForegroundService { *; }

# Firebase - keep related classes for analytics/crashlytics and mapping upload
-keep class com.google.firebase.** { *; }
-keepnames class com.google.firebase.** { *; }

# Keep FileProvider paths usage (provider authorities)
-keep class androidx.core.content.FileProvider { *; }

# If you use Json annotations or reflective instantiation
-keepattributes *Annotation*

# Keep classes annotated with @Obfuscate if plugin expects this
-keep @com.joom.paranoid.Obfuscate class * { *; }

# Keep Activities / Services / BroadcastReceivers declared in AndroidManifest
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider

# Keep Parcelable / Serializable implementations
-keepclassmembers class * implements android.os.Parcelable {
  public static final android.os.Parcelable$Creator *;
}
