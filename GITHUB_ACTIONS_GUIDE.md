# Building ptsiboard Release APK on GitHub Actions

## 1. Workflow Included
The workflow is ready at `.github/workflows/build-release-apk.yml`.

It automatically:
- Sets up JDK 17 and Gradle
- Runs `./gradlew :app:testDebugUnitTest`
- Builds a signed **Release APK** when signing secrets are set (or a Debug APK fallback if secrets are not added yet)
- Uploads the APK as a downloadable GitHub Actions artifact

## 2. Optional GitHub Repository Secrets (for Signed Release APK)
Go to **GitHub Repo → Settings → Secrets and variables → Actions** and add:

- `KEYSTORE_BASE64`: Base64 of your upload keystore (`base64 -w0 my-upload-key.jks`)
- `STORE_PASSWORD`: Your keystore password
- `KEY_PASSWORD`: Your `upload` key alias password
- `GOOGLE_SERVICES_JSON_BASE64` *(optional)*: Base64 of `app/google-services.json` if you keep it out of git

## 3. Manual Commands
```bash
# Make gradlew executable
chmod +x gradlew

# Run tests
./gradlew :app:testDebugUnitTest

# Build Release APK (signed with my-upload-key.jks)
export KEYSTORE_PATH="$(pwd)/my-upload-key.jks"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"
./gradlew :app:assembleRelease --no-daemon

# Output APK path:
# app/build/outputs/apk/release/app-release.apk
```
