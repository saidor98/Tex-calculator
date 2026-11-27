# Build & Release Guide — TEX Calculator

## Prerequisites

- **JDK**: Java 17 (`Microsoft OpenJDK 17` or `Eclipse Temurin 17`)
- **Android SDK**:
  - `compileSdk = 35` (`platforms;android-35`)
  - `build-tools;35.0.0`
  - `platform-tools` (`adb`)
- Configure `local.properties` with your SDK path:
  ```properties
  sdk.dir=D\:\\Android\\Sdk
  ```

## Local Commands

```bash
# Run pure JVM tax-engine tests
./gradlew :tax-engine:test

# Run Android Robolectric + Compose UI + Room + Exporter tests
./gradlew :app:testDebugUnitTest

# Run Android Lint
./gradlew :app:lintDebug

# Build Debug APK
./gradlew :app:assembleDebug
```

Debug APK output path:
`app/build/outputs/apk/debug/app-debug.apk`

Install on a connected Android device/emulator:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Release Signing (GitHub Actions)

The release workflow (`.github/workflows/android-release.yml`) triggers on tags matching `v*` (e.g. `v1.0.0`).
To produce a signed Release APK (`app/build/outputs/apk/release/app-release.apk`), configure these repository secrets in GitHub:

1. `ANDROID_KEYSTORE_BASE64`: Base64-encoded `.jks` / `.keystore` file (`base64 -w 0 release.keystore`)
2. `ANDROID_KEYSTORE_PASSWORD`: Keystore store password
3. `ANDROID_KEY_ALIAS`: Signing key alias
4. `ANDROID_KEY_PASSWORD`: Signing key password

Never commit keystores or passwords to the repository.
