# Keep SQLCipher native entry points
-keep class net.zetetic.database.sqlcipher.** { *; }
-keep class net.zetetic.database.** { *; }
-dontwarn net.zetetic.database.sqlcipher.**

# Keep Kotlinx Serialization generated serializers for Nav3 routes & export manifest
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.chjulian.journal.**$$serializer { *; }
-keepclassmembers class com.chjulian.journal.** {
    *** Companion;
}
-keepclasseswithmembers class com.chjulian.journal.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Jetpack Glance ActionCallback public constructors
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}

# Strip verbose debug logs in release builds to protect privacy
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}
