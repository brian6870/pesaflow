# PesaFlow ProGuard Rules

# Keep Room entities
-keep class com.pesaflow.data.models.** { *; }

# Keep Hilt
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }

# Gson
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.gson.** { *; }

# MPAndroidChart
-keep class com.github.mikephil.charting.** { *; }

# OpenCSV
-keep class com.opencsv.** { *; }
