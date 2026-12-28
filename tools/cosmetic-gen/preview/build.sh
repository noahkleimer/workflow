#!/bin/sh
# Vorschau ohne Minecraft: ./build.sh && java -cp out:../../../src/main/resources View bild.png hat_water,cape_water 700 0.35,2.8
cd "$(dirname "$0")" && rm -rf out && mkdir out
SRC=../../../src/main/java/de/levoraweb/cosmetics/cosmetic
javac -d out stub/de/levoraweb/cosmetics/Config.java $(ls $SRC/*.java | grep -v "CosmeticGeometry\|CosmeticSubmitter\|LocalPose") View.java
