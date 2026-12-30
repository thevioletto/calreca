# Keep Kotlin Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.calreca.app.**$$serializer { *; }
-keepclassmembers class com.calreca.app.** { *** Companion; }
-keepclasseswithmembers class com.calreca.app.** { kotlinx.serialization.KSerializer serializer(...); }
