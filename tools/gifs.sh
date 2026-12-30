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
gif balayage 0 60 600
gif balayeuse 0 60 600
gif manuel 0 125 600
cp "$D/screenshots/couleurs_000.png" "$O/couleurs.png"
ls -l "$O"
