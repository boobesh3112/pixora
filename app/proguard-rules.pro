# PIXORA ProGuard / R8 Release Keep Rules

-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Keep Room database, entities, DAOs, type converters, and generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keepclassmembers class com.pixora.app.data.local.** { *; }
-keep class com.pixora.app.domain.model.** { *; }

# Keep BroadcastReceiver and FileProvider declared in AndroidManifest.xml
-keep class com.pixora.app.core.sharing.ShareTargetChosenReceiver { *; }
-keep class androidx.core.content.FileProvider { *; }

# Keep org.json / backup models and crypto helpers
-keep class com.pixora.app.core.backup.** { *; }
-dontwarn org.json.**

# Keep Coil image loading components
-keep class coil.** { *; }
-dontwarn coil.**

# Keep Kotlin Coroutines & DataStore
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**
