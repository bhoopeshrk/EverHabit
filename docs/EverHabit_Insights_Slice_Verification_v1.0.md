# EverHabit Insights Slice — Verification Record

**Version:** 1.0\
**Date:** 2026-12-24\
**Scope:** Completion rate, streak summaries, weekly/monthly summaries (EH-090, EH-091, EH-092)\
**Branch:** `feat/insights`\
**Status:** Automated JVM and emulator checks passing on API 26; API 36 and physical-device validation remain release gates

---

## 1. What Changed

- Domain: `ObserveInsightsOverview` use case plus `InsightsOverview`/`HabitInsight` models.
  For each active habit it computes, through the shared engines only: current/longest streak
  (`StreakEngine`), all-time completion rate, current-ISO-week rate (Monday..Sunday containing
  the evaluation date), and current-calendar-month rate (`CompletionRateCalculator`).
- Approved rate semantics preserved everywhere: `completed / (completed + missed)` through the
  evaluation date; skipped days, today's unrecorded occurrence (pending), and future
  occurrences never enter the denominator; zero denominator yields no rate. Period boundaries
  are explicit local dates and are displayed on screen.
- New `feature/insights` module and `insights` destination, reachable from the Dashboard
  header. Per-habit cards show current streak (or "No active streak"), longest streak, and
  textual all-time/weekly/monthly completion rates with settled counts. There is no chart to
  misread: every number is text, and the periods card explains denominators and exclusions.
- No new Room schema, migration, or repository port: check-in history is read through the
  existing `observeCheckInsBetween` port bounded by the earliest schedule version.

## 2. Devices

| Device | AVD | Android | API | ABI | Role |
| --- | --- | --- | --- | --- | --- |
| API 26 baseline | `EverHabitApi26` | 8.0.0 | 26 | `x86_64` | Minimum supported level |

Only API 26 was run. Only one emulator was attached during the instrumentation run.

## 3. Automated Results

| Suite | Tests | Result |
| --- | ---: | --- |
| `:domain:test` (JVM) | 78 | Pass |
| `:data:testDebugUnitTest` (JVM) | 5 | Pass |
| `:feature:insights` instrumentation | 2 | Pass |
| `:feature:calendar` instrumentation | 8 | Pass |
| `:feature:today` instrumentation | 5 | Pass |
| `:feature:habit` instrumentation | 9 | Pass |
| `:feature:settings` instrumentation | 2 | Pass |
| `:data` instrumentation | 12 | Pass |
| `:app` instrumentation | 1 | Pass |

Debug and release builds (including `lintVitalRelease`) pass.

Domain coverage (`ObserveInsightsOverviewTest`): ISO-week and calendar-month boundaries around
the evaluation date; all-time/weekly/monthly rates with skipped days excluded and pending today
excluded; weekly rate counting only the current week; streak through the shared engine
(neutral skip, tolerance break); archived habits excluded.

UI coverage (`InsightsScreenTest`): habit name, current/longest streak text, period labels,
all-time and monthly percentage text, "not enough history yet" for an empty week, and the
no-habits empty state.

## 4. Acceptance Criteria

### EH-090

| Criterion | Evidence | Status |
| --- | --- | --- |
| Completion percentage uses scheduled opportunities as denominator | Approved semantics: completed / (completed + missed); skips excluded — `CompletionRateCalculator` via `ObserveInsightsOverview` | Implemented and tested |
| Skipped/missed semantics follow approved policy | Domain tests (neutral skip, derived missed, pending today) | Implemented and tested |
| Period boundaries are explicit | ISO week and calendar month in model + on-screen period card | Implemented and tested |

### EH-091

| Criterion | Evidence | Status |
| --- | --- | --- |
| Current and longest streak use the shared streak engine | `StreakEngine` via `ObserveInsightsOverview`; same engine as Dashboard/Details | Implemented and tested |
| Dashboard and details display consistent values | All screens read the same engine/policy; no screen-side math | Implemented and tested |

### EH-092

| Criterion | Evidence | Status |
| --- | --- | --- |
| Summary computed locally | Domain use case over local Room/DataStore flows | Implemented and tested |
| Date boundaries follow the approved timezone policy | Local dates (device-local, EH-053 still open); ISO week + calendar month boundaries in domain | Implemented and tested |
| Chart has a textual equivalent | No chart: all summaries are text with counts | Implemented and tested |

## 5. Gaps and Open Decisions

| Item | Note |
| --- | --- |
| Physical device / API 36 | Emulator API 26 only; both remain release gates. |
| Manual UI walkthrough | Automated tests only; no manual screen walkthrough recorded. |
| Dashboard header density | Insights/Calendar/Settings now share the header row; revisit with the adaptive shell (EH-070). |
| Timezone policy (EH-053) | Period boundaries use device-local dates until the policy decision lands. |
| Midnight rollover | ViewModel captures today at construction; live rollover not handled. |

---

## 6. Version History

| Version | Date | Change |
| --- | --- | --- |
| 1.0 | 2026-12-24 | Initial insights slice verification record: domain/data/UI tests on API 26, EH-090/091/092 mapping, gaps |
