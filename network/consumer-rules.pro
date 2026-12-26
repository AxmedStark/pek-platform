# ============================================================================
# :platform:network — consumer R8 rules
# ============================================================================

# --- Retrofit ----------------------------------------------------------------
-keepattributes Signature, Exceptions, *Annotation*

# Retrofit ships its own rules, but suspend functions rely on Continuation
# surviving with its generic signature intact.
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class retrofit2.adapter.rxjava2.Result

-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**

# --- Gson --------------------------------------------------------------------
-dontwarn sun.misc.**
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
