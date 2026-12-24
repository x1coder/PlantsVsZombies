#!/bin/sh
# macOS / Linux，直接使用 resources，不复制素材到编译目录。
set -eu
cd "$(dirname "$0")"
mode=${1:-run}
case "$mode" in
    build|run|test|full|ui|perf) ;;
    *) echo 'Usage: ./pvz.sh [run|build|test [pvz.TestClass ...]|full|ui|perf]' >&2; exit 2 ;;
esac
if ! command -v javac >/dev/null || ! command -v java >/dev/null; then
    echo '需要 JDK 17 或更新版本。' >&2
    exit 1
fi

classes=out/classes
mkdir -p "$classes"
# 重复启动只检查源码和脚本的内容。构建、测试仍显式编译，修改素材无需重编译。
manifest=out/main-sources.cksum
pending=$(mktemp "$manifest.XXXXXX")
trap 'rm -f "$pending"' EXIT
{ cksum pvz.sh; find src -name '*.java' -type f -exec cksum {} +; } | LC_ALL=C sort > "$pending"
if [ "$mode" != run ] || [ ! -f "$classes/pvz/Main.class" ] || ! cmp -s "$pending" "$manifest"; then
    find src -name '*.java' -type f -print | LC_ALL=C sort | sed 's/.*/"&"/' > out/main-sources.txt
    # 若本次编译中途失败，下次不能复用不完整的结果。
    : > "$manifest"
    javac -encoding UTF-8 --release 17 -Xlint:all -d "$classes" @out/main-sources.txt
    mv "$pending" "$manifest"
else
    rm -f "$pending"
fi
trap - EXIT
cp="$classes:resources"
case "$mode" in
    build) exit 0 ;;
    run) exec java -cp "$cp" pvz.Main ;;
esac

find tests -name '*.java' -type f -print | LC_ALL=C sort | sed 's/.*/"&"/' > out/test-sources-posix.txt
javac -encoding UTF-8 --release 17 -Xlint:all -cp "$cp" -d "$classes" @out/test-sources-posix.txt
if [ "$mode" = perf ]; then
    java -Xmx1800m -Djava.awt.headless=true -Dpvz.audio.disabled=true -Dpvz.perf.prewarm=true -cp "$cp" pvz.ui.StartupMemoryProbe
    exec java -Xmx1800m -Djava.awt.headless=true -Dpvz.perf.attacking=true -Dpvz.perf.scale=2 -cp "$cp" pvz.ui.CrowdPerformanceTest
fi

shift
if [ "$mode" = test ] && [ "$#" -gt 0 ]; then
    for name in "$@"; do
        case "$name" in pvz.*) ;; *) echo "需要完整测试类名，例如 pvz.GameModelTest" >&2; exit 2 ;; esac
        java -Xmx1800m -Djava.awt.headless=true -cp "$cp" "$name"
    done
    exit 0
fi

# 与 Windows 共用测试清单。仅提取测试类名和已知的 JVM 选项，不执行批处理脚本。
awk -v mode="$mode" '
    { sub(/\r$/, "") }
    /^:source_checks/ { source=1; next }
    /^:polish_checks/ { source=0; next }
    /-cp out pvz\./ {
        headless = /-Djava.awt.headless=true/
        if (mode=="test" && !(source && headless)) next
        if (mode=="full" && !headless) next
        if (mode=="ui" && (headless || /"audio"/ || source)) next
        options=headless ? "-Djava.awt.headless=true" : "-Dpvz.audio.disabled=true -Dpvz.save.disabled=true"
        if (/-Dpvz.assets.disabled=true/) options=options " -Dpvz.assets.disabled=true"
        if (headless && /-Dpvz.audio.disabled=true/) options=options " -Dpvz.audio.disabled=true"
        for (i=1;i<=NF;i++) if ($i ~ /^pvz\.[A-Za-z0-9_.]+Test$/) {
            cmd=options " " $i ($NF=="ui" ? " ui" : "")
            if (!seen[cmd]++) print cmd
        }
    }' test.cmd > "out/$mode-suite.txt"
count=0
errors=0
while IFS= read -r spec; do
    count=$((count+1))
    echo "[$count] $spec"
    # 上面的 awk 已将每行限制为选项、类名和可选的 ui 参数。
    if ! java -Xmx1800m -cp "$cp" $spec; then
        errors=$((errors+1))
        echo "FAIL $spec" >&2
    fi
done < "out/$mode-suite.txt"
echo "共 $count 项，失败 $errors 项"
[ "$count" -gt 0 ] && [ "$errors" -eq 0 ]
