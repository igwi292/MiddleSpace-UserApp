# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt

-keep,includedescriptorclasses class com.middlespace.admin.**$$serializer { *; }
-keepclassmembers class com.middlespace.admin.** {
    *** Companion;
}
-keepclasseswithmembers class com.middlespace.admin.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Retrofit / OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
