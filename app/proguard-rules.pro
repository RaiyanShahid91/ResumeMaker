# Improve obfuscation by merging package namespaces
-flattenpackagehierarchy

# Strip source file names from stack traces in release builds
-renamesourcefileattribute SourceFile
-keepattributes SourceFile,LineNumberTable

# Room — keep entity and DAO class members so the generated code works
-keep class * extends androidx.room.RoomDatabase
-keepclassmembers @androidx.room.Entity class * { *; }
-keepclassmembers @androidx.room.Dao interface * { *; }

# Hilt / Dagger generated code
-keep class dagger.hilt.** { *; }
-keep @dagger.hilt.android.HiltAndroidApp class * { *; }

# Hilt 2.51 builds a map keyed by each @HiltViewModel's class-name string (LazyClassKeyProvider).
# R8 was renaming/merging ViewModel classes so two keys collapsed to the same obfuscated name,
# crashing ImmutableMap.Builder ("Multiple entries with same key: H3.e=true and H3.e=true") the
# first time any screen created a ViewModel. Keep their names so every key stays unique.
-keepnames @dagger.hilt.android.lifecycle.HiltViewModel class * extends androidx.lifecycle.ViewModel
-keep class **_HiltModules* { *; }
-keep class dagger.hilt.android.internal.lifecycle.HiltViewModelMap* { *; }
-keepclassmembers class dagger.hilt.android.internal.lifecycle.**LazyClassKeyProvider* { *; }
-keep class * extends androidx.lifecycle.ViewModel { <init>(...); }

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**

# AdMob SDK references LoudnessCodecController which was added in API 35 (compileSdk is 34)
-dontwarn android.media.LoudnessCodecController
-dontwarn android.media.LoudnessCodecController$OnLoudnessCodecUpdateListener

# Kotlin coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
