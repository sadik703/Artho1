# Keep line numbers for crash stack traces while obfuscating source names
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep @Keep-annotated classes and members (e.g., Firestore document models)
-keep @androidx.annotation.Keep class * { *; }
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <methods>;
}
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <fields>;
}

# Preserve Firestore document models explicitly for reflection deserialization
-keep class com.example.data.remote.*Doc { *; }

# Keep Room entities/attributes intact
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keep class * extends androidx.room.RoomDatabase { *; }
