set -eu
mkdir -p test/out
javac -encoding UTF-8 --release 8 -d test/out Engine.java English.java Wordbook.java Touch.java Personal.java Decoder.java Phrases.java Reselect.java Skin.java Clips.java Levels.java test/android/content/*.java test/Regression.java test/EnglishCheck.java test/Check.java test/Examples.java test/Skins.java test/ClipCheck.java test/LevelCheck.java
java -cp test/out app.suixin.mist.Regression
java -cp test/out app.suixin.mist.EnglishCheck
java -cp test/out app.suixin.mist.Skins
java -cp test/out app.suixin.mist.ClipCheck
java -cp test/out app.suixin.mist.LevelCheck
