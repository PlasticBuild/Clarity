# Clarity
Experimental Android 12+ shared equalizer probe. Play music, press B and compare with A. Repeat on calls. Android may accept the effect without changing call audio. This version intentionally muffles sound for 12 seconds to test compatibility. It does not remove noise.

Enable Background call tests and allow notifications. Android phone and communication modes trigger the test, including outgoing calls and some voice apps. Stop from the notification. Re-enable after reboot or force-stop. The shared effect can affect other media. Keep volume steady.

No microphone, contacts or call log access. Checks the PlasticBuild/Clarity public GitHub Releases API on launch, manually and approximately daily when online. Background alerts require notifications. Boot permission persists the scheduled check. Install updates manually from GitHub.

## Build
Use Linux with Java 21, zip, Android API 35 platform in android-35/, Android build tools 35 in android-15/ and Eclipse ECJ 3.40.0 in ecj.jar. Set PASS to a private signing password and run bash build.sh in a clean checkout. A new key.p12 is generated if missing. Keep it private. Only builds signed with the original key can update an existing install.

## Releases
Increment versionCode and versionName and update the build output filename. Publish a stable GitHub release tagged vX.Y or vX.Y.Z with the signed APK attached and mark it latest. Drafts and prereleases do not trigger alerts.
