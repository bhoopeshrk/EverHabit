# EverHabit --- First Vertical Slice: Plan and Specification

**Version:** 1.0\
**Date:** 30 November 2026\
**Status:** Implemented and superseded --- this plan describes the first slice only. Later slices
(weekday schedules, streak policy, habit editing/schedule versioning, archive/restore) are
recorded in `docs/EverHabit_Streak_Slice_Verification_v1.0.md` and
`docs/EverHabit_Weekday_Edit_Archive_Verification_v1.0.md`; per-story status is in the
implementation backlog. Statements below such as "Weekdays not implemented in the slice" are
historical to this slice, not current repository state.\
**Parent documents:** EverHabit PRD v1.0; EverHabit SAD v1.0; EverHabit API & Domain Specification v1.0; EverHabit Database Design v1.0; EverHabit UI/UX Specification v1.0; everhabit_design_system.md; EverHabit Implementation Backlog v1.0; EverHabit Technical Spike v1.0

------------------------------------------------------------------------

## 1. Purpose

This document scopes the first end-to-end slice of EverHabit. It exists so that the first
production code is reviewable against a fixed contract instead of an implied one. The slice is a
vertical cut through every layer (Compose UI -> ViewModel -> use case -> repository -> Room +
encrypted SQLite), not a horizontal scaffold.

The slice is deliberately small. Its job is to prove that the architecture, the encryption
boundary, the navigation shape, and the design tokens all work together on API 26 and current
Android, before streaks, schedules, reminders, or backup are added.

Nothing in this document overrides the parent specifications. Where the slice narrows a parent
specification, the narrowing is listed explicitly in section 3.

------------------------------------------------------------------------

## 2. Slice Scope

| In scope | Out of scope |
| --- | --- |
| Create a `BINARY` habit with a daily schedule and a start date | Numeric, count, and duration tracking |
| Persist habit, schedule version, and check-in rows in the encrypted database | Streaks, tolerance, skip policy, missed-occurrence derivation |
| Dashboard listing habits scheduled for the current local date | Schedule editing, schedule versioning, archive, restore |
| Complete and undo a check-in for today | Reminders, notifications, widgets, wear, calendar, insights, settings |
| Habit details summary for a single habit | Backup, restore, CSV import/export, onboarding |
| Empty, loading, content, and error states | Categories, goals, achievements |
| Light and dark Botanical Bento themes | Multi-language support beyond default resources |

The slice ends when a user can create `Drink water`, see it on the dashboard, mark it complete,
undo it, and find the same state after killing and relaunching the app --- with the database
encrypted on disk.

------------------------------------------------------------------------

## 3. Fixed Decisions and Explicit Deviations

Decisions taken during design review. Each is a deliberate narrowing, not an oversight.

| # | Decision | Rationale |
| --- | --- | --- |
| D1 | Only three screens: Dashboard, Create Habit, Habit Details | The remaining destinations would be dead tabs; the backlog forbids shipping empty surfaces |
| D2 | No bottom navigation in the slice | Navigation with two or three live destinations does not justify a five-destination bar |
| D3 | No seven-day strip or streak badge | Both require occurrence history and streak semantics that are explicitly out of scope |
| D4 | No tolerance callout, skip action, reminders, or archive controls | Behaviour still unresolved (`SkippedOccurrenceBehavior`) or unimplemented |
| D5 | Create Habit is condensed to name + start date; `Binary` and `Daily` are shown as fixed summaries | Avoids shipping disabled controls for features that do not exist |
| D6 | Empty state offers only `Create a habit` | There is no Habits screen to link to yet |
| D7 | Theme follows the system setting; both schemes are implemented | The design system is dark-first, but forcing dark mode was never approved as product behaviour |
| D8 | The dashboard heading uses the draft label `Daily Pulse` | Matches the approved visual reference; the navigation destination is still "Dashboard" per the UI/UX spec |
| D9 | `TrackingType` keeps all four values in the domain enum; only `BINARY` may be created | Preserves the parent contract without implying untested behaviour |
| D10 | `MISSED` is derived, never persisted in the slice | Matches the preferred option in the API & Domain Specification; no reconciliation logic is needed yet |

The Stitch project (`projects/5157730515532234463`) is treated as **draft visual reference only**.
Its screens assert that "skips keep streaks" and that skipped days preserve streaks without using
tolerance; that policy is unapproved and the slice does not implement skip at all. Brand sign-off
remains open.

------------------------------------------------------------------------

## 4. Module Structure

Six Gradle modules. Boundaries exist to keep the domain pure, not to maximise module count.

```mermaid
graph TD
    APP[":app"] --> F1[":feature:today"]
    APP --> F2[":feature:habit"]
    APP --> CORE[":core:designsystem"]
    APP --> DATA[":data"]
    APP --> DOMAIN[":domain"]
    F1 --> DOMAIN
    F1 --> CORE
    F2 --> DOMAIN
    F2 --> CORE
    DATA --> DOMAIN
    CORE --> DOMAIN
```

| Module | Type | Responsibility |
| --- | --- | --- |
| `:app` | `com.android.application` | Hilt application, single activity, navigation host, database-failure surface |
| `:core:designsystem` | `com.android.library` | Botanical Bento theme, colour roles, type scale, spacing, shapes, shared components |
| `:domain` | `org.jetbrains.kotlin.jvm` | Models, value classes, validation, ports, use cases. No Android imports |
| `:data` | `com.android.library` | Room entities, DAO, migrations, mappers, repository implementations, key storage |
| `:feature:today` | `com.android.library` | Dashboard screen, ViewModel, UI state |
| `:feature:habit` | `com.android.library` | Create and Details screens, ViewModels, UI state |

Dependency rule enforced in review and by the build graph: `domain` imports nothing from Android,
Room, or SQLCipher; `data` implements interfaces declared in `domain`; features never touch Room.

------------------------------------------------------------------------

## 5. Domain Contracts (slice subset)

Names follow the API & Domain Specification. Where a type is narrowed, the narrowing is in the
comment.

```kotlin
@JvmInline value class HabitId(val value: String)
@JvmInline value class ScheduleId(val value: String)
@JvmInline value class CheckInId(val value: String)

data class Habit(
    val id: HabitId,
    val name: String,
    val description: String?,      // always null in the slice
    val trackingType: TrackingType,
    val unit: String?,             // always null in the slice
    val categoryId: String?,       // always null in the slice
    val archived: Boolean,         // always false in the slice
    val createdAt: Instant,
    val updatedAt: Instant,
)

sealed interface Recurrence {
    data object Daily : Recurrence
    // Weekdays and Custom are declared by the parent spec; not implemented in the slice.
}

data class HabitSchedule(
    val id: ScheduleId,
    val habitId: HabitId,
    val recurrence: Recurrence,
    val effectiveFrom: LocalDate,
    val effectiveUntilExclusive: LocalDate?,   // always null in the slice
)

enum class TrackingType { BINARY, NUMERICAL, COUNT, DURATION }

enum class CheckInStatus { COMPLETED, SKIPPED }

data class CheckIn(
    val id: CheckInId,
    val habitId: HabitId,
    val scheduleId: ScheduleId?,
    val occurrenceDate: LocalDate,
    val status: CheckInStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
)
```

### 5.1 Ports

```kotlin
interface HabitRepository {
    fun observeActiveHabits(): Flow<List<Habit>>
    suspend fun getHabit(id: HabitId): Habit?
}

interface ScheduleRepository {
    suspend fun getScheduleForDate(habitId: HabitId, date: LocalDate): HabitSchedule?
    suspend fun createDailySchedule(habitId: HabitId, from: LocalDate): ScheduleId
}

interface CheckInRepository {
    fun observeCheckInsForDate(date: LocalDate): Flow<List<CheckIn>>
    fun observeCheckIn(habitId: HabitId, date: LocalDate): Flow<CheckIn?>
    suspend fun upsertCompleted(habitId: HabitId, date: LocalDate, at: Instant): CheckInId
    suspend fun deleteForOccurrence(habitId: HabitId, date: LocalDate)
}

interface IdProvider { fun newId(): String }
interface TimeProvider { fun now(): Instant; fun today(): LocalDate }
```

`TimeProvider` is a port so that tests control "today" and so that the domain never calls
`LocalDate.now()` or `System.currentTimeMillis()` directly.

### 5.2 Use cases

| Use case | Contract |
| --- | --- |
| `CreateBinaryHabit` | `suspend operator fun invoke(name: String, startDate: LocalDate): Result<HabitId>` — trims name, rejects blank, rejects name longer than 120 characters, writes habit + daily schedule in one transaction, returns typed validation failure otherwise |
| `ObserveTodayHabits` | `operator fun invoke(date: LocalDate): Flow<List<TodayHabit>>` — active habits whose current schedule covers `date`, joined with the check-in for that occurrence |
| `ObserveHabitDetails` | `operator fun invoke(id: HabitId, date: LocalDate): Flow<HabitDetails?>` |
| `CompleteHabit` | `suspend operator fun invoke(habitId: HabitId, date: LocalDate): Result<Unit>` — idempotent |
| `UndoCheckIn` | `suspend operator fun invoke(habitId: HabitId, date: LocalDate): Result<Unit>` — idempotent |

`TodayHabit` is a read model: `habit`, `schedule`, `checkIn: CheckIn?`, `isScheduledToday: Boolean`.

Validation lives in the domain. The UI may pre-validate to avoid a round trip, but the domain
result is authoritative.

------------------------------------------------------------------------

## 6. Persistence (schema version 1)

Room schema version 1, exported to `schemas/`. SQLCipher provides the encryption; the schema itself
is ordinary Room.

### 6.1 Tables

```sql
CREATE TABLE habits (
    id            TEXT    NOT NULL PRIMARY KEY,
    name          TEXT    NOT NULL,
    description   TEXT,
    tracking_type TEXT    NOT NULL,
    unit          TEXT,
    category_id   TEXT,
    is_archived   INTEGER NOT NULL DEFAULT 0,
    created_at    INTEGER NOT NULL,
    updated_at    INTEGER NOT NULL,
    deleted_at    INTEGER
);

CREATE TABLE habit_schedules (
    id            TEXT    NOT NULL PRIMARY KEY,
    habit_id      TEXT    NOT NULL REFERENCES habits(id) ON DELETE CASCADE,
    schedule_type TEXT    NOT NULL,
    schedule_config TEXT  NOT NULL,
    effective_from DATE   NOT NULL,
    effective_until_exclusive DATE,
    created_at    INTEGER NOT NULL
);

CREATE TABLE check_ins (
    id               TEXT    NOT NULL PRIMARY KEY,
    habit_id         TEXT    NOT NULL REFERENCES habits(id) ON DELETE CASCADE,
    schedule_id      TEXT             REFERENCES habit_schedules(id) ON DELETE SET NULL,
    occurrence_date  TEXT    NOT NULL,
    status           TEXT    NOT NULL,
    numeric_value    REAL,
    count_value      INTEGER,
    duration_seconds INTEGER,
    note             TEXT,
    created_at       INTEGER NOT NULL,
    updated_at       INTEGER NOT NULL
);

CREATE UNIQUE INDEX index_check_ins_habit_occurrence
    ON check_ins(habit_id, occurrence_date);
CREATE INDEX index_habit_schedules_habit_range
    ON habit_schedules(habit_id, effective_from, effective_until_exclusive);
```

### 6.2 Storage rules

- Occurrence dates are local dates stored as ISO `yyyy-MM-dd` text. Timestamps are epoch
  milliseconds. Dates never round-trip through a UTC instant.
- `effective_from` is inclusive, `effective_until_exclusive` is exclusive and nullable.
- One check-in per habit per occurrence is enforced by the unique index, not only by UI state.
- Deleting a habit cascades to its schedules and check-ins; `deleted_at` exists for future sync but
  is not written by the slice.
- Currency of "today" comes from `TimeProvider`, never from the database.

### 6.3 Encryption integration

The database passphrase comes from the Phase 0 spike contract: 32 random bytes wrapped by a
non-exportable AndroidKeyStore AES-256-GCM key, with only IV and ciphertext persisted.

- If the Keystore key is missing, the envelope is missing, or unwrapping fails, the app shows an
  explicit database-unavailable surface. It must not create an empty database, delete the existing
  file, or silently re-key.
- The exact library and version, plus the accepted residual risks, are recorded in
  `spikes/encryption/RESULTS.md`. Implementation copies the validated open path; it does not
  re-invent it.

------------------------------------------------------------------------

## 7. UI Specification

### 7.1 Navigation

Single activity, Compose Navigation, three destinations:

```
dashboard  ->  create        (FAB / empty-state action)
dashboard  ->  details/{id}  (tap on habit row)
details    ->  dashboard     (back)
create     ->  dashboard     (save success or cancel)
```

No bottom bar, no drawer, no deep links in this slice.

### 7.2 Screens

| Screen | Content | States |
| --- | --- | --- |
| Dashboard | Date eyebrow (mono, `EEE · d MMM`), heading `Daily Pulse`, settled/total hero, habit rows, FAB | loading, empty, content, error |
| Create Habit | Name field, fixed `Binary` summary, fixed `Daily` summary, start date field (today by default), Cancel / Save | idle, invalid name, saving, save error |
| Habit Details | Name, `Binary · Daily`, start date, today status, primary Complete/Undo button, back | loading, content, not-found, error |

Habit row content: name, `Binary · Daily`, and a status affordance that pairs an icon with text
(`Settled`, `Not recorded yet`). Status is never conveyed by colour alone.

### 7.3 Visual direction

Tokens come from `docs/everhabit_design_system.md` and the Stitch design-system asset: Deep Canopy
dark surfaces, mint primary, amber secondary, 4/8 px spacing grid, 24 px bento tile radius, 48 dp
targets, Fraunces for headings, Plus Jakarta Sans for body/labels, JetBrains Mono for the date
eyebrow and numeric metrics.

Fonts are bundled as application resources (OFL licensed). They are not currently in the
repository and must be added with their licence text.

### 7.4 Accessibility

- Every interactive target is at least 48 dp.
- Every icon-only control has a content description.
- Status text is readable by TalkBack in the form "Drink water, Settled" / "Drink water, Not
  recorded yet".
- Copy is supportive: `Not recorded yet`, `Settled`. No `Failed`, `Missed`, or shaming language.
- Full accessibility audit is out of scope for the slice; the above are the minimums enforced now.

------------------------------------------------------------------------

## 8. Acceptance Criteria

Each item must be demonstrated on an API 26 emulator and a current API emulator.

| # | Criterion |
| --- | --- |
| A1 | Fresh install opens Dashboard with the empty state and a `Create a habit` action |
| A2 | Creating `Drink water` with start date today adds it to Dashboard immediately |
| A3 | Completing the habit shows `Settled` and the hero counts `1 of 1` settled |
| A4 | Undo restores `Not recorded yet` and the hero counts `0 of 1` |
| A5 | Force-stop and relaunch preserves the habit and its check-in state |
| A6 | A habit whose start date is tomorrow is absent from today's dashboard and appears on its start date |
| A7 | A blank or whitespace-only name is rejected inline without writing a row |
| A8 | Completing the same habit twice does not create a duplicate check-in row |
| A9 | The database file contains no plaintext SQLite header and no plaintext habit name |
| A10 | Deleting the Keystore key produces the database-unavailable surface, not an empty dashboard |
| A11 | Domain unit tests cover creation validation, schedule selection, and idempotent check-in |
| A12 | Compose UI tests cover the empty state, creation flow, and complete/undo happy path |
| A13 | No network permission, no analytics dependency, and no Google Play Services dependency in the merged manifest |

---

## 9. Implementation Order

1. **Toolchain and repository baseline.** Git baseline commit, worktree for the spike, JDK/SDK
   wiring, Gradle wrapper, version catalog, root build files.
2. **Phase 0 spike.** TS-01, TS-02, TS-03 executed per
   `docs/EverHabit_Technical_Spike_v1.0.md`; results recorded before feature work.
3. **Module skeleton.** Six modules, dependency wiring, Hilt, empty navigation host, CI-able build.
4. **Domain layer.** Models, ports, use cases, unit tests. No Android dependencies.
5. **Data layer.** Room schema v1, DAO, mappers, repositories, encrypted open path, instrumentation
   tests for constraints and encryption failure modes.
6. **Design system.** Tokens, typography, shared components, previews, light and dark.
7. **Feature: Dashboard.** ViewModel, state, list, empty and error states.
8. **Feature: Create and Details.** Create form with validation, details summary, complete/undo.
9. **End-to-end verification.** Acceptance criteria A1--A13 on both emulators; document results.
10. **Spec reconciliation.** Record any behaviour change in the parent specs and backlog, not only
    in code.

Steps 3--8 are delivered incrementally; each step must build and keep the previous steps' tests
green.

------------------------------------------------------------------------

## 10. Verification Plan

| Layer | Tooling | Covers |
| --- | --- | --- |
| Domain | JUnit 4, `kotlinx-coroutines-test`, fake clock | A11, validation boundaries, idempotency |
| Data | AndroidX Test instrumentation on device | Unique index, cascade, encryption, key-loss fail-closed, migration |
| UI | Compose UI test (`createAndroidComposeRule`) | A1--A4, A7, status text accessibility |
| Manual | Emulator, `adb` | A5, A6, A9, A10, A13, API 26 baseline |

Evidence for each item is recorded in the implementation PR description, with the device API level
and the command used.

------------------------------------------------------------------------

## 11. Deferred Decisions

These remain open and are not resolved by this slice. The slice is built so that none of them
forces a schema rewrite.

| Decision | Why it can wait |
| --- | --- |
| `SkippedOccurrenceBehavior` | Slice has no skip path; enum exists in domain only |
| Persisted vs derived `MISSED` | Slice derives nothing and persists nothing |
| `CustomScheduleRule` model | Only `Daily` is created |
| Global vs per-habit streak tolerance | No streak evaluation in the slice |
| Timezone policy (device-local vs user-selected) | Slice uses device-local `LocalDate` via `TimeProvider` |
| Encrypted SQLite library final approval | Depends on spike result, not on slice code |
| Backup KDF (Argon2id vs PBKDF2) | No backup in the slice |
| Final brand approval and logo usage | Tokens are used as draft visual direction |

------------------------------------------------------------------------

## 12. Risks

| Risk | Mitigation |
| --- | --- |
| SQLCipher native binaries and F-Droid policy | Recorded in the spike as a distribution risk; not a blocker for the slice |
| Keystore key loss makes existing data unreadable | Explicit fail-closed surface; backup feature (later) is the recovery path |
| Draft designs imply behaviour the specs have not approved | Deviations D1--D10 are explicit; no skip/streak UI is shipped |
| Bundled fonts increase APK size | Subset and licence text reviewed during design-system work |
| API 26 emulator-only evidence | Accepted for Phase 0; physical-device evidence required before stable release |

------------------------------------------------------------------------

**Change log**

| Version | Date | Change |
| --- | --- | --- |
| 1.0 | 30 November 2026 | Initial slice plan, approved scope, deviations, acceptance criteria |
