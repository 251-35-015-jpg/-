# বন্ধুমেলা (Bondhumela) — Android Packaging & AdMob Integration Guide

## 1. Architecture Note (Native Android vs. Web/Capacitor)
This project is built as a **100% Native Android application** using **Kotlin, Jetpack Compose, Material Design 3, Navigation Compose, Credential Manager, and native Firebase Android SDKs** (`com.google.firebase:firebase-auth`, `firebase-firestore`). Because it already targets the Android runtime natively (`compileSdk 36`, `minSdk 24`, `targetSdk 36`), **Capacitor wrapping is unnecessary**—you get direct hardware CameraX/Photo Picker integration, bundled `Noto Sans Bengali` typography, adaptive launcher icons, and native performance out of the box.

---

## 2. Building Debug & Release APK / AAB

### Prerequisites
- Android Studio Ladybug / Narwhal or newer with JDK 17+ (or the project Gradle toolchain).
- Valid `app/google-services.json` matching `applicationId = "com.aistudio.bondhumela.k7m2px"`.
- Upload keystore (never commit `.jks` files or passwords to Git).

### Generate an Upload Keystore (First-Time Release Setup)
```bash
keytool -genkey -v -keystore my-upload-key.jks -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

### Build Signed Android App Bundle (`.aab`) for Google Play
Set signing environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and run:
```bash
gradle :app:bundleRelease
```
Output location:
`app/build/outputs/bundle/release/app-release.aab`

### Build Debug / Release APK for Direct Testing
```bash
gradle :app:assembleDebug
# or with release signing env vars:
gradle :app:assembleRelease
```

### Play App Signing SHA-1 / SHA-256 Fingerprint Check
When enabling **Play App Signing** in Google Play Console, copy the **App signing key certificate SHA-1 & SHA-256** from *Play Console -> Setup -> App signing* and register both fingerprints in *Firebase Console -> Project Settings -> Your Android App* so Google Sign-In continues working on Play Store builds.

---

## 3. Google AdMob Monetization Integration

Currently, `HomeFeedScreen` renders a transparent Bangla `"স্পনসরড বিজ্ঞাপন (AdMob)"` native-style slot (`SponsoredAdCard` in `BondhumelaComponents.kt`) every 5 posts using Google's official test identifiers documented in `com.example.data.ads.AdMobConfig`.

To activate live Google Mobile Ads SDK rendering for production:

1. **Add Google Mobile Ads SDK** in `gradle/libs.versions.toml` and `app/build.gradle.kts`:
   ```kotlin
   implementation("com.google.android.gms:play-services-ads:23.6.0")
   ```
2. **Add `APPLICATION_ID` Meta-Data** inside `<application>` in `app/src/main/AndroidManifest.xml` (use your real AdMob App ID from AdMob Console before release; Google's test App ID is `ca-app-pub-3940256099942544~3347511713`):
   ```xml
   <meta-data
       android:name="com.google.android.gms.ads.APPLICATION_ID"
       android:value="ca-app-pub-xxxxxxxxxxxxxxxx~yyyyyyyyyy" />
   ```
3. **Initialize SDK at Startup** in `MainActivity.onCreate()`:
   ```kotlin
   MobileAds.initialize(this) {}
   ```
4. **Replace `SponsoredAdCard` body** with an `AndroidView` hosting an `AdView(context)` configured with `AdSize.MEDIUM_RECTANGLE` or `AdSize.BANNER` and your live AdMob Banner/Native Unit ID.
5. **Declare Advertising ID Permission**: Note that `play-services-ads` merges `com.google.android.gms.permission.AD_ID` automatically—make sure your Google Play Console *App Content -> Advertising ID* and *Data Safety* forms reflect AdMob usage.
