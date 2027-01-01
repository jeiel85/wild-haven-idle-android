#!/bin/bash
# 앱과 같은 그리기 코드를 PC에서 돌려 그림으로 남긴다.  desk.sh build | desk.sh run <장면> [값…]
# Gradle을 쓰지 않아 몇 초면 되고, LWJGL은 libGDX 게임들이 받아 둔 Gradle 캐시의 것을 쓴다.
cd "$(dirname "$0")/../.."; O=${DESK_OUT:-build/desk}; mkdir -p "$O"
C=/d/Users/jeiel/DevData/Home/.gradle/caches/modules-2/files-2.1/org.lwjgl; K="/c/Program Files/Android/Android Studio/plugins/Kotlin/kotlinc"
CP=""; for m in lwjgl lwjgl-glfw lwjgl-opengl; do for s in "" -natives-windows; do f=$(find $C/$m/3.3.3 -name "$m-3.3.3$s.jar" | head -1); CP="$CP;$(cygpath -w "$f")"; done; done; CP="${CP#;}"
SRC=app/src/main/java/com/jeiel85/wildhavenidle
case $1 in
build) java -Xmx900m -cp "$(cygpath -w "$K/lib/kotlin-compiler.jar");$(cygpath -w "$K/lib/kotlin-stdlib.jar");$(cygpath -w "$K/lib/kotlin-script-runtime.jar");$(cygpath -w "$K/lib/kotlin-reflect.jar");$(cygpath -w "$K/lib/kotlinx-coroutines-core-jvm.jar");$(cygpath -w "$K/lib/annotations-13.0.jar")" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -kotlin-home "$(cygpath -w "$K")" -nowarn -jvm-target 17 -cp "$CP" -d "$O/classes" $SRC/world tools/desk 2>&1 | grep -v '^warning' ; [ -d "$O/classes/desk" ];;
run) shift; java -Xmx1000m -cp "$(cygpath -w "$O/classes");$(cygpath -w "$K/lib/kotlin-stdlib.jar");$CP" desk.DeskKt "$@";;
esac
