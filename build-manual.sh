#!/bin/bash
# Compilação manual (sem Gradle) usada para gerar a v1.2 nesta VM:
# o Gradle precisa de conexão TCP com o próprio daemon e o ambiente bloqueia
# esse tráfego; no Android Studio do PC o build normal (./gradlew assembleRelease) funciona.
set -e
export JAVA_HOME=~/workspace/tools/jdk17
export PATH=$JAVA_HOME/bin:$PATH
SDK=~/workspace/tools/android-sdk
BT=$SDK/build-tools/34.0.0
MAVEN=~/workspace/tools/local-maven
PROJ=$(cd "$(dirname "$0")" && pwd)
B=/tmp/frases-build
rm -rf $B; mkdir -p $B/{compiled-res,gen,classes,dex,apk}
STDLIB=$MAVEN/org/jetbrains/kotlin/kotlin-stdlib/1.9.24/kotlin-stdlib-1.9.24.jar
KOTLINC_JAR=$MAVEN/org/jetbrains/kotlin/kotlin-compiler-embeddable/1.9.24/kotlin-compiler-embeddable-1.9.24.jar
TROVE=$MAVEN/org/jetbrains/intellij/deps/trove4j/1.0.20200330/trove4j-1.0.20200330.jar
SCRIPT=$MAVEN/org/jetbrains/kotlin/kotlin-script-runtime/1.9.24/kotlin-script-runtime-1.9.24.jar
ANNOT=$MAVEN/org/jetbrains/annotations/23.0.0/annotations-23.0.0.jar
$BT/aapt2 compile --dir $PROJ/app/src/main/res -o $B/compiled-res.zip
$BT/aapt2 link -o $B/apk/base.apk --manifest $PROJ/app/src/main/AndroidManifest.xml --java $B/gen -I $SDK/platforms/android-34/android.jar --auto-add-overlay --min-sdk-version 26 --target-sdk-version 34 --version-code 3 --version-name 1.2 $B/compiled-res.zip
javac -cp $SDK/platforms/android-34/android.jar -d $B/classes $B/gen/br/com/crsoftware/frases/R.java
java -Xmx768m -cp $KOTLINC_JAR:$STDLIB:$TROVE:$SCRIPT:$ANNOT org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -cp $SDK/platforms/android-34/android.jar:$STDLIB:$ANNOT:$B/classes -d $B/classes $PROJ/app/src/main/java/br/com/crsoftware/frases/*.kt
(cd $B/classes && jar cf $B/classes.jar .)
$BT/d8 --release --lib $SDK/platforms/android-34/android.jar --output $B/dex $B/classes.jar $STDLIB
cp $B/apk/base.apk $B/apk/unsigned.apk
(cd $B/dex && zip -q $B/apk/unsigned.apk classes.dex)
$BT/zipalign -f -p 4 $B/apk/unsigned.apk $B/apk/aligned.apk
$BT/apksigner sign --ks $PROJ/keystore/frases-cr.keystore --ks-pass "pass:$KEYSTORE_PASSWORD" --key-pass "pass:$KEYSTORE_PASSWORD" --out $B/apk/signed.apk $B/apk/aligned.apk
$BT/apksigner verify $B/apk/signed.apk && echo "APK OK: $B/apk/signed.apk"
