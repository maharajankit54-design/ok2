# =========================================================================
# R8 FULL MODE PROGUARD RULES — VEDIC PANCHANG ANDROID (API 24-36)
# =========================================================================

# 1. kotlinx.serialization (JSON Backup & Restore payload + Room entities)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.vedicpanchang.core.data.backup.**$$serializer { *; }
-keep,includedescriptorclasses class com.vedicpanchang.core.data.db.**$$serializer { *; }
-keepclassmembers class com.vedicpanchang.core.data.backup.** {
    *** Companion;
}
-keepclassmembers class com.vedicpanchang.core.data.db.** {
    *** Companion;
}
-keepclasseswithmembers class com.vedicpanchang.core.data.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.vedicpanchang.core.data.db.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# 2. Room Database, Entities, DAOs & Generated _Impl classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.vedicpanchang.core.data.db.** { *; }
-keep class com.vedicpanchang.core.data.city.** { *; }

# 3. Pure-Kotlin Astrology Engine & Optional cosinekitty/astronomy
-keep class com.vedicpanchang.core.astrology.** { *; }
-keep class io.github.cosinekitty.astronomy.** { *; }

# 4. WorkManager & ProfileInstaller
-keep class com.vedicpanchang.feature.more.VedicReminderWorker { *; }
-keep class androidx.profileinstaller.** { *; }

# 5. Preserve Kotlin Metadata & Compose stability
-keepattributes Signature, EnclosingMethod, SourceFile, LineNumberTable
-dontwarn java.lang.invoke.StringConcatFactory
