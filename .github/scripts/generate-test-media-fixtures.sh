#!/usr/bin/env bash
set -euo pipefail

if ! command -v ffmpeg >/dev/null 2>&1 || ! command -v ffprobe >/dev/null 2>&1; then
  echo "ffmpeg and ffprobe are required to generate Android test media fixtures." >&2
  exit 1
fi

assets_dir="app/src/androidTest/assets/media"
work_dir="$(mktemp -d)"
trap 'rm -rf "$work_dir"' EXIT
mkdir -p "$assets_dir"

multi_audio="$work_dir/multi_audio_tracks.mp4"
video_only="$work_dir/video_without_audio.mp4"

# Small, synthetic, one-second H.264/AAC test clip with two language tracks.
# The tiny dimensions and low bitrates keep the committed project and CI cost down.
ffmpeg -y -nostdin -hide_banner -loglevel error \
  -f lavfi -i 'color=c=black:size=64x64:rate=2:duration=1' \
  -f lavfi -i 'sine=frequency=440:sample_rate=22050:duration=1' \
  -f lavfi -i 'sine=frequency=660:sample_rate=22050:duration=1' \
  -map 0:v:0 -map 1:a:0 -map 2:a:0 \
  -c:v libx264 -preset ultrafast -tune zerolatency -pix_fmt yuv420p -profile:v baseline -b:v 8k \
  -c:a aac -b:a 24k -ar 22050 \
  -metadata:s:a:0 language=eng -metadata:s:a:0 title=English \
  -metadata:s:a:1 language=spa -metadata:s:a:1 title=Spanish \
  -movflags +faststart -shortest "$multi_audio"

# Valid H.264 MP4 with a video stream and deliberately no audio stream.
ffmpeg -y -nostdin -hide_banner -loglevel error \
  -f lavfi -i 'color=c=black:size=64x64:rate=2:duration=1' \
  -map 0:v:0 \
  -c:v libx264 -preset ultrafast -tune zerolatency -pix_fmt yuv420p -profile:v baseline -b:v 8k \
  -movflags +faststart -an "$video_only"

audio_count="$(ffprobe -v error -select_streams a -show_entries stream=index -of csv=p=0 "$multi_audio" | grep -c . || true)"
multi_video_count="$(ffprobe -v error -select_streams v -show_entries stream=index -of csv=p=0 "$multi_audio" | grep -c . || true)"
video_only_audio_count="$(ffprobe -v error -select_streams a -show_entries stream=index -of csv=p=0 "$video_only" | grep -c . || true)"
video_only_video_count="$(ffprobe -v error -select_streams v -show_entries stream=index -of csv=p=0 "$video_only" | grep -c . || true)"

test "$audio_count" -eq 2
test "$multi_video_count" -eq 1
test "$video_only_audio_count" -eq 0
test "$video_only_video_count" -eq 1

cp "$multi_audio" "$assets_dir/multi_audio_tracks.mp4"
cp "$video_only" "$assets_dir/video_without_audio.mp4"

echo "Generated validated Android playback fixtures:"
ffprobe -v error -show_entries stream=codec_name,codec_type:stream_tags=language,title -of compact "$assets_dir/multi_audio_tracks.mp4"
ffprobe -v error -show_entries stream=codec_name,codec_type -of compact "$assets_dir/video_without_audio.mp4"
sha256sum "$assets_dir/multi_audio_tracks.mp4" "$assets_dir/video_without_audio.mp4"
