set -e
# Fonts/icon are stored base64-encoded in the repo; decode on first build.
for f in app/assets/fonts/sabbir.ttf app/assets/fonts/greatvibes.ttf \
         app/res/mipmap-xxxhdpi/ic_launcher.png; do
  if [ ! -f "$f" ] && [ -f "$f.b64" ]; then base64 -d "$f.b64" > "$f"; fi
done
SDK=${ANDROID_SDK:-~/workspace/android-sdk}
BT=$SDK/build-tools/android-14
AJAR=$SDK/platforms/android-34/android.jar
rm -rf build && mkdir -p build/res build/classes build/dex build/assets build/res-src
cp -r app/assets/. build/assets/ && rm -f build/assets/fonts/*.b64
cp -r app/res/. build/res-src/ && rm -f build/res-src/mipmap-xxxhdpi/*.b64
$BT/aapt2 compile --dir build/res-src -o build/res.zip
$BT/aapt2 link -o build/unsigned.apk -I $AJAR \
  --manifest app/AndroidManifest.xml \
  -A build/assets \
  --min-sdk-version 24 --target-sdk-version 34 \
  build/res.zip
javac -encoding UTF-8 -source 17 -target 17 -cp $AJAR -d build/classes \
  app/src/com/muzahid/stylishkb/*.java
$BT/d8 --lib $AJAR --output build/dex build/classes/com/muzahid/stylishkb/*.class
cd build && zip -q unsigned.apk dex/classes.dex && cd ..
# classes.dex must be at apk root
cd build && unzip -q -o unsigned.apk dex/classes.dex && mv dex/classes.dex classes.dex && zip -q unsigned.apk classes.dex && zip -q -d unsigned.apk dex/classes.dex && cd ..
$BT/zipalign -f 4 build/unsigned.apk build/aligned.apk
if [ ! -f debug.keystore ]; then
  keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
    -alias debug -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Muzahid, O=StylishKB, C=BD" > /dev/null 2>&1
fi
$BT/apksigner sign --ks debug.keystore --ks-pass pass:android \
  --out StylishKeyboard.apk build/aligned.apk
$BT/apksigner verify StylishKeyboard.apk && echo SIGN-OK
ls -la StylishKeyboard.apk
