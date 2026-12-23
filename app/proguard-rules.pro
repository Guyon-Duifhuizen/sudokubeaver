# Keep kotlinx.serialization serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.sudokubeaver.domain.model.**$$serializer { *; }
-keepclassmembers class com.sudokubeaver.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.sudokubeaver.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
