#!/bin/bash
# 도메인과 봇만 kotlinc로 엮어 돌린다.
# 쓰는 법: bash tools/world/pacing.sh build && bash tools/world/pacing.sh
cd "$(dirname "$0")/../.." || exit; O=build/bot; mkdir -p $O; K="/c/Program Files/Android/Android Studio/plugins/Kotlin/kotlinc"; S=app/src/main/java/com/jeiel85/wildhavenidle
L=""; for j in kotlin-compiler kotlin-stdlib kotlin-script-runtime kotlin-reflect kotlinx-coroutines-core-jvm annotations-13.0; do L="$L;$(cygpath -w "$K/lib/$j.jar")"; done; L="${L#;}"
if [ "$1" = build ]; then java -Xmx900m -cp "$L" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -kotlin-home "$(cygpath -w "$K")" -nowarn -jvm-target 17 -cp "$(cygpath -w "$K/lib/kotlinx-coroutines-core-jvm.jar")" -d $O/classes $S/domain $S/data/model $S/data/repository $S/data/local/GameStateStore.kt $S/core tools/world/Pacing.kt 2>&1 | grep -E "error" | cut -c1-200 | head -12; else java -Xmx700m -cp "$(cygpath -w $O/classes);$L" PacingKt "$@"; fi
