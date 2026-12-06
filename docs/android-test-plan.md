# Android test plan

## Diagnostic APK on AYN Thor

Connect a trusted ADB session on USB or a private network. Replace `SERIAL` with the Thor shown in `adb devices -l`. Use the project debug APK and retain all existing emulator and game data. Run from the repository root.

```sh
adb devices -l
adb -s SERIAL shell getprop ro.product.cpu.abilist
adb -s SERIAL shell getprop ro.build.version.sdk
adb -s SERIAL shell getconf PAGE_SIZE
adb -s SERIAL shell dumpsys display
adb -s SERIAL shell dumpsys input
adb -s SERIAL shell pm list features | grep -E 'vulkan|opengles'
adb -s SERIAL shell cmd gpu vkjson
adb -s SERIAL install -r android/app/build/outputs/apk/debug/app-debug.apk
adb -s SERIAL shell am start -W -n dev.appleforever11.orre.androidport/.MainActivity
adb -s SERIAL logcat -d -s OrreAndroid:I AndroidRuntime:E
```

GPU shell commands may vary by build. Record any unsupported query. Native startup passes when the activity opens with `JNI ready | arm64-v8a | page size … bytes` and the same line appears in logcat.

1. Choose the user's own full-size North American revision-0 ISO/GCM in each slot. Cancel a picker, choose XD in the Colosseum slot, and try a compressed image. Confirm the error states and retention of a previously valid selection.
2. Try internal storage and removable storage. Relaunch and confirm both read grants survive. Remove a selection and verify the original file remains, then test a removed or unmounted document. The saved selection reflects the prior successful header check. It does not guarantee a document remains reachable.
3. Check rotation while the picker is open, home/resume, font scaling and navigation via the Thor controls. Verify the keep-screen-on setting affects only this Activity when enabled. The expected milestone is launcher and JNI startup plus local disc selection.

## Engine milestones

- Start Colosseum with original timing, SD assets and a new disposable card. Record render output, controller axes, dead zones, buttons, audio focus loss/recovery, frame timing, extended play and thermal throttling. Exercise a title boot, field movement, a battle, pause/resume and relaunch. Check rotated/recreated surfaces and screen-off/background behavior.
- Verify a game save and clean relaunch on a disposable card. Repeat using copies of the user's card directory and sidecars. Compare import/export payloads offline and load an exported copy on Mac. Keep original cards untouched. Repeat for XD after Colosseum reaches this baseline.
- After successful single-screen tests, inspect Android's display IDs, states and supported modes. Try gameplay on the upper display and controls/settings on the lower display using public APIs only. Verify switching or removing the secondary display leaves single-screen play available. Evaluate high frame rates only after a timed baseline, including battle and cutscene timing and XD frame-sensitive scripts.
