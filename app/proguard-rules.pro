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

# Native Image Decoder & SubsamplingScaleImageView
-keep class tachiyomi.decoder.** { *; }
-keep class com.davemorrissey.labs.subscaleview.** { *; }

# SQLite Bundled JNI
-keep class androidx.sqlite.driver.bundled.** { *; }

# Voyager Screens & Tabs (Java serialization / state restoration)
-keep class app.copymanga.client.ui.** implements cafe.adriel.voyager.core.screen.Screen { *; }
-keep class app.copymanga.client.ui.** implements cafe.adriel.voyager.navigator.tab.Tab { *; }

# Conscrypt
-dontwarn org.conscrypt.**
-keep class org.conscrypt.** { *; }

# OkHttp / Okio optional platform refs
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
