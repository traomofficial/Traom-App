# TRAOM Release R8 / ProGuard Rules

# Preserve line numbers for readable crash stack traces
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,*Annotation*,EnclosingMethod,InnerClasses

# Keep Firestore & Firebase model data classes and @Keep / @IgnoreExtraProperties entities
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers @androidx.annotation.Keep class * { *; }
-keep class com.example.data.model.** { *; }
-keepclassmembers class com.example.data.model.** { *; }

# Keep Firebase Firestore, Auth, Messaging, Storage, App Check, and AI Logic reflection targets
-keepattributes *Annotation*
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
}

# Keep Kotlin Metadata & Coroutines safe under R8
-keep class kotlin.Metadata { *; }
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Keep Credential Manager / Google ID classes
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Keep CameraX & ML Kit Barcode Scanning
-keep class androidx.camera.** { *; }
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.zxing.**

# Fix R8 Full Mode stripping RoomDatabase_Impl no-arg constructor (prevents WorkManagerInitializer cold-start crash)
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class androidx.work.WorkerParameters { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * implements androidx.startup.Initializer {
    <init>();
    public java.lang.Object create(android.content.Context);
    public java.util.List dependencies();
}
-keep class * implements androidx.versionedparcelable.VersionedParcelable {
    <init>();
}
-keep class com.example.notifications.** { *; }

# Fix R8 Full Mode stripping Ktor ServiceLoader engine container (used by Firebase AI Logic / Gemini)
-keep class io.ktor.client.engine.** implements io.ktor.client.HttpClientEngineContainer { *; }

# Keep Firebase App Check & reCAPTCHA Enterprise providers/registrars intact in release builds
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.android.recaptcha.** { *; }
-dontwarn com.google.android.recaptcha.**

# Strip verbose debug logs in release builds while preserving warnings/errors
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
