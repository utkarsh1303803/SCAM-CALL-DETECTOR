# Add project-specific ProGuard rules here.

# Keep ML Kit classes
-keep class com.google.mlkit.** { *; }

# Keep Gemini SDK
-keep class com.google.ai.client.generativeai.** { *; }

# Keep Firebase
-keep class com.google.firebase.** { *; }

# Keep TarsosDSP
-keep class be.tarsos.dsp.** { *; }

# Keep data classes
-keep class com.kuldeep.aicallguardian.model.** { *; }

# Kotlin coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Prevent stripping of service/receiver components
-keep class com.kuldeep.aicallguardian.service.** { *; }
