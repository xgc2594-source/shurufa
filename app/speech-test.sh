set -eu
mkdir -p test/asr
javac -encoding UTF-8 --release 8 -d test/asr vendor/com/k2fsa/sherpa/onnx/*.java Mandarin.java test/SpeechCheck.java
java -Dsherpa_onnx.native.path="$PWD/../deps/linux/sherpa-onnx-v2.0.4-linux-aarch64-jni/lib" -cp test/asr app.suixin.mist.SpeechCheck ../deps/samples/*/test_wavs/*.wav
