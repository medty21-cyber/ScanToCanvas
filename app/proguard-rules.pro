-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod
-keep class com.scantocanvas.app.data.remote.dto.** { *; }
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-dontwarn com.google.mlkit.**
