# Keep Kotlin Serialization models used for JSON BackupPayload
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class com.nafiz.expensetracker.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.nafiz.expensetracker.domain.model.** { *; }
