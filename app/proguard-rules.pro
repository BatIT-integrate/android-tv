-keep class app.universalmedia.androidtv.model.** { *; }
-keep class app.universalmedia.androidtv.data.TelemetryEvent { *; }

# kotlinx.serialization generates serializers referenced reflectively by plugin output.
-keepclassmembers class **$$serializer { *; }
-keepclassmembers class **$Companion { *; }
