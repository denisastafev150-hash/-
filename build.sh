set -e
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf build && mkdir -p build/classes
mkdir -p build/gen
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -I $JAR
javac --release 8 -encoding utf-8 -cp $JAR -d build/classes src/com/raspisanie/app/*.java build/gen/com/raspisanie/app/R.java
dalvik-exchange --dex --output=build/classes.dex build/classes
aapt package -f -M AndroidManifest.xml -S res -I $JAR -F build/unsigned.apk
(cd build && aapt add unsigned.apk classes.dex)
zipalign -f 4 build/unsigned.apk build/aligned.apk
[ -f key.jks ] || keytool -genkeypair -keystore key.jks -storepass android -keypass android -alias key -keyalg RSA -keysize 2048 -validity 10000 -dname CN=Raspisanie
apksigner sign --ks key.jks --ks-pass pass:android --out build/Raspisanie.apk build/aligned.apk
