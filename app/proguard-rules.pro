# Add project specific ProGuard rules here.
-keepattributes *Annotation*
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class com.group5.konek.domain.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
