# Keep kotlinx.serialization classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.streamsphere.tv.model.**$$serializer { *; }
-keepclassmembers class com.streamsphere.tv.model.** { *** Companion; }
-keepclasseswithmembers class com.streamsphere.tv.model.** { kotlinx.serialization.KSerializer serializer(...); }
