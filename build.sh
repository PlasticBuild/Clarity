set -e
mkdir -p classes dex
export PATH="$PWD/android-15:$PATH"
J=android-35/android.jar
java -jar ecj.jar -1.8 -proc:none -nowarn -classpath "$J" -d classes Main.java Monitor.java Updates.java Demo.java Voice.java Comparison.java
d8 --min-api 31 --lib "$J" --output dex classes/com/plasticbuild/clarityprobe/*.class
aapt2 compile --dir res -o res.zip
aapt2 link -A assets -I "$J" --manifest AndroidManifest.xml -o base.apk res.zip
zip -jq base.apk dex/classes.dex
zipalign -f 4 base.apk aligned.apk
if [ ! -f key.p12 ]; then keytool -genkeypair -alias test -keyalg RSA -keysize 2048 -validity 3650 -keystore key.p12 -storepass "$PASS" -dname CN=ClarityTest; fi
apksigner sign --ks key.p12 --ks-pass env:PASS --out Clarity-0.7.1.apk aligned.apk
apksigner verify --verbose Clarity-0.7.1.apk
aapt dump badging Clarity-0.7.1.apk | head -10
