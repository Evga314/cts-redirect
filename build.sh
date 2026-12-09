#!/data/data/com.termux/files/usr/bin/bash
set -e

AJ="libs/android.jar"
XP="libs/xposed-api-82.jar"

rm -rf build
mkdir -p build/{gen,classes,dex}

echo "[1/5] Ресурсы (aapt2)..."
aapt2 compile --dir res -o build/res.zip
aapt2 link \
  -I "$AJ" \
  --manifest AndroidManifest.xml \
  -A assets \
  --java build/gen \
  -o build/unsigned.apk \
  build/res.zip

echo "[2/5] Компиляция Java (target 11)..."
find src build/gen -name '*.java' -print0 | xargs -0 javac \
  -source 11 -target 11 -Xlint:-options \
  -classpath "$AJ:$XP" \
  -d build/classes

echo "[3/5] Конвертация в DEX (d8)..."
find build/classes -name '*.class' -print0 | xargs -0 d8 \
  --min-api 35 \
  --lib "$AJ" \
  --output build/dex

echo "[4/5] Упаковка APK..."
(cd build/dex && zip -q ../unsigned.apk classes.dex)

APK_TO_SIGN="build/unsigned.apk"
if command -v zipalign >/dev/null 2>&1; then
  zipalign -f 4 build/unsigned.apk build/aligned.apk
  APK_TO_SIGN="build/aligned.apk"
else
  echo "Внимание: zipalign не найден, пропускаю выравнивание."
fi

echo "[5/5] Подпись (apksigner)..."
KEYSTORE="${KEYSTORE:-release.keystore}"
if [ -f "$KEYSTORE" ]; then
  apksigner sign \
    --ks "$KEYSTORE" \
    --ks-key-alias "${KEY_ALIAS:-release}" \
    --out cts-redirect.apk \
    "$APK_TO_SIGN"
else
  if [ ! -f debug.keystore ]; then
    keytool -genkeypair -v \
      -keystore debug.keystore \
      -storepass android -keypass android \
      -alias debug \
      -keyalg RSA -keysize 2048 -validity 10000 \
      -dname "CN=CTSRedirect,O=Local,C=US"
  fi
  apksigner sign \
    --ks debug.keystore \
    --ks-pass pass:android \
    --ks-key-alias debug \
    --key-pass pass:android \
    --out cts-redirect.apk \
    "$APK_TO_SIGN"
fi

echo "Готово: $(pwd)/cts-redirect.apk ($(du -h cts-redirect.apk | cut -f1))"
