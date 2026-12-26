#!/bin/sh
# Puts screenshots taken with `kit emu shot <name>` side by side, to judge them together:  tools/shots.sh out.png light dark small
o=$1; shift; in=""; f=""; n=0
for i in "$@"; do in="$in -i /tmp/emu/$i.png"; f="$f[$n:v]scale=-2:1100,pad=iw+12:ih:0:0:gray[p$n];"; n=$((n+1)); done
j=""; k=0; while [ $k -lt $n ]; do j="$j[p$k]"; k=$((k+1)); done
[ $n = 1 ] && t="null" || t="${j}hstack=inputs=$n"
ffmpeg -v error -y $in -filter_complex "$f$t" "$o" && echo "$o"
