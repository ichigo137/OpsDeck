# Keep kotlinx.serialization generated serializers for DTOs.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.opsdeck.data.remote.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
