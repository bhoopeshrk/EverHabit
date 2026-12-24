# EverHabit Calendar Slice — Verification Record

**Version:** 1.0\
**Date:** 2026-12-24\
**Scope:** Month calendar overview with habit filter (EH-080); date detail addendum EH-081 (v1.1)\
**Branch:** `feat/calendar-overview`\
**Status:** Automated JVM and emulator checks passing on API 26; API 36 and physical-device validation remain release gates

---

## 1. What Changed

- Domain: `ObserveMonthOverview` use case plus `MonthOverview`/`CalendarDay`/
  `CalendarOccurrence` model with derived `CalendarOccurrenceStatus`
  (`COMPLETED`, `SKIPPED`, `MISSED`, `NOT_RECORDED_YET`, `SCHEDULED_FUTURE`).
  Occurrences are enumerated through the shared `ScheduleEngine` over each habit's full
  schedule history, so weekday recurrences and schedule-version intervals behave exactly as in
  streak calculations. Past unrecorded occurrences are derived `MISSED`; today's unrecorded
  occurrence is `NOT_RECORDED_YET`; non-scheduled days have no occurrences. Archived habits are
  excluded (active habits only).
- Persistence ports: `ScheduleRepository.observeAllSchedules()` and
  `CheckInRepository.observeCheckInsBetween(from, untilExclusive)` with Room DAO queries. No
  schema change or migration.
- New `feature/calendar` module and `calendar` navigation destination, reachable from the
  Dashboard header. Month navigation (previous/next month, jump-to-today when away from the
  current month), a habit filter (All habits or one habit), a shape-coded legend, and a
  Monday-first month grid with today highlighted.
- Status is never colour alone: filled circle (completed), rotated square outline (skipped),
  horizontal bar (missed), hollow circle (not recorded yet), hollow rounded square (scheduled
  future), documented in the on-screen legend. Every cell carries an accessible text
  description such as "Monday 5 January 2026: Drink water: Completed"; non-scheduled days read
  "No habits scheduled".
- Out of scope here: date detail (EH-081) and check-in history editing (EH-064). Cells are
  display-only in this slice.

## 2. Devices

| Device | AVD | Android | API | ABI | Role |
| --- | --- | --- | --- | --- | --- |
| API 26 baseline | `EverHabitApi26` | 8.0.0 | 26 | `x86_64` | Minimum supported level |

Only API 26 was run. Only one emulator was attached during the instrumentation run.

## 3. Automated Results

Commands run in `.worktrees/calendar`:

```powershell
.\gradlew.bat :domain:test :data:testDebugUnitTest `
  :app:assembleDebug :app:assembleRelease
.\gradlew.bat :feature:calendar:connectedDebugAndroidTest `
  :feature:habit:connectedDebugAndroidTest `
  :feature:today:connectedDebugAndroidTest `
  :data:connectedDebugAndroidTest `
  :app:connectedDebugAndroidTest
```

| Suite | Tests | Result |
| --- | ---: | --- |
| `:domain:test` (JVM) | 67 | Pass |
| `:data:testDebugUnitTest` (JVM) | 5 | Pass |
| `:feature:calendar` instrumentation | 3 | Pass |
| `:feature:habit` instrumentation | 9 | Pass |
| `:feature:today` instrumentation | 5 | Pass |
| `:data` instrumentation | 12 | Pass |
| `:app` instrumentation | 1 | Pass |

`assembleDebug` and `assembleRelease` (including `lintVitalRelease`) pass.

Domain coverage (`ObserveMonthOverviewTest`): completed/skipped/missed/not-recorded-yet/future
derivation, non-scheduled days empty, schedule-version change applying per interval inside the
month, archived habits excluded, empty month still returning every day.

Data instrumentation adds month-range queries: `observeAllSchedules` returns every habit's
versions and `observeCheckInsBetween` returns only in-range rows (exclusive upper bound).

UI instrumentation (`CalendarScreenTest`): month label rendering, accessible day descriptions
for completed/not-recorded/non-scheduled days, next-month callback, habit filter callbacks.

## 4. EH-080 Acceptance Criteria

| Criterion | Evidence | Status |
| --- | --- | --- |
| Month navigation works | `CalendarViewModel` previous/next/today; UI test | Implemented and tested |
| Completed, skipped, missed, non-scheduled states distinguishable | Shape-coded glyphs + legend; derived statuses in domain tests | Implemented and tested |
| Status not communicated by colour alone | Distinct shapes per status plus textual cell descriptions | Implemented and tested |
| Calendar cells expose accessible descriptions | `clearAndSetSemantics` content descriptions; UI test asserts exact strings | Implemented and tested |

UI specification additions also covered: habit filter (All habits / per-habit chips).

## 5. Gaps and Open Decisions

| Item | Note |
| --- | --- |
| Physical device / API 36 | Emulator API 26 only; both remain release gates. |
| Manual UI walkthrough | Automated tests only; no manual screen walkthrough recorded. |
| Date detail (EH-081) | Not in this slice; cells are not tappable yet. |
| History editing (EH-064) | Blocked on date detail surface. |
| Timezone policy (EH-053) | Device-local `LocalDate` continues; open product decision. |
| Midnight rollover | ViewModel captures today at construction; live rollover not handled. |
| Many-habit months | Cells show one glyph per scheduled habit; very habit-dense days may overflow visually (descriptions remain complete). Revisit with EH-081. |

---

## 6. Version History

| Version | Date | Change |
| --- | --- | --- |
| 1.0 | 2026-12-24 | Initial calendar slice verification record: domain/data/UI tests on API 26, EH-080 mapping, gaps |
| 1.1 | 2026-12-24 | EH-081 date detail addendum (below) |
| 1.2 | 2026-12-24 | EH-064 history editing addendum (Section 8) |

## 7. EH-081 Date Detail Addendum (v1.1)

Calendar day cells are tappable and open a date detail screen
(`calendar-day/{date}`) listing the selected date's scheduled occurrences. Rows reuse the
domain-derived statuses from `ObserveMonthOverview` (the ViewModel only selects the requested
day) and open Habit Details. Non-scheduled dates show "No habits scheduled on this date." with
supportive copy and no missed/failure framing.

| Criterion | Evidence | Status |
| --- | --- | --- |
| Selecting a date shows relevant scheduled occurrences | `CalendarDayViewModel` over `ObserveMonthOverview`; UI tests | Implemented and tested |
| User can open habit details | Occurrence row tap + accessible description; UI test | Implemented and tested |
| Non-scheduled dates not represented as failures | Neutral empty state; UI test asserts no "Missed" copy | Implemented and tested |

Re-run for v1.1: JVM suites unchanged (domain 67, data unit 5, all pass); debug/release builds
pass; connected tests pass on `EverHabitApi26` — calendar 6 (3 overview + 1 day-tap + 2 date
detail), habit 9, today 5, settings 2, data 12, app 1. Gaps from §5 unchanged except date
detail, which is now implemented; history editing (EH-064) remains the follow-up.

## 8. EH-064 History Editing Addendum (v1.2)

Date detail now offers edit actions per occurrence: completed offers Undo; skipped offers
Complete/Undo; missed offers Mark completed/Skip; not-recorded-yet offers Complete/Skip;
future scheduled occurrences are read-only. Semantics for the underlying row are unchanged
(one row per habit occurrence, idempotent upserts).

New domain guard `EditHistoricalCheckIn` validates before writing: habit exists, date is not in
the future, and the date is a scheduled occurrence under the covering schedule version
(evaluated through the shared `ScheduleEngine`). Invalid edits fail without writes and surface
"Could not update this check-in. Nothing was changed." in date detail. Streak and
completion-rate read models are flow-driven, so edits propagate to Dashboard, Habit Details,
and Calendar without recomputation code in UI layers.

| Criterion | Evidence | Status |
| --- | --- | --- |
| User can edit or remove a historical check-in | `EditHistoricalCheckIn` COMPLETE/SKIP/UNDO; date-detail action buttons; domain + UI tests | Implemented and tested |
| Affected streak/insight calculations update | Shared `ObserveHabitProgress` flows read the same rows; no UI-side math | Implemented and tested (via shared flows) |
| Changes are transactional | Repository upserts/removal run in Room transactions; validation precedes writes | Implemented and tested |

Re-run for v1.2: JVM domain 74 (7 new `EditHistoricalCheckInTest` cases), data unit 5, all
pass; debug/release builds pass; connected tests pass on `EverHabitApi26` — calendar 8
(6 prior + complete/skip actions + future read-only), habit 9, today 5, settings 2, data 12,
app 1. Gaps from §5 stand except EH-064, now implemented.
