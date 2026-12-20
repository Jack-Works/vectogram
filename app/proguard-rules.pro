# R8 optimization & aggressive Miuix pruning
-optimizationpasses 5
-allowaccessmodification

# Keep Kotlinx Serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.arkgram.**$$serializer { *; }
-keepclassmembers class com.arkgram.** {
    *** Companion;
}
-keepclasseswithmembers class com.arkgram.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Matrix Rust SDK / JNA / UniFFI
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }
-keep class uniffi.** { *; }
-keep class org.matrix.rustcomponents.** { *; }
-dontwarn com.sun.jna.**
-dontwarn java.awt.**
-dontwarn javax.naming.**
-dontwarn org.slf4j.**

# Explicitly allow R8 to prune all unused Miuix icons and components
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
