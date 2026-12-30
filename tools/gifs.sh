#!/bin/bash
# Convertit les vidéos du tournage (branche ci-logs, main/vitrine) en GIF pour le README et CurseForge.
# Usage : tools/gifs.sh <dossier vitrine>
set -eu
D="$1"; O="$(dirname "$0")/../curseforge/screenshots"; mkdir -p "$O"
gif() { # nom, première image, nombre d'images, largeur
  ffmpeg -v error -y -i "$D/$1.mp4" -vf "trim=start_frame=$2:end_frame=$(($2 + $3)),setpts=PTS-STARTPTS,scale=$4:-2:flags=lanczos,split[a][b];[a]palettegen=max_colors=160:stats_mode=diff[p];[b][p]paletteuse=dither=bayer:bayer_scale=4:diff_mode=rectangle" -loop 0 "$O/$1.gif"
}
gif chat 0 90 720
gif moutons 0 80 600
gif balayage 2 58 600
gif balayeuse 4 45 560
gif manuel 0 125 600
ffmpeg -v error -y -i "$D/screenshots/couleurs_000.png" -vf "crop=830:390:190:85,scale=1660:-2:flags=neighbor" "$O/couleurs.png"
# Images fixes pour la galerie CurseForge
for i in chat:060 moutons:050 balayage:040 balayeuse:040 manuel:080; do cp "$D/screenshots/${i%%:*}_${i##*:}.png" "$O/${i%%:*}.png"; done
ls -l "$O"
