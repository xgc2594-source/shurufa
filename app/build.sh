set -eu
T=${TOOLS:-$PWD/../../MusicDesk/tools}
KEYDIR=${KEYDIR:-$PWD/../../Suixin}
OUT=$(mktemp -d "$PWD/build-XXXXXX")
mkdir -p "$OUT/classes" "$OUT/dex"
R=$T/root/usr
export PATH=$R/lib/jvm/java-17-openjdk-arm64/bin:$R/lib/android-sdk/build-tools/debian:$PATH LD_LIBRARY_PATH=$R/lib/aarch64-linux-gnu/android:$R/lib/aarch64-linux-gnu
mkdir -p "$OUT/gen"
aapt package -f -m -J "$OUT/gen" -M AndroidManifest.xml -S res -A assets -I "$T/android.jar" -F raw.apk
javac --release 8 -encoding UTF-8 -cp "$T/android.jar" -d "$OUT/classes" "$OUT/gen/app/suixin/mist/R.java" Clips.java Cloud.java Levels.java Glass.java Mist.java Setup.java Panel.java Personal.java Voice.java Engine.java English.java Wordbook.java Touch.java Decoder.java Phrases.java Reselect.java Mandarin.java LocalSpeech.java Skin.java Finish.java Gallery.java vendor/com/k2fsa/sherpa/onnx/*.java
java -Xmx512m -cp "$T/r8.jar" com.android.tools.r8.D8 --min-api 26 --lib "$T/android.jar" --output "$OUT/dex" "$OUT"/classes/app/suixin/mist/*.class "$OUT"/classes/com/k2fsa/sherpa/onnx/*.class
APK=$PWD/raw.apk
(cd "$OUT/dex"; aapt add "$APK" classes.dex)
aapt add "$APK" lib/arm64-v8a/libsherpa-onnx-jni.so
python3 align.py
java -jar "$R/share/java/apksigner-31.0.2.jar" sign --ks "$KEYDIR/mist.p12" --ks-pass "file:$KEYDIR/pass" --out Mist.apk aligned.apk

java -jar "$R/share/java/apksigner-31.0.2.jar" verify --verbose Mist.apk
