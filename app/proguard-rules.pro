# kotlinx.serialization: keep generated serializers for navigation routes and DTOs
-keepattributes *Annotation*, InnerClasses
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class pk.nivala.**$$serializer { *; }
-dontwarn org.slf4j.**
