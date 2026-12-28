# kotlinx.serialization: keep generated serializers for navigation routes and DTOs
-keepattributes *Annotation*, InnerClasses
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class pk.nivala.**$$serializer { *; }
-dontwarn org.slf4j.**

# ML Kit (text recognition) creates its component registrars by reflection from manifest meta-data.
# Without this, R8 removes their no-argument constructors and every label scan fails in release builds.
-keep class * implements com.google.firebase.components.ComponentRegistrar { public <init>(); }
-keep class com.google.mlkit.** implements com.google.firebase.components.ComponentRegistrar { *; }
-keepnames class com.google.mlkit.**
