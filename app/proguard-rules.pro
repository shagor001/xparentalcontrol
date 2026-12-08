# Keep all Firestore POJO / Kotlin data models used with .toObject() and .set()
-keepclassmembers class com.example.x_parentalcontrol.core.model.** { *; }
-keep class com.example.x_parentalcontrol.core.model.** { *; }

# Keep Kotlin reflection metadata & generic signatures needed by Firestore serialization
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,*Annotation*
-keep class kotlin.Metadata { *; }

# Keep WorkManager implementation classes and constructors
# (Fixes NoSuchMethodException: androidx.work.impl.WorkDatabase_Impl.<init>)
-keep class androidx.work.** { *; }
-keep class androidx.work.impl.** { *; }
-keepclassmembers class androidx.work.impl.** {
    public <init>(...);
}
-dontwarn androidx.room.**

# Keep WorkManager worker classes
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Keep Camera2 & MediaRecorder for background capture
-keep class androidx.camera.core.** { *; }
-keep class androidx.camera.camera2.** { *; }
-keep class androidx.camera.lifecycle.** { *; }
