# EverHabit Vertical Slice — Verification Record

**Version:** 1.0\
**Date:** 2026-11-30\
**Scope:** Binary daily habit slice described in `docs/EverHabit_Vertical_Slice_Plan_v1.0.md`\
**Branch:** `feat/binary-daily-slice`\
**Status:** A1–A13 demonstrated on the emulator matrix; physical-device and API 36 clock-shift gaps recorded

---

## 1. Toolchain Actually Used

The first build attempt used AGP 8.13.2 / compileSdk 36. Current AndroidX artifacts
(`hilt-navigation-compose:1.4.0`, `navigation-compose:2.10.2`, Compose BOM 2026.11.01) require
compileSdk 37, and some require AGP 9.1+. The slice was moved to the AGP 9 line rather than pinning
older libraries.

| Component | Version |
| --- | --- |
| Gradle | 9.3.1 (AGP 9.1 minimum and default) |
| Android Gradle plugin | 9.1.1 |
| Kotlin | 2.2.21 (`kotlin-jvm`, Compose compiler plugin); Android modules use AGP built-in Kotlin |
| KSP | 2.3.10 (first line compatible with AGP built-in Kotlin) |
| Hilt / Dagger | 2.60.1 |
| Room | 2.8.5 |
| SQLCipher for Android | 4.20.0 (`net.zetetic:sqlcipher-android`) |
| Compose BOM | 2026.11.01 |
| compileSdk / targetSdk / minSdk | 37 / 36 / 26 |
| JDK | 17 (Gradle runtime may be newer; source and target are 17) |

Notes:

- AGP 9 built-in Kotlin removes the `org.jetbrains.kotlin.android` plugin. Applying it now fails
  configuration, so it was removed from all Android modules.
- KSP 2.2.x rejects AGP built-in Kotlin and asks for `android.builtInKotlin=false`. KSP 2.3.10
  removes that constraint; no opt-out flag is set.
- `:domain` remains a plain Kotlin/JVM module and has no Hilt dependency. Use cases are provided by
  `data/di/UseCaseModule.kt`, which keeps the domain framework-free.

---

## 2. Devices

| Device | AVD | Android | API | ABI | Role |
| --- | --- | --- | --- | --- | --- |
| API 26 baseline | `EverHabitApi26` | 8.0.0 | 26 | `x86_64` | Minimum supported level |
| Current platform | `Pixel_10` | 16 | 36 | `x86_64` | Current platform |

Only one emulator was attached during each Gradle run so the reported device is unambiguous.
The API 26 emulator was rooted to set the clock for the A6 start-date check; the API 36 image is a
production build and cannot be rooted, which limits A6 there (see §5).

---

## 3. Automated Results

Commands:

```powershell
cd .worktrees/slice
.\gradlew.bat :domain:test
.\gradlew.bat :data:connectedDebugAndroidTest `
  :feature:today:connectedDebugAndroidTest `
  :feature:habit:connectedDebugAndroidTest `
  :app:connectedDebugAndroidTest
```

| Suite | Tests | API 26 | API 36 |
| --- | ---: | --- | --- |
| `:domain:test` (JVM) | 14 | Pass | Pass (JVM, device-independent) |
| `:data` instrumentation | 6 | Pass | Pass |
| `:feature:today` Compose UI | 3 | Pass | Pass |
| `:feature:habit` Compose UI | 2 | Pass | Pass |
| `:app` UI/Keystore (A10) | 1 | Pass | Pass |
| **Instrumentation total** | **12** | **12/12** | **12/12** |

Raw JUnit XML for both runs is kept outside the repository at
`%TEMP%\opencode\slice-results-api26` and `%TEMP%\opencode\slice-results-api36`.

### 3.1 What the suites cover

| Suite | Coverage |
| --- | --- |
| Domain | Name validation (blank, whitespace, length boundary), schedule interval inclusivity, non-scheduled and future days, archived habits, completion/undo idempotency, creation transaction rollback on failure |
| Data | Encrypted round-trip across reopen, no plaintext header/name in the file, unique occurrence index for check-ins, wrong passphrase cannot read, missing envelope fails closed, tampered envelope fails closed |
| Dashboard UI | Empty state + create action, `0 of 1` → complete callback, `1 of 1` + `Settled` + `Undo` status text |
| Create UI | Blank-name inline message, typing and save callbacks, correct start-date rendering |
| App UI | Deleting the Keystore alias makes `MainActivity` render the database-unavailable surface with `reason: keystore_key_missing` |

---

## 4. Acceptance Criteria

Legend: **M** = manual on emulator, **T** = automated test, **—** = not repeated on that device.

| # | Criterion | API 26 | API 36 | Evidence |
| --- | --- | --- | --- | --- |
| A1 | Fresh install shows empty Dashboard + create action | M | M | `pm clear` + launch: `No habits yet`, `Create a habit` |
| A2 | Creating `Drink water` today adds it immediately | M | M | Dashboard showed `0 of 1 settled` and the habit |
| A3 | Completing shows `Settled` and `1 of 1` | M | M | Tap `Complete` |
| A4 | Undo restores `Not recorded yet` and `0 of 1` | M | M | Tap `Undo` |
| A5 | Force-stop + relaunch preserves habit and check-in | M | M | `am force-stop` then relaunch: `1 of 1 settled`, `Settled` |
| A6 | Tomorrow-start habit absent today, appears on start date | M | partial | API 26: absent on 30 Nov, both habits present after clock set to 1 Dec 2026. API 36: absent today; start-date leg covered by domain test + API 26 run (no root to move the clock) |
| A7 | Blank/whitespace name rejected inline, no row written | T | M | API 26: Compose + domain validation tests. API 36: three spaces + Save left the form on screen with `Give your habit a name to continue.` |
| A8 | Completing twice does not duplicate the check-in row | T | T | Domain idempotency test; data unique-index test rejects a second row for the same occurrence |
| A9 | No plaintext SQLite header or habit name in the database | M | M | `run-as ... cat databases/everhabit.db` and `-wal`; 4096-byte page, random first 16 bytes, `SQLite format 3` absent, `Drink water` absent in both files |
| A10 | Keystore key loss shows unavailable surface, not empty dashboard | T | T | `DatabaseUnavailableScreenTest` deletes the real alias after an envelope exists and launches `MainActivity`; asserts headline, explanation, and reason |
| A11 | Domain tests cover validation, schedule selection, idempotent check-in | T | T | 14 JVM tests |
| A12 | Compose UI tests cover empty state, creation, complete/undo | T | T | 5 Compose tests |
| A13 | No network permission, analytics, or Google Play Services in merged manifest | T | T | Release merged manifest and APK contain only the AndroidX-generated `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`; dependency tree has zero `play-services`/`firebase`/`analytics` matches |

A13 was checked with:

```powershell
.\gradlew.bat :app:assembleRelease :app:dependencies --configuration releaseRuntimeClasspath
# inspect app/build/intermediates/merged_manifests/release/.../AndroidManifest.xml
# aapt2 dump permissions app/build/outputs/apk/release/app-release-unsigned.apk
```

### 4.1 A10 test design caveat

The test creates the envelope and Keystore key through a throwaway `EncryptedDatabaseProvider`
instance, then writes a small file at the production database path. The alias is deleted, and the
activity is launched so the Hilt singleton initialises for the first time. The key check runs before
SQLCipher touches the file, so the file contents are irrelevant; what matters is that an envelope
exists and an installation-level database is present. The negative paths for a real encrypted file
are covered separately by the data instrumentation tests and by `spikes/encryption/RESULTS.md`.

---

## 5. Gaps and Residual Risks

| Gap | Detail | Disposition |
| --- | --- | --- |
| Physical device | Both results are emulator-only | Required before stable release, as with the encryption spike |
| A6 on API 36 | Production image cannot be rooted, so the device clock cannot be moved | Covered by domain test on the JVM and end-to-end on the rooted API 26 emulator |
| A10 scope | Simulated database file, real Keystore deletion | Intentional; real-file failure modes are covered at the data layer and in the spike |
| Timezone policy | Slice uses device-local `LocalDate`; policy is still an open product decision | Deferred per plan §11 |
| R8 | Minification is off in this slice | Shrinker/keep-rule validation is a release task |
| SQLCipher approval | Empirically supported by the spike, not yet formally approved | Open decision in `AGENTS.md` |

---

## 6. Reproduction

```powershell
# Build
.\gradlew.bat :app:assembleDebug

# JVM tests
.\gradlew.bat :domain:test

# Instrumentation (attach one emulator at a time)
.\gradlew.bat :data:connectedDebugAndroidTest `
  :feature:today:connectedDebugAndroidTest `
  :feature:habit:connectedDebugAndroidTest `
  :app:connectedDebugAndroidTest

# Manual launch
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n dev.everhabit/.MainActivity
adb exec-out run-as dev.everhabit cat databases/everhabit.db > db.bin
```

---

## 7. Version History

| Version | Date | Change |
| --- | --- | --- |
| 1.0 | 2026-11-30 | Initial slice verification record: toolchain correction, API 26 and API 36 matrices, A1–A13 evidence, gaps |
