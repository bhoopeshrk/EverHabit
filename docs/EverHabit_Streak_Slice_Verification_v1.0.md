# EverHabit Streak Slice — Verification Record

**Version:** 1.0\
**Date:** 2026-12-23\
**Scope:** Configurable streak tolerance, neutral skip policy, derived `MISSED`, completion rate, and skip action (EH-063)\
**Branch:** `feat/streak-policy`\
**Status:** Automated JVM and emulator checks passing; physical-device validation remains a release gate

---

## 1. What Changed

- Domain streak engine (`DefaultStreakEngine`) applies consecutive missed scheduled occurrences
  against global tolerance `T`, supports all three `SkippedOccurrenceBehavior` values, and keeps
  today's unrecorded occurrence pending.
- Domain schedule engine enumerates scheduled occurrences from schedule history with inclusive
  start and exclusive end; future occurrences and non-scheduled days never affect streaks.
- Derived `MISSED` and `CompletionRate` (`completed / (completed + missed)`, skips and pending
  occurrences excluded, zero denominator yields `null`).
- `SkipHabit`, `ObserveHabitProgress`, `ObserveStreakPolicy`, and `SetStreakTolerance` use cases;
  tolerance outside `0..5` is rejected before writing.
- `SettingsRepository` implemented with encrypted-at-rest local app preferences (AndroidX
  DataStore Preferences, `datastore-preferences` 1.3.0) storing tolerance only; neutral skip
  behavior is the approved default.
- `CheckInRepository.upsertSkipped` and Room DAO queries for per-habit schedule/check-in history;
  one row per habit per occurrence is preserved when switching between `SKIPPED` and `COMPLETED`.
- Dashboard and Habit Details both read the same `ObserveHabitProgress` result and show current
  streak, tolerance used, and completion rate. Dashboard and details offer Complete / Skip / Undo
  with `Skipped` paired with text and shape (not colour alone) and `Streak preserved` copy.
- New Settings destination (`feature/settings`) exposes the global tolerance picker under
  "Habit behavior and streak tolerance" (0–5, default 1).

## 2. Devices

| Device | AVD | Android | API | ABI | Role |
| --- | --- | --- | --- | --- | --- |
| API 26 baseline | `EverHabitApi26` | 8.0.0 | 26 | `x86_64` | Minimum supported level |
| Current platform | `Pixel_10` | 16 | 36 | `x86_64` | Current platform |

Only one emulator was attached during each Gradle instrumentation run.

## 3. Automated Results

Commands run in `.worktrees/streak`:

```powershell
.\gradlew.bat :domain:test
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
.\gradlew.bat :data:connectedDebugAndroidTest `
  :feature:today:connectedDebugAndroidTest `
  :feature:habit:connectedDebugAndroidTest `
  :feature:settings:connectedDebugAndroidTest `
  :app:connectedDebugAndroidTest
```

| Suite | Tests | API 26 | API 36 |
| --- | ---: | --- | --- |
| `:domain:test` (JVM) | 44 | Pass | Pass (device-independent) |
| `:data` instrumentation | 9 | Pass | Pass |
| `:feature:today` instrumentation | 5 | Pass | Pass |
| `:feature:habit` instrumentation | 4 | Pass | Pass |
| `:feature:settings` instrumentation | 1 | Pass | Pass |
| `:app` instrumentation | 1 | Pass | Pass |

`assembleDebug` and `assembleRelease` both completed; release ran `lintVitalRelease`.

Domain coverage includes tolerance `0/1/2`, consecutive-miss breaking, completion reset, pending
today vs past missed, non-scheduled gaps, schedule history changes, future dates, misses then
completion, skips under all three policies (including neutral concatenation of misses),
retroactive check-in changes, cross-habit check-in isolation, year/month boundary, leap day,
and a DST date boundary.

Data instrumentation includes one-row skip idempotency/status transition and DataStore settings
default/persistence/corrupt-value fallback. UI instrumentation covers Skip callback, skipped
state copy, streak/tolerance/completion-rate display on Dashboard and details, and tolerance
selection in Settings.

## 4. EH-063 Acceptance Criteria

| Criterion | Evidence | Status |
| --- | --- | --- |
| Configure global tolerated missed occurrences 0–5, default 1; reject out of range | `SetStreakTolerance` tests; Settings UI test; DataStore instrumentation | Implemented and tested |
| Streak breaks when consecutive misses exceed tolerance | `StreakEngineTest` tolerance 0/1/2 cases | Implemented and tested |
| Non-scheduled days do not count | `StreakEngineTest` gap and schedule-engine cases | Implemented and tested |
| Future scheduled occurrences do not break a streak | `StreakEngineTest` future occurrence/check-in case | Implemented and tested |
| Current day's unrecorded occurrence is pending | `StreakEngineTest` pending/rollover case | Implemented and tested |
| `MISSED` derived, not persisted | Domain derivation; persisted statuses remain `COMPLETED`/`SKIPPED` | Implemented and tested |
| Schedule history respected | `ScheduleEngine` version-history test; Room history queries | Implemented and tested |
| Neutral skip semantics | `StreakEngineTest` skip cases plus UI copy/tests | Implemented and tested |
| Completion rate formula and zero-denominator rule | `CompletionRateCalculator` tests and details UI test | Implemented and tested |
| Other skip policies supported and tested | `CONSUMES_TOLERANCE` and `BREAKS_STREAK` engine tests | Implemented and tested |
| Deterministic edge-case tests | JVM tests listed above | Passing |

## 5. Gaps and Open Decisions

| Item | Note |
| --- | --- |
| Physical device | All device runs above are emulator-only; physical-device validation remains required before stable release. |
| Manual end-to-end UI walkthrough | Automated Compose tests and data tests passed; no separate manual screen walkthrough was recorded for this slice. |
| Timezone policy | Device-local `LocalDate` continues to be used; user-selected vs device-local timezone remains an open product decision. |
| SQLCipher approval | Still a candidate, not formally approved (unchanged by this slice). |
| Backup KDF and Wear OS transport | Still open (unchanged by this slice). |
| Different-screen midnight rollover | ViewModels capture today's date for the displayed occurrence; live date rollover while a screen remains open is not part of this slice. |

---

## 6. Version History

| Version | Date | Change |
| --- | --- | --- |
| 1.0 | 2026-12-23 | Initial streak slice verification record: domain/data/UI tests on API 26 and API 36, EH-063 mapping, gaps |
