# ==============================================================================
# PROGUARD / R8 RULES - NODES APP
# ==============================================================================

# --- Trazabilidad y Stack Traces ---
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# --- Reflexión, Genéricos y Anotaciones ---
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes EnclosingMethod
-keepattributes InnerClasses

# --- DTOs de Firestore ---
-keep class com.maxigimenez.nodes.data.remote.dto.** { *; }
-keepclassmembers class com.maxigimenez.nodes.data.remote.dto.** {
    public <init>();
    public <fields>;
    public <methods>;
}

-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <methods>;
    @com.google.firebase.firestore.PropertyName <fields>;
}

# --- Kotlinx Serialization (Rutas Type-Safe de Navigation Compose) ---
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.maxigimenez.nodes.core.navigation.**$$serializer { *; }
-keepclassmembers class com.maxigimenez.nodes.core.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class com.maxigimenez.nodes.core.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# --- ViewModels y Lifecycle ---
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

# --- Corrutinas ---
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}

# --- Coil ---
-keep class coil.** { *; }
-dontwarn coil.**
-dontwarn okio.**

# --- Anotación @Keep ---
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
