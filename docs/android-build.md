# Build Orre Android

Use JDK **17**, Android SDK platform **36**, Build Tools **36.0.0**, NDK **28.2.13676358** (r28c), CMake **3.31.6** and Android Platform-Tools. Use the official Android SDK Manager where available. On macOS, reuse Homebrew's JDK 17 or another JDK 17 installation. AGP **9.5.1** and Gradle **9.9.1** are pinned. The wrapper verifies the Gradle distribution checksum. [Android Gradle plugin compatibility](https://developer.android.com/build/releases/agp-9-5-0-release-notes).

```sh
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
export ANDROID_HOME="$HOME/Library/Android/sdk"
# For a Homebrew JDK that is absent from java_home:
# export JAVA_HOME="$(brew --prefix openjdk@17)/libexec/openjdk.jdk/Contents/Home"
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$ANDROID_HOME" \
  'platform-tools' 'platforms;android-36' 'build-tools;36.0.0' \
  'ndk;28.2.13676358' 'cmake;3.31.6'
cd android
./gradlew :app:assembleDebug :app:lintDebug
```

The app ID is `dev.appleforever11.orre.androidport`. The initial floor is API **28** for the ARM64 diagnostic app. The eventual engine may need a different floor. Compile and target API are **36**. Verify the Thor's actual API via ADB before selecting a final game-engine floor. Android debug signing uses the local Gradle debug key. Package files, keystores, SDK paths and Gradle/CMake output are ignored.

The APK is `android/app/build/outputs/apk/debug/app-debug.apk` from the repository root. To inspect it from the Android project directory:

```sh
apk=app/build/outputs/apk/debug/app-debug.apk
tools="$ANDROID_HOME/build-tools/36.0.0"
"$tools/apksigner" verify --print-certs "$apk"
"$tools/zipalign" -c -P 16 -v 4 "$apk"
"$tools/aapt" dump badging "$apk"
shasum -a 256 "$apk"
```

NDK r28 aligns ELF LOAD segments for 16 KiB pages and modern AGP aligns uncompressed native library entries. Check both after adding SDL or engine libraries. [Android 16 KiB page-size guidance](https://developer.android.com/guide/practices/page-sizes).

Run the disc-header checks from the repository root. They use synthetic headers and no game files.

```sh
classes="$(mktemp -d)"
"$JAVA_HOME/bin/javac" -d "$classes" \
  android/app/src/main/java/dev/appleforever11/orre/androidport/DiscHeader.java \
  android/tests/DiscHeaderCheck.java
"$JAVA_HOME/bin/java" -cp "$classes" dev.appleforever11.orre.androidport.DiscHeaderCheck
```

Run the baseline desktop launcher tests using Node >=22.12.0 with `ELECTRON_SKIP_BINARY_DOWNLOAD=1 npm ci --ignore-scripts` and `npm test`. Optional read-only disc checks accept `COLO_TEST_DISC` and `XD_TEST_DISC` from your shell. Keep private paths and disc-enabled logs local.
