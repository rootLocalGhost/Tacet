# Shizuku & Hidden API
-keep class rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**
-keep class org.lsposed.hiddenapibypass.** { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class dev.tacet.debloater.**$$serializer { *; }
-keepclassmembers class dev.tacet.debloater.** { *** Companion; }
-keepclasseswithmembers class dev.tacet.debloater.** { kotlinx.serialization.KSerializer serializer(...); }
