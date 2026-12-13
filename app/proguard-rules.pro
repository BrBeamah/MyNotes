-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.brbeamah.mynotes.data.sync.**$$serializer { *; }
-keepclassmembers class com.brbeamah.mynotes.data.sync.** {
    *** Companion;
}
