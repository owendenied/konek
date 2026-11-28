# Add project specific ProGuard rules here.
-keepattributes *Annotation*
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class app.konek.domain.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
