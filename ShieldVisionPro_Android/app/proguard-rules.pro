# Retrofit
-keepattributes Signature
-keepattributes *Annotation*
-keep class retrofit2.** { *; }
-keepclassmembernames interface * {
    @retrofit2.http.* <methods>;
}

# Gson / data models
-keep class com.shieldvision.pro.data.model.** { *; }
-keepclassmembers class com.shieldvision.pro.data.model.** { *; }

# OkHttp SSE
-keep class okhttp3.internal.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
