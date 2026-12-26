# Facebook URL Cleaner

**Smart Redirect to Direct Link Converter** — an offline-first Android application built with Kotlin, Jetpack Compose, Material 3, Room Database, and DataStore Preferences.

Developer / Copyright: **© 2026 Bikash Ahammed**

---

## Key Features

- **Facebook Redirect Extraction**: Automatically unwraps Facebook login redirects (`facebook.com/login/?next=...`), double-encoded URLs, link shims (`l.facebook.com`), mobile links (`m.facebook.com`), and tracking parameters (`fbclid`, `utm_*`, `mibextid`, `ref`, etc.).
- **Safe Domain Validation**: Preserves exact page usernames and profile IDs while rejecting unsafe schemes and non-Facebook external destinations.
- **Bulk URL Processing**: Handles thousands of URLs smoothly in the background with live progress percentage, Pause/Resume/Cancel, duplicate removal, TXT/CSV import, and Excel-compatible UTF-8 BOM CSV export (All / Success / Failed).
- **Local History & Statistics**: Stores sessions locally in Room Database with range filters (`All`, `Today`, `This Week`, `This Month`), session restore, animated success-rate gauge, and 7-day activity chart.
- **Dark Cosmic Neon UI**: 5 themes (`Cosmic Theme`, `Purple Galaxy`, `Blue Nebula`, `Cyan Neon`, `AMOLED Black`), selectable wallpapers, opacity/glow sliders, animation toggle, and customizable result display columns.
- **100% Offline & Private**: No mandatory login, no API key required, no hidden tracking.

### Conversion Examples

| Input | Clean Facebook URL |
| :--- | :--- |
| `https://www.facebook.com/login/?next=https%3A%2F%2Fwww.facebook.com%2FOlivasroofingandsolar%2F` | `https://www.facebook.com/Olivasroofingandsolar` |
| `https://www.facebook.com/login/?next=https%3A%2F%2Fwww.facebook.com%2Fpremiererebuildersinc%2F` | `https://www.facebook.com/premiererebuildersinc` |

---

## GitHub Actions (Automatic APK Build)

This repository includes `.github/workflows/android-build.yml`, which automatically runs on every push to `main`/`master` (or manually via the **Actions** tab → **Run workflow**).

1. Push this project to your GitHub repository.
2. Open the **Actions** tab in GitHub.
3. Wait for **Android Build & APK** to finish.
4. Scroll to **Artifacts** and download **`facebook-url-cleaner-debug-apk`**.

### Optional: Signed Release APK on GitHub

To automatically produce a signed release APK (`app-release.apk`), add these three secrets under **GitHub Repository → Settings → Secrets and variables → Actions**:

| Secret Name | Value |
| :--- | :--- |
| `KEYSTORE_BASE64` | Base64 string of your upload keystore (`.jks`, key alias `upload`) |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password |

Generate the Base64 string locally:
```bash
base64 -w 0 my-upload-key.jks
```

---

## Build Locally (Android Studio / Command Line)

### Prerequisites
- **JDK 21**
- **Android SDK** (compileSdk 37, minSdk 24)
- **Android Studio** (recent version with Kotlin & Compose support)

### Debug Keystore Setup (First Time)
If `debug.keystore` is not present in the project root, create one (or decode `debug.keystore.base64`):
```bash
base64 -d debug.keystore.base64 > debug.keystore
```
Or generate a new debug keystore:
```bash
keytool -genkeypair -v -keystore debug.keystore \
  -storepass android -alias androiddebugkey -keypass android \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"
```

### Gradle Commands
```bash
chmod +x gradlew

# Run unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Build Debug APK
./gradlew :app:assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk

# Build Signed Release APK (with keystore configured)
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
./gradlew :app:assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk
```

---

## বাংলায় দ্রুত গাইড (Quick Start)

1. নিচের **GitHub** বাটনে ক্লিক করে প্রজেক্টটি আপনার GitHub অ্যাকাউন্টে push করুন।
2. GitHub রিপোজিটরির **Actions** ট্যাবে যান — সেখানে **Android Build & APK** অটোমেটিক রান হবে।
3. বিল্ড শেষ হলে **Artifacts** সেকশন থেকে **`facebook-url-cleaner-debug-apk`** ডাউনলোড করে মোবাইলে ইনস্টল করুন।
4. Release APK সাইন করতে চাইলে **Settings → Secrets and variables → Actions**-এ `KEYSTORE_BASE64`, `STORE_PASSWORD`, এবং `KEY_PASSWORD` যোগ করে আবার workflow রান করুন।
