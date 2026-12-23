set -eu
mkdir -p test/out
javac -encoding UTF-8 --release 8 -d test/out Engine.java Touch.java Personal.java Decoder.java Phrases.java Reselect.java Skin.java test/android/content/*.java test/Regression.java test/Check.java test/Examples.java test/Skins.java
java -cp test/out app.suixin.mist.Regression
java -cp test/out app.suixin.mist.Skins
