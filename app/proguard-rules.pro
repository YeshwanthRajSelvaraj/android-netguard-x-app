# Proguard rules for NetGuard-X
-keepattributes *Annotation*
-keepclassmembers class * {
    @androidx.room.* <methods>;
}
