# ptsiboard — GitHub Actions Release APK & Firebase Guide

## 1. Required GitHub Actions Secrets
Open **GitHub Repository → Settings → Secrets and variables → Actions → New repository secret** and add:

1. `KEYSTORE_BASE64` — Paste the full base64 string for `my-upload-key.jks`
2. `STORE_PASSWORD` — Keystore password
3. `KEY_PASSWORD` — Upload key password (`upload` alias)
4. `GOOGLE_SERVICES_JSON_BASE64` *(optional)* — Only needed if you remove `app/google-services.json` from git

> Keep these secrets strictly inside GitHub Secrets. Never commit `my-upload-key.jks` into your repository.

## 2. Automatic App Updates
Every push to `main` or `master`:
- Signs the Release APK with the **exact same upload key** (`alias = upload`)
- Auto-increments `versionCode` using `GITHUB_RUN_NUMBER + 10`
- Preserves `applicationId = com.aistudio.psiboard.vkxprm`
- Preserves your saved clips, shortcuts, dictionary, and settings via Room `MIGRATION_1_2`

So installing a newer APK always updates the existing ptsiboard app cleanly without uninstalling.

## 3. Manual Release Build Command
```bash
export KEYSTORE_PATH="$(pwd)/my-upload-key.jks"
export STORE_PASSWORD="YOUR_STORE_PASSWORD"
export KEY_PASSWORD="YOUR_KEY_PASSWORD"
./gradlew :app:assembleRelease -PversionCode=11 -PversionName=1.1.0 --no-daemon
```
APK output: `app/build/outputs/apk/release/app-release.apk`

## 4. Configuring Gemini API Key (Free Tier)
1. Get a free Gemini API key from **Google AI Studio** (`https://aistudio.google.com/apikey`).
2. Open **ptsiboard → Settings → PI · Gemini AI**.
3. Switch provider to **Custom API Key**.
4. Paste your key and tap **Save Key** (it is encrypted locally using Android Keystore AES/GCM).
5. Pick **`gemini-3.5-flash-lite`** (recommended free-tier ultra-fast model).
6. Tap **Test PI Connection** to verify live grammar correction.

> Inside AI Studio previews, **Built-in Gemini** (Firebase AI Logic) already works with zero API key needed. For your own signed GitHub APK, add the signed APK's SHA-1 & SHA-256 fingerprints to your Firebase project (`ptsiboard`) OR simply use your own Custom API Key in Settings.
