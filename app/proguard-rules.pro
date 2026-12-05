# Keep Kotlinx Serialization models & Navigation routes for R8
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.example.ui.navigation.**$$serializer { *; }
-keepclassmembers class com.example.ui.navigation.** { *** Companion; }
-keep,includedescriptorclasses class com.example.data.local.**$$serializer { *; }
-keepclassmembers class com.example.data.local.** { *** Companion; }
