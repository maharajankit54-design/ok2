# वैदिक पंचांग, राधा नाम जप व ऑफ़लाइन कुंडली (Android Kotlin + Jetpack Compose)

100% Offline-First, Zero-Login, Zero-Ads, Play-Store-2026 & DPDP-Compliant Android application (`minSdk = 24`, `targetSdk = 36`, `compileSdk = 36`).

## 1-Minute White-Label Rebranding Guide (Rename App & Swap Logo)

Open **`core/config/src/main/java/com/vedicpanchang/core/config/AppBrandConfig.kt`** and edit these **3 lines**:

```kotlin
const val APP_DISPLAY_NAME: String = "वैदिक पंचांग व साधना"   // Line 1: In-app name
const val BRAND_NAME: String = "BRAND_NAME_TBD"                // Line 2: PDF header & Share Card watermark
const val EXPERT_NAME: String = "पं. अंकित शर्मा"              // Line 3: Astrologer name
```

Also update:
- `WHATSAPP_NUMBER` & `WHATSAPP_DIGITS_ONLY` in `AppBrandConfig.kt`
- `app/src/main/res/values/brand_config.xml` (`<string name="app_name">...`) for the phone launcher icon label
- `app/src/main/res/drawable/ic_brand_logo.xml` — replace with your final VectorDrawable SVG logo.

Every screen, 5-page Royal A4 PDF footer, Share Card watermark, and Consultation page updates automatically.

## Build & Run in Android Studio / Terminal

1. Unzip `vedic-panchang-android-project.zip` and open the folder in **Android Studio Ladybug / Meerkat (2024.3+)** with JDK 17 and Android SDK 36 installed.
2. Let Gradle sync download dependencies from Google Maven / Maven Central.
3. Run the 50-date × 5-city Astrology Engine JUnit test suite:
   ```bash
   ./gradlew :core:astrology:test
   ```
4. Build the installable Debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
   Output APK path: **`app/build/outputs/apk/debug/app-debug.apk`**
5. Build the R8-optimized Play Store Release AAB / APK:
   ```bash
   ./gradlew bundleRelease
   ./gradlew assembleRelease
   ```
   Output paths:
   - `app/build/outputs/bundle/release/app-release.aab`
   - `app/build/outputs/apk/release/app-release-unsigned.apk`
