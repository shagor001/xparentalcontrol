# Keep all Firestore POJO / Kotlin data models used with .toObject() and .set()
-keepclassmembers class com.example.x_parentalcontrol.core.model.** { *; }
-keep class com.example.x_parentalcontrol.core.model.** { *; }

# Keep Kotlin reflection metadata & generic signatures needed by Firestore serialization
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations
-keep class kotlin.Metadata { *; }
