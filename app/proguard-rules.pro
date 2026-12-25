# CopyManga V2 ProGuard / R8 rules
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod

# Kotlinx Serialization
-keepattributes RuntimeVisibleAnnotations, AnnotationDefault
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class app.copymanga.core.network.dto.**$$serializer { *; }
-keepclassmembers class app.copymanga.core.network.dto.** {
    *** Companion;
}
-keepclasseswithmembers class app.copymanga.core.network.dto.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Conscrypt
-dontwarn org.conscrypt.**
-keep class org.conscrypt.** { *; }
