# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Keep line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve Room entities, DAOs, and database classes
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Preserve data models serialized manually or mapped to Firestore/JSON
-keep class com.example.data.local.** { *; }
-keep class com.example.data.backup.** { *; }
-keep class com.example.data.repository.MetodosCobroConfig { *; }
-keep class com.example.data.repository.CuentaNacionalConfig { *; }
-keep class com.example.data.repository.PagoMovilConfig { *; }
-keep class com.example.data.repository.BinanceConfig { *; }
-keep class com.example.data.repository.OpcionesCatalogoConfig { *; }
-keep class com.example.data.repository.TallerConfig { *; }

# Firebase & Google Credential Manager / Play Services safety
-dontwarn com.google.firebase.**
-dontwarn androidx.credentials.**
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.credentials.playservices.** { *; }

# Keep Android JobService & BroadcastReceiver entry points declared in Manifest
-keep class com.example.notifications.WebOrdersSyncJobService { *; }
-keep class com.example.notifications.WebOrdersBootReceiver { *; }

