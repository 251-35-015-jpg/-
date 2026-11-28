# বন্ধুমেলা (Bondhumela) — Verified Testing & Build Report

This report records the build, security, Firestore rules, and JVM/Compose UI tests actually executed in this workspace.

## 1. Android Build & Compilation
- **Command / Tool**: `compile_applet` (Gradle Android build)
- **Result**: **PASS** (`Build succeeded - the applet is compiled`)
- **Configuration**: `applicationId = "com.aistudio.bondhumela.k7m2px"`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 24`.

## 2. JVM Unit Tests (`ExampleUnitTest.kt`)
- **Command**: `gradle :app:testDebugUnitTest`
- **Result**: **5 / 5 PASSED** (`failures="0" errors="0" skipped="0"`)
  1. `bangla digits conversion handles numbers properly` — PASS
  2. `post and user create maps never include DocumentId id field` — PASS
  3. `report reasons match firestore security rule list` — PASS
  4. `admob uses official Google test IDs only` — PASS
  5. `reaction enum wire parsing falls back safely` — PASS

## 3. Robolectric Compose UI Tests (`ExampleRobolectricTest.kt`, SDK 36)
- **Command**: `gradle :app:testDebugUnitTest`
- **Result**: **5 / 5 PASSED** (`failures="0" errors="0" skipped="0"`)
  1. `app resources contain Bondhumela Bangla branding and database id` — PASS
  2. `onboarding screen renders Bangla pages and next button` — PASS
  3. `auth screen renders Bangla login and registration tabs with Google Sign-In` — PASS
  4. `sponsored ad card clearly marks AdMob test placement` — PASS
  5. `report dialog renders all seven Bangla report reasons` — PASS

## 4. Firestore Security Rules Emulator Unit Tests (`firestore.test.js`)
- **Command**: `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`
- **Target**: Named Enterprise Database `ai-studio-android-cf71e693-629b-4ec7-b2bf-48a82555fc62`
- **Result**: **5 / 5 PASSED** (`pass 5, fail 0`)
  1. `Unauthenticated users cannot read or write any collection` — PASS
  2. `User profile creation, PII isolation, and shadow update prevention` — PASS
  3. `Posts, reactions, and comments lifecycle + query alignment` — PASS
  4. `Blocking prevents follow, reaction, comment, and notification from blocked user` — PASS
  5. `Admin RBAC, email spoofing protection, report terminal state lock, and audit logs` — PASS

## 5. Static Hygiene & Live Rules Deployment
- **Source Audit (`app/src/main/`)**: Verified `0` occurrences of `signInAnonymously`, `signInWithEmailAndPassword`, hardcoded `.apps.googleusercontent.com` client IDs, or parameterless `FirebaseFirestore.getInstance()` / `Firebase.firestore`.
- **Live Rules Deployment**: `firestore.rules` deployed via `DeployRules` RPC to project `ai-studio-applet-webapp-6377c`.
- **Emulator / Physical Device Note**: Live device/streaming-emulator interactive sign-in and end-to-end network sync should be manually verified by the user on the streaming emulator or physical Android device (since the build agent has no ADB/interactive emulator access).
