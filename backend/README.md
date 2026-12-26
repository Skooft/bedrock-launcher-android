# Bedrock Launcher — Catalogue Backend Integration

The launcher never hardcodes download URLs in the UI. Instead, it fetches an HTTPS JSON manifest configured in **Settings → Backend & Update Checker** with HTTP `ETag` caching.

## Publishing an Authorized Release

1. Compute the package digest:
   ```bash
   sha256sum app-release.apk
   ```
2. Host the APK behind HTTPS with `Accept-Ranges: bytes` enabled so pause/resume works reliably in `DownloadManagerEngine`.
3. Add an entry to `manifest.json` following `sample-manifest.json` with:
   - `versionName`, `versionCode`, `channel` (`RELEASE` / `BETA` / `PREVIEW`)
   - `releaseDate`, `releaseNotes`
   - `downloadUrl` (HTTPS only)
   - `fileSizeBytes`, `sha256`
   - `compatibility.minSdk`, `compatibility.supportedAbis`, `compatibility.packageName`, `compatibility.worldFormatVersion`
4. Serve `manifest.json` over HTTPS with an `ETag` header.

## Android Platform Constraints

- **No silent installation:** Android requires user confirmation through the system package installer (`ACTION_VIEW` with `application/vnd.android.package-archive`) and the `REQUEST_INSTALL_PACKAGES` user grant.
- **No in-place downgrades:** Stock Android rejects installing a lower `versionCode` over a higher `versionCode` for the same signed package. Users must back up worlds, uninstall the newer version, then install the older package.
- **Scoped Storage (Android 11+):** Direct silent access to `/Android/data/com.mojang.minecraftpe/` is restricted. Real world archive imports require user selection via the Storage Access Framework (SAF).
