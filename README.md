# YouTube AI Monitor (Android)

A lightweight Android starter app that periodically checks a public YouTube channel's subscriber and view totals using the official YouTube Data API v3. It does not generate views, watch videos automatically, or subscribe to channels.

## Requirements
- Android Studio (recent stable version)
- Android 8.0+ device (tested target: Android 13)
- YouTube Data API v3 enabled in a Google Cloud project

## Setup
1. Open this folder in Android Studio and let Gradle sync.
2. In Google Cloud Console, create/select a project, enable **YouTube Data API v3**, and create an API key.
3. Restrict the API key to YouTube Data API v3. For production, use an appropriately secured backend rather than shipping an unrestricted key in an app.
4. Install/run the app on the tablet.
5. Enter the API key and the channel ID (usually starts with `UC`), then tap **Bilgileri kaydet**.
6. Tap **Şimdi kontrol et** to test, or **Arka plan takibini başlat** for periodic checks.

## Background behavior
Android WorkManager periodic work has a 15-minute minimum interval. Android and device battery-management policies may delay runs; this is periodic monitoring, not guaranteed always-on execution.

## Current scope
- Public channel title, subscriber count (if public), and total view count.
- Notifications when observed totals change.
- Manual check and periodic background check.

Not yet included: OAuth-based private YouTube Analytics metrics, individual video retention/CTR analytics, AI-generated content recommendations, or automatic publishing.
