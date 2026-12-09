# User Assets & Geo Files (`com.v2ray.ang.ui.userasset`)

## Overview
Manages custom and built-in geo asset files (`geosite.dat`, `geoip.dat`, `geoip-only-cn-private.dat`), including selecting the geo-file source repository, importing local asset files via SAF, adding/editing remote asset URLs (manually or via QR code), deleting assets, and downloading updates to the user asset directory.

## Interface
- `[UserAssetActivity.kt:UserAssetActivity]` — `HelperBaseComponentActivity` hosting the geo-source selector, asset list, SAF file import, QR/URL asset creation, asset deletion, and batch geo-file download flow (with internal composable `[UserAssetActivity.kt:UserAssetScreen]`).
- `[UserAssetUrlActivity.kt:UserAssetUrlActivity]` — `BaseComponentActivity` for adding, editing, or deleting a remote `AssetUrlItem`, accepting `"assetId"` and companion constant `[UserAssetUrlActivity.kt:UserAssetUrlActivity.Companion.ASSET_URL_QRCODE]` (`"ASSET_URL_QRCODE"`).
- `[UserAssetUrlActivity.kt:UserAssetUrlScreen]` — Top-level `@Composable` form for editing asset `remarks` and `url` with non-blank validation and delete confirmation.
- `[UserAssetViewModel.kt:UserAssetViewModel]` — `BaseViewModel` exposing `reload(geoFilesSource, extDir): Job`, `downloadGeoFiles(extDir, httpPort, proxyUsername, proxyPassword): GeoDownloadResult`, and nested data class `[UserAssetViewModel.kt:UserAssetViewModel.GeoDownloadResult]` (plus internal `uiState`, `buildAssetList`, `AssetFileMetadata`, and `UserAssetUiState`).

## Invariants
- `[UserAssetViewModel.kt:UserAssetViewModel.reload]` cancels any in-flight `reloadJob` before launching on `Dispatchers.IO` and calls `ensureActive()` prior to updating `_uiState`.
- `[UserAssetViewModel.kt:UserAssetViewModel.buildAssetList]` synthesizes locked built-in entries (`"builtin:$it"`) for `AppConfig.GEOSITE_DAT`, `AppConfig.GEOIP_DAT`, and `AppConfig.GEOIP_ONLY_CN_PRIVATE_DAT` when not overridden by saved assets, and always overrides the URL of `AppConfig.GEOIP_ONLY_CN_PRIVATE_DAT` to `AppConfig.GEOIP_ONLY_CN_PRIVATE_URL`.
- `[UserAssetActivity.kt:UserAssetActivity.showFileChooser]` and `[UserAssetUrlActivity.kt:UserAssetUrlActivity.saveServer]` enforce unique `remarks` across saved assets (rejecting duplicates with `toast(R.string.msg_remark_is_duplicate)`); `UserAssetUrlActivity.saveServer` also requires non-empty `remarks` and `url`.
- `[UserAssetActivity.kt:UserAssetActivity.showFileChooser]` rolls back the encoded MMKV asset record (`MmkvManager.removeAssetUrl(assetId)`) if copying the selected file fails.
- `[UserAssetActivity.kt:UserAssetItem]` hides the edit button when `locked == true` or `url == "file"`.
- `[UserAssetViewModel.kt:UserAssetViewModel.downloadGeoFiles]` attempts download via `httpPort` first when `httpPort != 0` and falls back to direct (`0`), writing to `"<remarks>_temp"` before renaming (`renameTo`) to `"<remarks>"`.

## Side Effects
- `[UserAssetActivity.kt:UserAssetActivity]` persists `AppConfig.PREF_GEO_FILES_SOURCES` and asset records in MMKV (`encodeSettings`, `encodeAsset`, `removeAssetUrl`), copies SAF-selected files into `extDir` (`Utils.userAssetPath(this)`) via `contentResolver`, deletes files from `extDir` and re-runs `SettingsManager.initAssets` on `Dispatchers.Default`, scans QR codes via `launchQRCodeScanner`, triggers `downloadGeoFiles` on `Dispatchers.IO`, and reloads on `onResume()`.
- `[UserAssetUrlActivity.kt:UserAssetUrlActivity]` deletes the previous on-disk file (`extDir.resolve(assetItem.remarks)`) when saving an edited asset, persists/removes asset metadata in MMKV (`encodeAsset`, `removeAssetUrl`), and logs delete failures via `LogUtil.e`.
- `[UserAssetViewModel.kt:UserAssetViewModel]` scans `extDir.listFiles()` on `Dispatchers.IO` for size/timestamp metadata and downloads remote geo files into `extDir` via `HttpUtil.downloadToFile` (15,000 ms timeout), logging failures via `LogUtil.e`.

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
