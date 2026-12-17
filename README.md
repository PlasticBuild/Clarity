# Clarity
[Download the latest APK](https://github.com/PlasticBuild/Clarity/releases/latest) · Android 12+

Clarity 0.6 includes a looping comparison. Tap Play sample and switch among the noisy reference, RNNoise, WebRTC and SpeexDSP. The selection only changes the demo. Playback stops when you leave the app.

Live audio replaces the muffling test with selectable audio effects. Try Speech clarity at +2 dB first. Warm voice emphasizes lower frequencies. Loudness Enhancer raises the entire signal including noise. Adjust from +1 to +4 dB. The phone volume setting stays unchanged.

Enable Background calls and allow notifications to apply the selection throughout phone and voice-chat modes. Stop from the notification. Open Clarity after reboot, update or force-stop to resume a previously enabled monitor. Manual previews last 12 seconds without background call processing.

Android may accept a shared effect while bypassing it for calls. Effects can also change other media. This app cannot access the raw incoming cellular audio needed for neural denoising.

No microphone, contacts or call log access. Checks the PlasticBuild/Clarity public GitHub Releases API on launch, manually and approximately daily when online. Background alerts require notifications. Boot permission persists the scheduled check. Install updates manually from GitHub.

## Build
Use Linux with Java 21, zip, Android API 35 platform in android-35/, Android build tools 35 in android-15/ and Eclipse ECJ 3.40.0 in ecj.jar. Set PASS to a private signing password and run bash build.sh in a clean checkout. A new key.p12 is generated if missing. Keep it private. Only builds signed with the original key can update an existing install.

## Releases
Increment versionCode and versionName and update the build output filename. Publish a stable GitHub release tagged vX.Y or vX.Y.Z with the signed APK attached and mark it latest. Drafts and prereleases do not trigger alerts.

## Comparison audio
Source: [Open Speech Repository](https://www.voiptroubleshooter.com/open_speech/american/OSR_us_000_0010_8k.wav), American English Harvard sentences. [Usage terms](https://www.voiptroubleshooter.com/open_speech/about.html). The sample simulates a poor call with a 320–2300 Hz speech band and added hiss. Run python samples.py with the dependencies listed in the script to regenerate the four mono 8 kHz PCM tracks. Each processor receives the same noisy source. The outputs are time-aligned by cross-correlation and matched for active speech RMS. Playback crossfades over 20 ms. These are offline examples, not live call filters.

## RNNoise comparison
Original uses the bundled RNNoise output. Clear (default) and Balanced are calculated on the device when playback starts. Both emphasize the surviving 1.25–2.45 kHz speech band and ease off in quiet gaps. Balanced adds gentle gain for softer syllables. These profiles use local signal processing, with no model download or audio upload. They do not run on live calls. The sample has limited bandwidth, so lost frequencies cannot be recovered by this filter.

To test with a JDK from the repository root, run `javac -d tests Voice.java VoiceTest.java && java -ea -cp tests com.plasticbuild.clarityprobe.VoiceTest`. This checks peak levels, duration, silence and RMS matching and renders clear.pcm and balanced.pcm for comparison.

## Call diagnostics in 0.6
Enable Background calls once. During an ordinary call tap Test call audio while the other person speaks. Listen for a temporary reduction in high frequencies for three seconds, keeping phone volume fixed. This manual test affects shared audio and may also affect other media. If speech changes, the EQ reaches that route. If Android accepts the effect but the voice stays identical, the route may bypass the shared EQ. A rejection means the test could not apply the effect. The app saves the last detected mode, reported output and effect status locally without caller details. Redirected modes are recognized and the monitor retries after rejection or an output change. A successful request does not prove call processing.
