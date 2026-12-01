# KurdVision TV — Build, Run, Test, and Deployment Guide

## 1. Android TV & Mobile Application (Stand-Alone Ready)
KurdVision TV runs **without requiring an external FastAPI server URL**:
- **Playlist Engine**: Parses the bundled `app/src/main/assets/channels.m3u` playlist (140+ Kurdish & regional live HLS channels with logos) and supports loading any custom M3U or XMLTV URL from Settings.
- **Cloud Sync**: Uses Firebase Auth (Google Sign-In via Credential Manager) and Cloud Firestore (`firestore.rules`) to sync Favorites, Recently Watched history, Language (`ckb` Sorani RTL, `kmr` Kurmanji LTR, `ar` Arabic RTL, `en` English LTR), Playback Quality, Subtitles, Connected Devices, and Custom Authorized Channels across Android TV, Google TV, phones, and tablets.
- **Video Playback**: Powered by AndroidX Media3 `ExoPlayer` supporting HLS, MPEG-DASH, Adaptive Bitrate, D-pad remote controls (`DirectionCenter`, `MediaPlayPause`, `ChannelUp`/`ChannelDown`), audio/subtitle track switching, stream resolution badge, and automatic reconnection on network drops.

### Build & Test Commands
```bash
# Compile Android Kotlin & APK
gradle :app:assembleDebug

# Run unit tests
gradle :app:testDebugUnitTest

# Run Firestore security rules tests against local emulator
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

## 2. Optional Self-Hosted Backend (FastAPI + PostgreSQL + Redis)
When you are ready to host your own backend:
1. Set `POSTGRES_PASSWORD` and `ADMIN_API_KEY` in environment variables (never commit secrets).
2. Run:
   ```bash
   docker compose up -d --build
   ```
3. Configure HTTPS via reverse proxy (Nginx / Caddy / Cloud Load Balancer) and enter your `https://...` API URL in **Settings → FastAPI Server URL** inside the Android TV app.

## 3. Cloud Production Checklist
- Deploy managed PostgreSQL + Redis + Object Storage (S3/GCS) for channel logos + CDN for authorized HLS/DASH delivery.
- Enable HTTPS/TLS 1.3 everywhere and monitor `/health` and `/api/v1/admin/metrics`.
- Test on physical Android TV boxes, Google TV, tablets, and phones across 720p/1080p/4K resolutions and varying bandwidths.
