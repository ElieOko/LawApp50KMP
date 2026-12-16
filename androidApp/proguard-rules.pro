# Keep app types so Compose screens, serializers and expect/actual stay intact
# while R8 still strips unused library code (icons, Ktor extras, Media3, Coil).
-keep class emy.partners.lawapp.** { *; }

-keepattributes RuntimeVisibleAnnotations, AnnotationDefault, InnerClasses, EnclosingMethod, Signature

-dontwarn org.slf4j.**
-dontwarn javax.annotation.**
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn io.ktor.**
-dontwarn coil3.**
-dontwarn androidx.media3.**
