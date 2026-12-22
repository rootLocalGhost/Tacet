# Shizuku & Hidden API
-keep class rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**
-keep class org.lsposed.hiddenapibypass.** { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.rootlocalghost.tacet.**$$serializer { *; }
-keepclassmembers class com.rootlocalghost.tacet.** { *** Companion; }
-keepclasseswithmembers class com.rootlocalghost.tacet.** { kotlinx.serialization.KSerializer serializer(...); }
