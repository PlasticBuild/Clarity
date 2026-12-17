# Clarity
[Download the latest APK](https://github.com/PlasticBuild/Clarity/releases/latest) · Android 12+

Clarity 0.3 replaces the muffling test with selectable audio effects. Try Speech clarity at +2 dB first. Warm voice emphasizes lower frequencies. Loudness Enhancer raises the entire signal including noise. Adjust from +1 to +4 dB. The phone volume setting stays unchanged.

Enable Background calls and allow notifications to apply the selection throughout phone and voice-chat modes. Stop from the notification. Re-enable after reboot, update or force-stop. Manual previews last 12 seconds without background call processing.

Android may accept a shared effect while bypassing it for calls. Effects can also change other media. This app cannot access the raw incoming cellular audio needed for neural denoising.

No microphone, contacts or call log access. Checks the PlasticBuild/Clarity public GitHub Releases API on launch, manually and approximately daily when online. Background alerts require notifications. Boot permission persists the scheduled check. Install updates manually from GitHub.

## Build
Use Linux with Java 21, zip, Android API 35 platform in android-35/, Android build tools 35 in android-15/ and Eclipse ECJ 3.40.0 in ecj.jar. Set PASS to a private signing password and run bash build.sh in a clean checkout. A new key.p12 is generated if missing. Keep it private. Only builds signed with the original key can update an existing install.

## Releases
Increment versionCode and versionName and update the build output filename. Publish a stable GitHub release tagged vX.Y or vX.Y.Z with the signed APK attached and mark it latest. Drafts and prereleases do not trigger alerts.
