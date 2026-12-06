# Android port status

Updated December 6, 2026.

- Fork: [appleforever11/orre-launcher](https://github.com/appleforever11/orre-launcher)
- Branch: [android/arm64-port](https://github.com/appleforever11/orre-launcher/tree/android/arm64-port)
- Baseline: [v0.6.1](https://github.com/chasem-dev/orre-launcher/releases/tag/v0.6.1), `4cf270c913e1795edd6010748fb404f8d05d9710`. It was the latest stable release.
- APK: `android/app/build/outputs/apk/debug/app-debug.apk`, ARM64, app ID `dev.appleforever11.orre.androidport`. SHA-256 for the tested local copy: `b1a2a820bb7be5abac1668038f6ae54c572435dec1fc467807cf02b738bb4d8e`. Local debug signing and build paths can change the checksum on another build. The APK is kept locally.
- Docs: [Source audit](docs/android-port-audit.md), [Build](docs/android-build.md), [Test plan](docs/android-test-plan.md).

## Verified results

| Area | Command or test | Observed result |
| --- | --- | --- |
| Android compile and lint | `cd android && ./gradlew --console=plain :app:assembleDebug :app:lintDebug` | Build succeeded. Lint passed with warnings for SDK/tool updates, the intentional ARM64-only build, app backup settings and the development icon. |
| APK inspection | `apksigner verify`, `zipalign -c -P 16 4`, `aapt dump badging`, `aapt dump permissions` and NDK `llvm-readelf -lW` | Valid debug signature, APK alignment passed, both native ELF LOAD segments aligned to `0x4000`, API 28 minimum, API 36 target, one ARM64 library and no requested permissions. The APK has no imported files or engine assets. |
| Android runtime | `adb -s emulator-5580 install -r android/app/build/outputs/apk/debug/app-debug.apk`, then `adb -s emulator-5580 shell am start -W -n dev.appleforever11.orre.androidport/.MainActivity` and `adb -s emulator-5580 logcat -d -s OrreAndroid:I AndroidRuntime:E` | The final APK installed on an ARM64 Android 16/API 36 emulator. The Activity opened and JNI logged a 4096-byte runtime page size. The 16 KiB checks above are static. |
| SAF and launcher | Emulator Files picker and relaunch, plus host [disc header checks](docs/android-build.md) | A sparse synthetic Colosseum header fixture imported and survived relaunch. Selecting it for XD showed the expected error. Forgetting the selection left the fixture in storage. The settings dialog opened and accepted the app-local keep-awake option. Nine synthetic header cases passed on the host. |
| Baseline desktop tests | `ELECTRON_SKIP_BINARY_DOWNLOAD=1 npm ci --ignore-scripts --no-audit --no-fund`, then `npm test` (Node 26.14.0) | 971 passed, 24 skipped, zero failures. |
| Disc-enabled desktop tests | `COLO_TEST_DISC="$COLO_ISO" XD_TEST_DISC="$XD_ISO" npm test` | 984 passed, 10 skipped, one failure. XD's Jukebox test expected `Title screen` in the disc's track catalog. `XD_TEST_DISC="$XD_ISO" node --test --test-name-pattern Jukebox test/xd-disc.test.js` reproduced the same assertion on an untouched checkout of v0.6.1. |
| Mac install | Verified the GitHub asset digest for the v0.6.1 universal ZIP. Checked the installed app's strict signature, matching ARM64 CodeDirectory hash and byte-identical `app.asar`. | Installed launcher remained at 0.6.1. The ZIP's extracted reference bundle had a strict verification metadata error. It was used for comparison only. |
| Mac game updates | Built both upstream pins with the launcher checkout and build helpers in isolation. Launched each through the installed launcher with `--play=colosseum` or `--play=xd`, using copied saves via `XDG_DATA_HOME` and `COLO_EXIT_AT=960`. | Colosseum moved from `2026.11.18.1` to `2026.11.25.2`, XD from `2026.11.18.xd1` to `2026.11.25.xd2`. Both old builds were commit `c56c1a2a8d31a7a916515f3d67d1b2479f2aead0`; both new builds are `8e2c11e1cfd86ba7ccf0b26bc30808ed4449b316`. Both displayed a Metal window and reached the configured clean exit. The live save files matched their backup hashes after the tests. |
| AYN Thor | `adb devices -l` before emulator startup | No physical device reachable. Thor installation, API/GPU/display inventory and hardware gameplay tests are pending. |

## Decisions and recovery

- Keep decomp and game revisions pinned. Proceed with Colosseum first after the Android ABI milestones, then validate XD separately. Start with a Java launcher and diagnostic JNI library. Select API 28 as the proof-of-concept floor and API 36 as the tested target; revisit on hardware and after choosing engine dependencies.
- Reused the host's JDK 17, Gradle cache and adb 37.0.1. Installed official, checksum-verified SDK, NDK r28c and CMake 3.31.6 packages for the APK. The first external-volume transfer was interrupted and the NDK transfer completed on the internal drive. Homebrew CMake and Ninja were already present; this build used the SDK CMake and its Ninja.
- The external Mac backup was interrupted. An internal APFS copy was verified by SHA-256 before updating. It contains the launcher, application data, mods, both original imports, card files and existing save backups. The original disc paths later returned empty reads. The updated installation uses copies from that verified backup after rechecking their hashes and disc headers. The previous builds and original disc paths are retained, and the launcher points to the previous builds for rollback. No save migration was performed.
- The first clone under Documents experienced stalled reads on files marked dataless. Work and publishing continued from a separate clone outside that tree.
- The next implementation milestone is a synthetic Android guest-ABI test harness for calls, endian accesses, pointers, aliases and threads. The game port's ARM64 pipeline currently targets Apple conventions. Confirm license coverage for changes to the shared port and renderer before publishing them. Follow with SDL/Vulkan surface bring-up and disc-backed Colosseum boot. Android gameplay, audio, controller support, save round trips and dual displays remain pending.
