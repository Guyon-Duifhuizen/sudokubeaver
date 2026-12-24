# Keep kotlinx.serialization serializers and @Serializable domain models/enums
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.sudokubeaver.domain.model.** { *; }
-keepclassmembers enum com.sudokubeaver.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
