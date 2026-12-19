# Tezz Flavor Changes (`tezz-flavor`)

This document tracks all custom changes maintained on the `tezz-flavor` branch on top of upstream [`microg/GmsCore`](https://github.com/microg/GmsCore).

The `master` branch is kept clean as an unmodified mirror of upstream so updates can be merged or rebased cleanly.

---

## Summary of Changes vs. Upstream `master`

| Area | File(s) | Commit(s) | Change & Reason |
| --- | --- | --- | --- |
| **DroidGuard (Android 14+)** | `play-services-droidguard/src/main/kotlin/org/microg/gms/droidguard/HandleProxyFactory.kt`<br>`play-services-droidguard/core/src/main/kotlin/org/microg/gms/droidguard/core/NetworkHandleProxyFactory.kt` | `4b22a84` | Calls `apkFile.setReadOnly()` after renaming/downloading `the.apk` and before `DexClassLoader` loads it, preventing Android 14+ `SecurityException: Writable dex file ... is not allowed`. |
| **DroidGuard (Cache Timestamp)** | `play-services-droidguard/src/main/kotlin/org/microg/gms/droidguard/HandleProxyFactory.kt` | `cfb8745` | Makes `updateCacheTimestamp(vmKey)` non-fatal: ensures the VM cache dir exists and logs `Log.w(...)` instead of throwing when `createNewFile()`, `setLastModified()`, or an `IOException` fails. Prevents the first DroidGuard request from falling back to `DGFallback` (`NotImplementedError`). |
| **Vending DownloadManager (Android 14+)** | `vending-app/src/main/kotlin/com/google/android/finsky/DownloadManager.kt` | `9e6d3ce` | Registers `cancelReceiver` via `ContextCompat.registerReceiver(..., RECEIVER_NOT_EXPORTED)` and scopes `cancelIntent` with `setPackage(context.packageName)` to prevent Android 14+ `SecurityException` during Play Asset Delivery downloads. |
| **Licensing Error Handling** | `vending-app/src/main/java/com/android/vending/licensing/LicensingService.kt` | *(this commit)* | Catches network/HTTP exceptions (rethrows `CancellationException`) during `checkLicense()` / `acquireFreeAppLicense()` and returns `ErrorResponse(ERROR_CONTACTING_SERVER)` immediately instead of letting the Binder stub throw and stalling `LicenseChecker` for 10 seconds. |
| **GServices (Calling Identity & UID Fallback)** | `play-services-core/src/main/java/org/microg/gms/gservices/GServices.java`<br>`vending-app/src/main/java/org/microg/vending/billing/GServices.kt`<br>`play-services-core/src/main/java/org/microg/gms/gservices/GServicesProvider.java`<br>`vending-app/src/main/AndroidManifest.xml` | `58b89ec`, `dcd5f7d`, `d70a54c`, `4d488b1`, *(this commit)* | Wraps `resolver.query(...)` / `resolver.update(...)` with `Binder.clearCallingIdentity()` / `restoreCallingIdentity()`, declares `com.google.android.providers.gsf.permission.READ_GSERVICES` in `vending-app`'s manifest, and falls back to `getPackagesForUid(Binder.getCallingUid())` in `GServicesProvider.callerHasReadPermissionRequested()`, `callerIsGoogle()`, and `callerIsOwner()` so cross-process container callers (like `com.android.vending`) are verified by their real virtual UID for `READ_GSERVICES` and `android_id`. |
| **Auth Log Token Redaction** | `play-services-core/src/main/java/org/microg/gms/auth/loginservice/AccountAuthenticator.java`<br>`play-services-base/core/src/main/java/org/microg/gms/common/HttpFormClient.java`<br>`vending-app/src/main/kotlin/com/google/android/finsky/splitinstallservice/SplitInstallManager.kt` | `4d488b1`, *(this commit)* | Redacts/truncates sensitive auth token values (`Auth`, `Token`, `Passwd`, `ya29.*`, `aas_et/*`, etc.) in `GmsAuthenticator` and `GmsHttpFormClient`, and logs only token presence in `SplitInstallManager`. |
| **Display Name Rebranding** | `play-services-core/src/main/res/values/strings.xml`<br>`vending-app/src/main/res/values/strings.xml` | `252adc5` | Changes display strings only (`gms_app_name` → `Tezz GMS`, `gms_settings_name` → `Tezz GMS Settings`, `app_name` → `Tezz GMS Companion`). Package names (`com.google.android.gms`, `com.android.vending`) are unchanged. |
| **Manual Release Workflow** | `.github/workflows/release-tezz.yml` | `4b22a84`, `b404c64`, `71404b2`, `6c1127c`, `3b11e75` | Manual (`workflow_dispatch` only) workflow that builds, signs with a persistent keystore, and publishes both GMS (`play-services-core:assembleVtmDefaultRelease`) and Vending (`vending-app:assembleDefaultRelease`) APKs with auto-versioned release tags (`tezz-<gmsVersion>-b<run>-<sha>`) and stable download asset names. |
| **Upstream Workflows Disabled** | `.github/workflows/build.yml`<br>`.github/workflows/dependency-submission.yml` | `2e7a4fa` | Converted to `workflow_dispatch` only so upstream CI does not auto-run or fail on push to `tezz-flavor`. |

---

## Release Downloads & Secrets

**Stable latest download URLs:**
- GMS: `https://github.com/RedZONERROR/GmsCore/releases/latest/download/com.google.android.gms-tezz.apk`
- Vending: `https://github.com/RedZONERROR/GmsCore/releases/latest/download/com.android.vending-tezz.apk`

**Required GitHub Actions repository secrets (for `.github/workflows/release-tezz.yml`):**
- `KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

---

## Syncing with Upstream `microg/GmsCore`

1. Update the clean `master` branch from upstream:
   ```bash
   git fetch upstream
   git checkout master
   git merge upstream/master
   git push origin master
   ```
2. Rebase or merge `master` into `tezz-flavor`:
   ```bash
   git checkout tezz-flavor
   git merge master
   ```
3. Verify the 16 files listed above still contain the Tezz changes (especially `apkFile.setReadOnly()` and non-fatal `updateCacheTimestamp()` in DroidGuard, `RECEIVER_NOT_EXPORTED` in `DownloadManager.kt`, `ERROR_CONTACTING_SERVER` catch in `LicensingService.kt`, `READ_GSERVICES` in `vending-app/AndroidManifest.xml`, `Binder.clearCallingIdentity()` in both `GServices` helpers, UID fallbacks in `GServicesProvider.java`, token redaction in `AccountAuthenticator.java`/`HttpFormClient.java`/`SplitInstallManager.kt`, plus `workflow_dispatch` in upstream workflows).
4. Update the table in this file if any new custom patch is added.
5. Push `tezz-flavor` and manually trigger **Build & Publish Tezz GmsCore Release** in GitHub Actions.
