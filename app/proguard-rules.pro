-keepattributes *Annotation*
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <init>(...);
}
-keep,includedescriptorclasses class com.texcalculator.engine.** { *; }
-keep,includedescriptorclasses class com.texcalculator.app.data.local.** { *; }
