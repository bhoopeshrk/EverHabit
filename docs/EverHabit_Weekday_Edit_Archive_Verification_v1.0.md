# EverHabit Weekday / Edit / Archive Slices — Verification Record

**Version:** 1.0\
**Date:** 2026-12-23\
**Scope:** Weekday recurrence (EH-051), habit editing with schedule versioning (EH-041, EH-052), archive and restore habit (EH-042)\
**Branches:** `feat/weekday-schedule` (`9421dc7`), `feat/schedule-versioning` (`38d101f`), `feat/archive-restore` (`900a3a2`)\
**Status:** Automated JVM and emulator checks passing on API 26; API 36 and physical-device validation remain release gates

---

## 1. What Changed

### EH-051 — Weekday schedule

- `Recurrence.Weekdays(days: Set<DayOfWeek>)` added to the sealed `Recurrence` model; an empty
  weekday set is rejected by domain validation (`require` in `init`).
- `DefaultScheduleEngine.recursOn` evaluates weekday recurrences; non-scheduled days never
  generate occurrences and therefore are never treated as missed.
- `RecurrenceCodec` persists weekdays as `schedule_type = WEEKDAYS` with config
  `{"version":1,"days":[...]}`, encoded in deterministic weekday order. No Room schema change.
- `CreateBinaryHabit` accepts a `recurrence` parameter (default `Daily`); the create-habit screen
  exposes a Daily/Weekdays picker with day chips and blocks saving with no day selected.
- Bug found by instrumented tests and fixed in the EH-041/052 slice: the codec regex used
  `[^\]]`, which the JVM accepts but Android ICU regex rejects with
  `PatternSyntaxException`. The pattern now captures greedily with escaped brackets, and an
  instrumented persistence test covers the Android path (JVM-only tests had masked this).

### EH-041 — Edit habit; EH-052 — Schedule versioning

- New `UpdateHabit` use case: validates the name with the existing `HabitName` rules, trims the
  description (blank becomes `null`), preserves tracking type and archived state, and never
  touches historical check-ins.
- A schedule change appends a new `HabitSchedule` version: the latest version is closed with
  `effectiveUntilExclusive = effectiveFrom` and the new version starts at `effectiveFrom`
  (inclusive start, exclusive end). Intervals do not overlap, historical schedules remain
  queryable, and past occurrences keep their original schedule. All writes run in one
  transaction (`TransactionRunner`).
- Rule: `effectiveFrom` must be strictly after the latest version's start. Rewriting the current
  version's start is rejected without writes. Consequence: a habit created today cannot change
  schedule on the same day through the edit screen.
- Persistence: `HabitRepository.update` and `ScheduleRepository.closeVersion` ports, Room DAO
  implementations. No schema change or migration.
- UI: new `edit/{habitId}` destination reachable from Habit Details. Name, optional description,
  shared `SchedulePicker` (extracted from the create screen), and an "Applies from today — past
  history stays with its original schedule" note. Habit Details subtitle now shows the real
  tracking type and recurrence instead of a hardcoded `Binary · Daily`.
- Edit scope note: name, description, and schedule are editable. Unit/category fields exist in
  the model but have no editing UI yet; tracking-type change remains prevented (preserved).

### EH-042 — Archive and restore habit

- New `ArchiveHabit`, `RestoreHabit`, and `ObserveArchivedHabits` use cases; both transitions are
  idempotent and fail for a missing habit. Archiving only flips the `archived` flag — schedule
  and check-in history rows are preserved untouched.
- `HabitRepository.observeArchivedHabits` port with Room DAO query (`is_archived = 1`). Dashboard
  queries already filter archived habits, so an archived habit disappears from Today immediately
  and returns on restore.
- Habit Details offers `Archive habit` with explanatory copy; an archived habit shows its
  history/progress but no check-in actions, plus `Restore habit`.
- Settings gains an `Archived habits` card listing archived habits with a per-row `Restore`
  action and a `No archived habits.` empty state.

## 2. Devices

| Device | AVD | Android | API | ABI | Role |
| --- | --- | --- | --- | --- | --- |
| API 26 baseline | `EverHabitApi26` | 8.0.0 | 26 | `x86_64` | Minimum supported level |

Only API 26 was run for these slices. The API 36 (`Pixel_10`) run from the streak slice was not
repeated; only one emulator was attached during each instrumentation run.

## 3. Automated Results

JVM/unit tests (device-independent):

| Suite | Tests | Result |
| --- | ---: | --- |
| `:domain:test` | 63 | Pass |
| `:data:testDebugUnitTest` (recurrence codec) | 5 | Pass |

Instrumentation on `EverHabitApi26` (API 26), run per slice in its worktree:

| Suite | Tests | Result |
| --- | ---: | --- |
| `:data` instrumentation | 11 | Pass |
| `:feature:habit` instrumentation | 9 | Pass |
| `:feature:settings` instrumentation | 2 | Pass |
| `:feature:today` instrumentation | 5 | Pass |
| `:app` instrumentation | 1 | Pass |

`:app:assembleDebug` and `:app:assembleRelease` (including `lintVitalRelease`) pass.

Domain coverage added by these slices (`ScheduleEngineTest`, `UpdateHabitTest`,
`ArchiveRestoreHabitTest`, `CreateBinaryHabitTest`):

- Weekday occurrence generation on selected days only, across month boundaries, respecting
  inclusive `effectiveFrom` and exclusive `effectiveUntilExclusive`.
- Empty weekday set rejected.
- Non-scheduled weekend days are never missed; completion rate stays `1.0` with only scheduled
  occurrences counted.
- Misses either side of a non-scheduled gap concatenate and can break a streak (tolerance 1) —
  verified end-to-end through `DefaultScheduleEngine` + `DefaultStreakEngine`.
- Edit preserves tracking type, trims description, rejects blank names and missing habits
  without writes, and rejects same-day-start schedule rewrites without writes.
- Schedule change closes the old version and starts the new one without overlap; occurrences
  across the change follow each version for its interval (daily, then Mondays only).
- Archive hides from active lists and appears in the archived list; restore reverses it; both
  transitions are idempotent.

Data instrumentation adds: habit edit + schedule versioning persistence without overlap
(including the Android regex regression above) and archived/active separation.

UI instrumentation adds: weekday picker day toggling and empty-selection issue on create,
edit screen name/description rendering, schedule-history note, save callback, weekday issue
display, archived-details restore instead of check-in actions, and Settings archived restore
callback.

## 4. Acceptance Criteria

### EH-051

| Criterion | Evidence | Status |
| --- | --- | --- |
| Selected weekdays generate expected occurrences | `ScheduleEngineTest` selected-days and month-boundary cases | Implemented and tested |
| Empty weekday selection rejected | Domain `require`; create/edit picker blocks save with issue copy; UI tests | Implemented and tested |
| Non-scheduled days never treated as missed | Engine + streak integration tests (weekend gap concatenation, rate 1.0) | Implemented and tested |

### EH-041

| Criterion | Evidence | Status |
| --- | --- | --- |
| Name, description, and supported settings can be edited | `UpdateHabit` + edit screen tests | Implemented and tested (name/description/schedule; unit/category UI not yet exposed) |
| Historical check-ins remain intact | `UpdateHabit` only writes habit/schedule rows; domain tests | Implemented and tested |
| Tracking-type change prevented | `UpdateHabit` preserves existing tracking type; domain test | Implemented and tested |

### EH-052

| Criterion | Evidence | Status |
| --- | --- | --- |
| Schedule changes create a new effective version | `UpdateHabit` version-append logic; domain tests | Implemented and tested |
| Historical schedule remains queryable | Closed version retained with `effectiveUntilExclusive`; domain + Room tests | Implemented and tested |
| Effective intervals do not overlap unexpectedly | Close-at-`effectiveFrom` rule; strictly-after-start guard; engine history tests | Implemented and tested |
| Historical streak calculations remain stable | Occurrences across a version change follow each interval; shared streak engine unchanged | Implemented and tested |

### EH-042

| Criterion | Evidence | Status |
| --- | --- | --- |
| Archive hides habit from active lists | `observeActiveHabits` archived filter; domain test | Implemented and tested |
| Historical records remain available | Archive flips only the flag; details still shows progress for archived habits | Implemented and tested |
| Restore returns habit to active list | `RestoreHabit`; domain + Settings UI tests | Implemented and tested |
| Archive state reflected in dashboard queries | Dashboard reads active habits only; archived habit absent from Today | Implemented and tested |

## 5. Gaps and Open Decisions

| Item | Note |
| --- | --- |
| Physical device | All device runs are emulator-only; physical-device validation remains required before stable release. |
| API 36 | Not run for these slices; only `EverHabitApi26` was used. Re-run on `Pixel_10` before release. |
| Manual end-to-end UI walkthrough | Automated Compose/data tests passed; no separate manual screen walkthrough was recorded. |
| Same-day schedule change | A habit created today cannot change schedule the same day (strictly-after-start rule); revisit if product wants same-day edits. |
| Timezone policy | Device-local `LocalDate` continues to be used; user-selected vs device-local remains open (EH-053). |
| Midnight rollover | ViewModels capture today's date per screen; live rollover while a screen stays open is not handled. |
| Port naming vs API spec | `observeArchivedHabits`/`update`/`closeVersion` follow existing codebase port style; API spec names (`replaceScheduleFrom`) were not adopted verbatim. Reconcile if strict spec alignment is desired. |
| SQLCipher approval, backup KDF, Wear OS transport, final brand | Still open, unchanged by these slices. |

---

## 6. Version History

| Version | Date | Change |
| --- | --- | --- |
| 1.0 | 2026-12-23 | Verification record for EH-051 (`9421dc7`), EH-041/EH-052 (`38d101f`), EH-042 (`900a3a2`): JVM 68 tests, API 26 instrumentation (data 11, habit 9, settings 2, today 5, app 1), acceptance mapping, gaps |
