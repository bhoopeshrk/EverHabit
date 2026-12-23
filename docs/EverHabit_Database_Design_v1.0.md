# EverHabit --- Database Design Document

**Version:** 1.0\
**Date:** 23 November 2026\
**Status:** Logical design proposal\
**Parent documents:** EverHabit PRD v1.0; EverHabit SAD v1.0

------------------------------------------------------------------------

## 1. Purpose

This document defines the proposed local database model for EverHabit.
It establishes entities, relationships, data ownership, constraints,
indexing, time handling, migration expectations, and future
synchronization readiness.

This is a logical design. Exact SQL DDL and Room annotations should be
finalized after the encrypted SQLite technical spike.

## 2. Database Principles

-   Local-first; no server is required for MVP.
-   Encrypted database at rest.
-   UUID primary identifiers.
-   Preserve historical records.
-   Separate habit definition, schedule, and occurrence history.
-   Use transactions for multi-record operations.
-   Store occurrence dates separately from event timestamps.
-   Avoid destructive schema migrations.
-   Keep database entities separate from domain models.
-   Prepare stable identifiers and deletion metadata for future sync.

## 3. Database Technology

Proposed: - Room as the Android persistence abstraction. - Encrypted
SQLite implementation, subject to technical validation. - DataStore for
non-relational app preferences. - Database migrations tested across
every supported schema version.

The selected encryption integration must be compatible with API 26,
Room, F-Droid builds, GPL-3.0-or-later distribution, and the chosen
Android toolchain.

## 4. Entity Relationship Overview

``` mermaid
erDiagram
    CATEGORY ||--o{ HABIT : categorizes
    HABIT ||--o{ HABIT_SCHEDULE : has
    HABIT ||--o{ CHECK_IN : records
    HABIT ||--o{ REMINDER : configures
    HABIT ||--o{ HABIT_GOAL : defines
    HABIT ||--o{ ACHIEVEMENT_PROGRESS : earns
    ACHIEVEMENT ||--o{ ACHIEVEMENT_PROGRESS : tracks
    HABIT {
        UUID id PK
        string name
        string description
        string tracking_type
        string unit
        UUID category_id FK
        boolean is_archived
        datetime created_at
        datetime updated_at
        datetime deleted_at
    }
    CATEGORY {
        UUID id PK
        string name
        datetime created_at
        datetime updated_at
    }
    HABIT_SCHEDULE {
        UUID id PK
        UUID habit_id FK
        string schedule_type
        string schedule_config
        date effective_from
        date effective_until
        datetime created_at
    }
    CHECK_IN {
        UUID id PK
        UUID habit_id FK
        UUID schedule_id FK
        date occurrence_date
        string status
        decimal numeric_value
        integer count_value
        integer duration_seconds
        string note
        datetime created_at
        datetime updated_at
    }
    REMINDER {
        UUID id PK
        UUID habit_id FK
        string local_time
        string days_config
        boolean enabled
    }
    HABIT_GOAL {
        UUID id PK
        UUID habit_id FK
        string goal_type
        decimal target_value
        string period
    }
    ACHIEVEMENT {
        UUID id PK
        string code
        string title
        string description
    }
    ACHIEVEMENT_PROGRESS {
        UUID id PK
        UUID achievement_id FK
        UUID habit_id FK
        datetime earned_at
    }
```

## 5. Entity Definitions

### 5.1 Habit

Represents the enduring definition of a habit.

  -------------------------------------------------------------------------
  Field            Suggested type                 Required Notes
  ---------------- ----------------- --------------------- ----------------
  id               UUID text                           Yes Primary key

  name             TEXT                                Yes User-visible
                                                           name

  description      TEXT                                 No Optional
                                                           description

  tracking_type    TEXT/enum                           Yes BINARY,
                                                           NUMERICAL,
                                                           COUNT, DURATION

  unit             TEXT                                 No e.g. pages,
                                                           litres, minutes

  category_id      UUID text                            No Optional
                                                           category

  is_archived      INTEGER/boolean                     Yes Default false

  created_at       INTEGER timestamp                   Yes Creation instant

  updated_at       INTEGER timestamp                   Yes Last
                                                           modification
                                                           instant

  deleted_at       INTEGER timestamp                    No Future sync
                                                           tombstone; null
                                                           when active
  -------------------------------------------------------------------------

Rules: - Archiving does not delete history. - A habit's tracking type
should not be changed in a way that makes historical values
uninterpretable. If type changes are allowed, define conversion and
history display rules. - Name and description are user data and must not
be logged.

### 5.2 Category

  Field        Suggested type        Required Notes
  ------------ ------------------- ---------- -----------------------
  id           UUID text                  Yes Primary key
  name         TEXT                       Yes User-defined category
  created_at   INTEGER timestamp          Yes Creation instant
  updated_at   INTEGER timestamp          Yes Modification instant

Category deletion behavior must be explicit. Recommended initial
behavior: deleting a category sets affected habits' category to null
rather than deleting the habits.

### 5.3 HabitSchedule

Represents a schedule version that applies during a date interval.

  -------------------------------------------------------------------------
  Field             Suggested type                Required Notes
  ----------------- ---------------- --------------------- ----------------
  id                UUID text                          Yes Primary key

  habit_id          UUID text                          Yes Foreign key

  schedule_type     TEXT/enum                          Yes DAILY, WEEKDAYS,
                                                           CUSTOM

  schedule_config   TEXT                               Yes Versioned
                                                           serialized
                                                           recurrence
                                                           configuration

  effective_from    DATE text                          Yes Inclusive local
                                                           date

  effective_until   DATE text                           No Inclusive or
                                                           explicitly
                                                           defined
                                                           exclusive
                                                           boundary

  created_at        INTEGER                            Yes Creation instant
                    timestamp                              
  -------------------------------------------------------------------------

Important: - Define interval boundary semantics consistently.
Recommended: `effective_from` inclusive and `effective_until`
exclusive. - Do not overwrite old schedule versions when a schedule
changes. - Ensure there is no unintended overlap between active schedule
versions for the same habit. - The schedule configuration format must be
versioned.

### 5.4 CheckIn

Represents a user's record for a scheduled occurrence.

  --------------------------------------------------------------------------
  Field              Suggested type                Required Notes
  ------------------ ---------------- --------------------- ----------------
  id                 UUID text                          Yes Primary key

  habit_id           UUID text                          Yes Foreign key

  schedule_id        UUID text                           No Schedule version
                                                            used for
                                                            occurrence

  occurrence_date    DATE text                          Yes Local date, not
                                                            UTC instant

  status             TEXT/enum                          Yes COMPLETED,
                                                            SKIPPED (MISSED derived)

  numeric_value      REAL/decimal                        No Numerical habit
                     representation                         value

  count_value        INTEGER                             No Count-based
                                                            value

  duration_seconds   INTEGER                             No Duration-based
                                                            value

  note               TEXT                                No Optional private
                                                            note

  created_at         INTEGER                            Yes Event instant
                     timestamp                              

  updated_at         INTEGER                            Yes Last edit
                     timestamp                              instant
  --------------------------------------------------------------------------

Recommended initial uniqueness: - Unique `(habit_id, occurrence_date)`
if the product defines one occurrence per habit per local date. - If
custom schedules permit multiple occurrences on one date, introduce a
stable occurrence identifier and use `(habit_id, occurrence_id)`
instead.

Do not use a timestamp as the occurrence identity.

Status semantics: - `COMPLETED`: the user recorded completion. -
`MISSED`: the scheduled opportunity passed without completion. **Decided
2026-12-23: always derived**, never stored. - `SKIPPED`: the user
explicitly skipped the opportunity; stored as an explicit row.

Approved rule (2026-12-23): only explicit user actions are persisted
(`COMPLETED`, `SKIPPED`). Missed status is derived from the applicable
schedule version plus the evaluation date; a scheduled occurrence
strictly before that date with no row is missed, while the current
date's unrecorded occurrence is pending. Skipped rows remain excluded
from tolerance consumption and from completion-rate denominators.

### 5.5 Reminder

  Field         Suggested type        Required Notes
  ------------- ------------------- ---------- --------------------------------
  id            UUID text                  Yes Primary key
  habit_id      UUID text                  Yes Foreign key
  local_time    TEXT                       Yes Local wall-clock time
  days_config   TEXT                       Yes Versioned recurrence selection
  enabled       INTEGER/boolean            Yes Default true
  created_at    INTEGER timestamp          Yes Creation instant
  updated_at    INTEGER timestamp          Yes Modification instant

Reminder scheduling state should be reconstructible from database
records. Android alarm IDs should be deterministic or mapped to stable
reminder IDs.

### 5.6 HabitGoal

  Field          Suggested type        Required Notes
  -------------- ------------------- ---------- ------------------------------------------
  id             UUID text                  Yes Primary key
  habit_id       UUID text                  Yes Foreign key
  goal_type      TEXT                       Yes Target semantics
  target_value   REAL/decimal               Yes Target amount
  period         TEXT                       Yes Daily, weekly, or other supported period
  created_at     INTEGER timestamp          Yes Creation instant
  updated_at     INTEGER timestamp          Yes Modification instant

MVP goals should remain simple. More advanced goal models can be
introduced with a migration.

### 5.7 Achievement and AchievementProgress

Achievements are optional and should not be required for core habit
tracking.

Separate achievement definitions from earned progress so that
achievement descriptions can evolve without rewriting user history.

## 6. App Preferences

Use DataStore for simple application preferences such as: - Theme. -
Default dashboard preferences. - App lock enabled state. - Reminder
display preferences. - Global streak policy. - Onboarding completion.

**Streak policy preference (approved 2026-12-23):** one global value
for tolerance (integer 0–5, default 1) and the skipped-occurrence policy
(default `DOES_NOT_CONSUME_TOLERANCE`). It lives in app preferences, not
on the habit row, so no schema change is needed to configure it.

Do not store raw encryption keys or passwords in DataStore. Sensitive
key material belongs in the security/key-management design.

## 7. Streak and Schedule Data Rules

Streak values should generally be calculated from: - Schedule version
applicable to each occurrence date. - Explicit check-in state. -
User-configured missed-occurrence tolerance. - Explicit
skipped-occurrence policy.

Do not persist a current streak as the sole source of truth. A cached
value may be stored for performance, but it must be recalculable.

For tolerance `T` and consecutive missed scheduled occurrences `M`, the
streak breaks when `M > T`.

Non-scheduled dates do not count as misses. Future scheduled occurrences
do not break a streak.

The skipped-occurrence policy is approved (2026-12-23) as neutral:
skips do not consume tolerance, do not reset the consecutive-miss
sequence, and do not count as completions. Completion rate uses
`completed / (completed + missed)` and excludes skips.

`MISSED` is not persisted (approved 2026-12-23). The schema stores only
`COMPLETED` and `SKIPPED` check-in rows and derives missed occurrences
from the schedule plus the evaluation date.

## 8. Date and Time Representation

Use distinct representations:

  -----------------------------------------------------------------------
  Concept                             Representation
  ----------------------------------- -----------------------------------
  Occurrence date                     ISO local date, e.g. `2026-11-23`

  Event timestamp                     UTC epoch milliseconds or a
                                      consistently defined instant type

  Reminder time                       Local wall-clock time

  Schedule effective date             ISO local date

  Timezone context                    IANA timezone ID where required by
                                      schedule policy
  -----------------------------------------------------------------------

Do not convert an occurrence date to UTC midnight and later convert it
back to local time. That can shift the date.

The product must define whether schedules follow the device's current
timezone or a timezone selected by the user. The default proposal is
device-local calendar behavior while preserving historical occurrence
dates.

## 9. Constraints and Indexes

Proposed constraints: - Primary key on every entity ID. - Foreign keys
from schedule/check-in/reminder/goal to habit. - Foreign key from habit
to category. - Unique occurrence identity for check-ins. - Non-empty
habit name. - Valid tracking type and status values. - Non-negative
duration and count values where applicable. - Valid schedule date
ranges. - No overlapping effective schedule intervals for a habit unless
explicitly supported.

Proposed indexes: - `habit(is_archived, updated_at)` -
`habit_schedule(habit_id, effective_from, effective_until)` -
`check_in(habit_id, occurrence_date)` - `reminder(habit_id, enabled)` -
Foreign-key indexes where query plans benefit.

Indexes must be verified with realistic query plans rather than added
indiscriminately.

## 10. Transactions and Data Integrity

Use transactions for: - Creating a habit and its initial schedule. -
Updating schedule versions. - Recording a check-in and updating any
derived cache. - Importing a batch. - Restoring a backup. - Archiving or
deleting related records where applicable.

A failed import or restore must not leave a partially applied dataset.

## 11. Data Access Patterns

Expected common queries: 1. Habits scheduled for a given local date. 2.
Recent check-ins for one habit. 3. Check-ins within a date range. 4.
Schedule version applicable to a date. 5. Enabled reminders. 6. Archived
habits and their history. 7. Aggregated completion data for dashboard
and insights.

Prefer bounded date-range queries and database aggregation where
appropriate. Avoid loading an unlimited history into memory for
dashboard calculations.

## 12. Migration Strategy

-   Use explicit Room migrations.
-   Never use destructive migration in a stable release.
-   Test each supported upgrade path.
-   Keep representative old database fixtures.
-   Verify record counts and referential integrity after migration.
-   Preserve user history and archived records.
-   Document schema changes in release notes.
-   Create a recovery strategy for migrations with elevated risk.

## 13. Backup and Restore Interaction

A backup should contain: - Export format version. - Application
version. - Database schema version. - Required data tables. - Any
required configuration. - Integrity and encryption metadata.

The backup container must be encrypted before it is written to the
user-selected destination. Restore should validate the entire payload
before replacing or merging local data.

CSV is a separate interoperability format and is not a substitute for
encrypted backup.

## 14. Future Synchronization Readiness

Prepare for future sync with: - UUIDs. - `created_at` and
`updated_at`. - Deletion tombstones. - Stable relationship
identifiers. - Versioned schedule records. - Optional change journal.

Do not implement cloud-specific fields or conflict behavior prematurely.
The sync design must later define operation identity, idempotency,
conflict resolution, and end-to-end encryption.

## 15. Open Database Decisions

1.  Exact schedule configuration serialization and versioning.
2.  Whether missed occurrences are derived or persisted.
3.  Whether custom schedules can have multiple occurrences per local
    date.
4.  Whether check-ins use one row per occurrence or parent/child
    measurement rows.
5.  Device-local timezone behavior versus user-selected timezone.
6.  Exact encrypted SQLite implementation.
7.  Achievement schema scope for MVP versus later release.

## 16. Database Acceptance Criteria

-   [ ] Every table has a stable primary key.
-   [ ] Foreign keys and uniqueness rules are defined.
-   [ ] Historical schedules are preserved.
-   [ ] Occurrence dates cannot shift due to UTC conversion.
-   [ ] Habit archive retains check-in history.
-   [ ] Multi-record operations are transactional.
-   [ ] Migration tests cover every supported version.
-   [ ] Backup/restore preserves all supported fields.
-   [ ] Database encryption is validated on API 26 and current Android.
-   [ ] Schema supports future UUID-based synchronization without
    requiring it in MVP.
