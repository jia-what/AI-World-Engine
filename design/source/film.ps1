# Turns the numbered pictures of one shot into a film. Usage: film.ps1 in|out
param([string]$mode, [int]$crf = 26)
$s = Join-Path $PSScriptRoot 'out'
& ffmpeg -y -loglevel error -framerate 60 -i "$s\fly-$mode-%04d.webp" -vf "scale=out_color_matrix=bt709:out_range=tv,format=yuv420p" -c:v libx264 -preset slow -crf $crf -tune animation -g 30 -bf 2 -colorspace bt709 -color_primaries bt709 -color_trc bt709 -movflags +faststart "$s\fly-$mode.mp4"
"$mode exit $LASTEXITCODE frames $((Get-ChildItem "$s\fly-$mode-*.webp").Count) bytes $((Get-Item "$s\fly-$mode.mp4").Length)"
