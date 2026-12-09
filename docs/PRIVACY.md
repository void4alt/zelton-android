# Zelton Privacy Policy

Zelton is designed as a local-first application.

## What we collect

Nothing. Zelton has no accounts, analytics SDKs, advertising SDKs, crash-reporting SDKs, or telemetry endpoints.

## Where files go

- Imported files are read through the Android Storage Access Framework and processed in app memory on the device.
- Exports are written where you choose via the system file picker. A temporary copy is also kept in the app cache for sharing and the Recent files list; it is pruned after 7 days by a WorkManager job and can be cleared any time in Settings → Clear cache.
- Favorites, usage counters, local history and export records are stored in a local Room database. They never leave the device and can be cleared in the Library screen.

## Network use

Two features can use the network, both user-initiated:

1. HTTP Request Builder — sends the request you build to the URL you enter. No other data is added.
2. Currency Converter — optional “Refresh live rates” fetches public ECB reference rates from api.frankfurter.app. The app works offline with built-in rates if you never press it.

No file contents are ever uploaded by any tool.

## Permissions

- INTERNET / ACCESS_NETWORK_STATE: HTTP builder and optional rate refresh.
- CAMERA: QR scanner only, never in the background.
- No storage permissions are requested; SAF grants per-file access.

## Children

Zelton is a general utility application with no user-generated content platform, no accounts, and no data collection.

## Changes

This policy is versioned with the repository. The effective policy is the one in the latest release.
