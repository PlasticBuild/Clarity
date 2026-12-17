# Clarity
[Download the latest APK](https://github.com/PlasticBuild/Clarity/releases/latest) · Android 12+

**Installing 0.9** — The signing certificate changed. Uninstall Clarity 0.7.1 or earlier once before installing 0.9. Versions 0.8 and 0.8.1 can upgrade directly. Uninstalling clears app settings. Clarity Lab is separate. Disable its monitor if you keep it installed.

## Test the call EQ with Shizuku

Start Shizuku, open Clarity and tap **Connect Shizuku / scan call**. Allow access. During a connected call, tap the scan button again. Stay in Clarity and tap **Test call EQ** while the other person speaks. Listen for two brief dips without raising the volume. If audible, choose a preset or Custom and tap Apply. The ten controls map onto the available device EQ bands. Try again when switching outputs.

The optional Shizuku user service runs only the fixed read-only command `/system/bin/dumpsys -t 4 audio`. It checks playback metadata locally and returns a session number or status. It does not store the dump or capture audio. A unique active voice communication session is only a candidate. Android can reject EQ attachment, route calls around effects, or expose no session at all. If the scan finds no unique session, Clarity selects the original shared output. Background monitoring starts with shared EQ. Scan manually on each call to target a voice session. Without monitoring, keep the app visible.

## Sample player

Clarity 0.9 compares ten synchronized tracks. Tap **Play sample** outside calls to try Alien, which doubles the pitch of the RNNoise sample. Input and output meters show sample RMS before playback. During calls, sample selection is saved for later playback. Android restricts access to incoming cellular audio, so the app cannot show caller levels or pitch-shift a caller.

Live audio replaces the muffling test with selectable audio effects. Try Speech clarity at +2 dB first. Warm voice emphasizes lower frequencies. Loudness Enhancer raises the entire signal including noise. Adjust from +1 to +4 dB. The phone volume setting stays unchanged.

Enable Background calls and allow notifications to apply the selection throughout phone and voice-chat modes. Stop from the notification. Open Clarity after reboot, update or force-stop to resume a previously enabled monitor. Manual previews last 12 seconds without background call processing.

Android may accept a shared effect while bypassing it for calls. Effects can also change other media. This app cannot access the raw incoming cellular audio needed for neural denoising.

No microphone, contacts or call log access. Checks the PlasticBuild/Clarity public GitHub Releases API on launch, manually and approximately daily when online. Background alerts require notifications. Boot permission persists the scheduled check. Install updates manually from GitHub.

## Build
The build fetches Shizuku API 13.1.5 AARs from Maven Central using curl and verifies shizuku.sha256 before extracting with unzip. The MIT license is included in assets. Use Linux with Java 21, zip, Android API 35 platform in android-35/, Android build tools 35 in android-15/ and Eclipse ECJ 3.40.0 in ecj.jar. For official releases, set CLARITY_KEYSTORE and CLARITY_PASSWORD_FILE to private file paths outside the checkout and run bash build.sh. The alias is clarity. The build checks signing.sha256 before and after signing and stops if credentials are missing or the certificate differs. Never commit signing material. Independent builders can use their own PKCS12 key with alias clarity and replace signing.sha256 in their local checkout with their own certificate SHA-256 in lowercase hex.

## Releases
Increment versionCode and versionName. Publish a stable GitHub release tagged vX.Y or vX.Y.Z with the signed APK attached and mark it latest. Drafts and prereleases do not trigger alerts.

## Comparison audio
Source: [Open Speech Repository](https://www.voiptroubleshooter.com/open_speech/american/OSR_us_000_0010_8k.wav), American English Harvard sentences. [Usage terms](https://www.voiptroubleshooter.com/open_speech/about.html). The sample simulates a poor call with a 320–2300 Hz speech band and added hiss. Run python samples.py with the dependencies listed in the script to regenerate the two mono 8 kHz PCM tracks. Each processor receives the same noisy source. The outputs are time-aligned by cross-correlation and matched for active speech RMS. Playback crossfades over 20 ms. These are offline examples, not live call filters.

## RNNoise comparison
Original uses the bundled RNNoise output. Clear and Balanced are calculated on the device when playback starts. Both emphasize the surviving 1.25–2.45 kHz speech band and ease off in quiet gaps. Balanced adds gentle gain for softer syllables. These profiles use local signal processing, with no model download or audio upload. They do not run on live calls. The sample has limited bandwidth, so lost frequencies cannot be recovered by this filter.

To test with a JDK from the repository root, run `javac -d tests Voice.java VoiceTest.java && java -ea -cp tests com.plasticbuild.clarityprobe.VoiceTest`. This checks peak levels, duration, silence and RMS matching and renders clear.pcm and balanced.pcm for comparison.

## Call diagnostics
Enable Background calls once. During an ordinary call tap Test call EQ while the other person speaks. Listen for two one-second volume dips, keeping phone volume fixed. This manual test affects shared audio and may also affect other media. If speech changes, the EQ reaches that route. If Android accepts the effect but the voice stays identical, the route may bypass the shared EQ. A rejection means the test could not apply the effect. The app saves the last detected mode, reported output and effect status locally without caller details. Redirected modes are recognized and the monitor retries after rejection or an output change. A successful request does not prove call processing.

## Reproduce the 0.7 samples

The APK includes rendered outputs so the comparison works offline without loading neural models. The 16 kHz player interpolates the older 8 kHz tracks and matches active speech RMS across all options. Restoration is a second pass on DPDFNet8 that emphasizes speech detail and synthesizes upper harmonics. This experiment can add artifacts. It does not recover the actual missing sound.

To regenerate the five new tracks from assets/noisy.pcm, install NumPy, SciPy and sherpa-onnx 2.0.4 on Linux x86-64. Put dpdfnet2.onnx, dpdfnet8.onnx and gtcrn_simple.onnx from the [sherpa-onnx speech enhancement release](https://github.com/k2-fsa/sherpa-onnx/releases/tag/speech-enhancement-models) under models/. Put the executable [DeepFilterNet v0.5.6 Linux x86-64 musl binary](https://github.com/Rikorose/DeepFilterNet/releases/tag/v0.5.6) at models/deep-filter. Check hashes with sha256sum -c models.sha256. Run python render07.py. DPDFNet and GTCRN receive 16 kHz resampled audio. DeepFilterNet3 receives 48 kHz and its output is resampled to 16 kHz. No model weights are redistributed.

Run the player test against the built APK with a JDK.

```sh
javac -d tests Voice.java Comparison.java ComparisonTest.java
java -ea -cp tests com.plasticbuild.clarityprobe.ComparisonTest Clarity-0.9.apk
```
