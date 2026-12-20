# Keep kotlinx.serialization models and generated serializers in :domain
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class app.teil.domain.**$$serializer { *; }
-keepclassmembers class app.teil.domain.** {
    *** Companion;
}
-keepclasseswithmembers class app.teil.domain.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep enum app.teil.domain.** { *; }

# Keep Glance widget receivers and ActionCallback implementations (instantiated reflectively)
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}

# Keep Room / WorkManager database implementations pulled in transitively by Glance (R8 full mode)
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class * extends androidx.work.impl.WorkDatabase { *; }
-keep class androidx.work.** { *; }
