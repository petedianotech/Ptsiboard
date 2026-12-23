# ptsiboard ProGuard / R8 rules

# Keep InputMethodService entry point
-keep class com.example.ime.PsiboardInputMethodService { *; }

# Keep Room entities & generated classes
-keep class com.example.data.** { *; }
-keep class * extends androidx.room.RoomDatabase

# Keep OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**

# Keep Firebase AI Logic & App Check
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
