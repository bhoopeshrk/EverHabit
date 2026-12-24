# EverHabit --- Implementation Backlog

**Version:** 1.0\
**Date:** 23 November 2026\
**Status:** Initial engineering backlog\
**Parent documents:** EverHabit PRD v1.0; EverHabit SAD v1.0

------------------------------------------------------------------------

## 1. Purpose

This backlog converts the EverHabit PRD and SAD into implementation
epics, stories, acceptance criteria, dependencies, and release
sequencing.

It is a starting backlog. Stories should be split further during sprint
planning once the repository and technical spikes are established.

## 2. Prioritization and Estimation

Priority: - **P0:** Required for first stable MVP. - **P1:** Planned
follow-on. - **P2:** Later roadmap.

Suggested effort scale: - **S:** Small, typically a focused task. -
**M:** Medium, requires several implementation steps. - **L:** Large,
needs design and review. - **XL:** Cross-cutting or technically
uncertain.

Effort labels are relative sizing aids, not delivery-date commitments.

## 3. Epic Overview

  Epic   Name                                   Priority
  ------ ------------------------------------ ----------
  E00    Technical validation                         P0
  E01    Repository and build foundation              P0
  E02    Security and encrypted persistence           P0
  E03    Domain models and database                   P0
  E04    Habit management                             P0
  E05    Schedule engine                              P0
  E06    Check-ins and streaks                        P0
  E07    Dashboard and navigation                     P0
  E08    Calendar and history                         P0
  E09    Insights                                     P0
  E10    Reminders and notifications                  P0
  E11    Widgets and quick actions                    P0
  E12    Backup and restore                           P0
  E13    CSV import/export                            P0
  E14    Accessibility and adaptive UI                P0
  E15    CI/CD and distribution                       P0
  E16    Documentation and governance                 P0
  E17    Habo migration                               P1
  E18    Wear OS                                      P1
  E19    Optional synchronization                     P2

## 4. E00 --- Technical Validation

### EH-001 --- Validate encrypted Room integration

**Priority:** P0 · **Size:** XL

As an engineer, I need to validate encrypted SQLite with Room so that
user data can be stored securely on the minimum supported Android
version.

Acceptance criteria: - Prototype opens and operates an encrypted
database. - Wrong-key behavior is tested. - Migration works while
encryption remains enabled. - API 26 is tested. - No plaintext database
copy remains. - License and F-Droid implications are documented.

### EH-002 --- Validate Keystore key lifecycle

**Priority:** P0 · **Size:** L

Acceptance criteria: - Key material is generated securely. - Protected
key material survives normal process/device restart. -
Invalidated/unavailable key behavior is tested. - No raw key is stored
in preferences or logs. - Recovery UX is documented.

### EH-003 --- Validate encrypted backup format

**Priority:** P0 · **Size:** XL

Acceptance criteria: - Authenticated encryption is implemented in a
spike. - KDF candidates are benchmarked on lower-end devices. - Wrong
password and tampering are rejected. - Interrupted restore leaves
existing data intact. - No plaintext temporary backup remains.

### EH-004 --- Validate F-Droid and reproducible build path

**Priority:** P0 · **Size:** L

Acceptance criteria: - Clean source build succeeds. - Dependencies and
licenses are inventoried. - Undeclared build-time downloads are removed
or documented. - Independent artifact comparison is demonstrated.

## 5. E01 --- Repository and Build Foundation

### EH-010 --- Create Android project

**Priority:** P0 · **Size:** M

Acceptance criteria: - Kotlin and Gradle Kotlin DSL configured. -
Minimum SDK set to API 26. - Compose and Material 3 enabled. - Version
catalog established. - Debug build installs and launches.

### EH-011 --- Establish module structure

**Priority:** P0 · **Size:** L

Acceptance criteria: - App, core, domain, data, and feature boundaries
exist. - Domain does not depend on Android UI or database modules. -
Dependency direction is documented. - A sample feature builds and tests.

### EH-012 --- Configure dependency injection

**Priority:** P0 · **Size:** M

Acceptance criteria: - Hilt or validated DI approach configured. -
Repository interfaces can be injected. - Test fakes can replace
production implementations.

### EH-013 --- Establish code quality tooling

**Priority:** P0 · **Size:** M

Acceptance criteria: - Formatting and static analysis run locally and in
CI. - Kotlin compilation and unit tests run in CI. - Dependency versions
are centralized and pinned.

## 6. E02 --- Security and Encrypted Persistence

### EH-020 --- Implement database key manager

**Priority:** P0 · **Size:** L

Acceptance criteria: - Key generation and protected storage are
implemented. - Key retrieval and failure states are handled. - Raw keys
never enter logs or ordinary preferences. - Security review completed.

### EH-021 --- Integrate encrypted database

**Priority:** P0 · **Size:** XL

Acceptance criteria: - Room uses the validated encrypted SQLite
integration. - Database is encrypted at rest. - Open, close, query,
transaction, and migration tests pass. - API 26 and current Android are
tested.

### EH-022 --- Implement optional app lock

**Priority:** P0 · **Size:** L

Acceptance criteria: - User can enable/disable app lock. - Biometric and
supported device credential behavior is defined. - Unsupported hardware
and enrollment changes are handled. - App lock is not represented as a
replacement for database encryption.

## 7. E03 --- Domain Models and Database

### EH-030 --- Implement domain models

**Priority:** P0 · **Size:** M

Acceptance criteria: - Habit, schedule, check-in, reminder, and goal
models defined. - IDs are stable UUIDs. - Date and timestamp semantics
are explicit. - Domain module has no Room dependency.

### EH-031 --- Implement initial Room schema

**Priority:** P0 · **Size:** L

Acceptance criteria: - Tables and foreign keys implemented. -
Constraints and indexes documented. - Check-in uniqueness semantics
enforced. - Database tests cover core operations.

### EH-032 --- Implement migration framework

**Priority:** P0 · **Size:** M

Acceptance criteria: - Schema versioning configured. - No destructive
migration in stable path. - Migration fixture tests run in CI.

## 8. E04 --- Habit Management

### EH-040 --- Create habit

**Priority:** P0 · **Size:** M

**Status:** Done --- binary habit creation with transactional initial schedule (daily, extended
to weekdays by EH-051). Evidence: `docs/EverHabit_Vertical_Slice_Verification_v1.0.md` and
`docs/EverHabit_Weekday_Edit_Archive_Verification_v1.0.md`.

Acceptance criteria: - User can create a named habit. - Tracking type is
required. - Invalid input is rejected. - Initial schedule is created
transactionally.

### EH-041 --- Edit habit

**Priority:** P0 · **Size:** M

**Status:** Done (2026-12-23, `38d101f`) --- name/description/schedule editing via `UpdateHabit`;
tracking type preserved; unit/category editing UI not yet exposed. Evidence:
`docs/EverHabit_Weekday_Edit_Archive_Verification_v1.0.md`.

Acceptance criteria: - Name, description, and supported settings can be
edited. - Historical check-ins remain intact. - Tracking-type change is
prevented or handled through explicit conversion rules.

### EH-042 --- Archive and restore habit

**Priority:** P0 · **Size:** M

**Status:** Done (2026-12-23, `900a3a2`) --- archive hides from Today/active lists, history kept,
restore from Habit Details and Settings. Evidence:
`docs/EverHabit_Weekday_Edit_Archive_Verification_v1.0.md`.

Acceptance criteria: - Archive hides habit from active lists. -
Historical records remain available. - Restore returns habit to active
list. - Archive state is reflected in dashboard queries.

## 9. E05 --- Schedule Engine

### EH-050 --- Implement daily schedule

**Priority:** P0 · **Size:** M

**Status:** Done --- daily occurrence generation in `DefaultScheduleEngine` with tested
boundaries. Evidence: `docs/EverHabit_Vertical_Slice_Verification_v1.0.md`.

Acceptance criteria: - Daily occurrence generation works across date
ranges. - Start and end date boundaries are tested. - Future dates are
distinguished from past occurrences.

### EH-051 --- Implement weekday schedule

**Priority:** P0 · **Size:** M

**Status:** Done (2026-12-23, `9421dc7`) --- weekday recurrence in domain engine, persistence
codec, and create/edit pickers; empty selection rejected. Evidence:
`docs/EverHabit_Weekday_Edit_Archive_Verification_v1.0.md`.

Acceptance criteria: - Selected weekdays generate expected
occurrences. - Empty weekday selection is rejected. - Non-scheduled days
are never treated as missed.

### EH-052 --- Implement schedule versioning

**Priority:** P0 · **Size:** L

**Status:** Done (2026-12-23, `38d101f`) --- schedule changes append a new effective version and
close the previous interval; historical schedules/check-ins unchanged. Evidence:
`docs/EverHabit_Weekday_Edit_Archive_Verification_v1.0.md`.

Acceptance criteria: - Schedule changes create a new effective
version. - Historical schedule remains queryable. - Effective date
intervals do not overlap unexpectedly. - Historical streak calculations
remain stable.

### EH-053 --- Define timezone policy

**Priority:** P0 · **Size:** L

Acceptance criteria: - Product timezone behavior is approved. -
Occurrence date is stored independently from UTC event time. - Travel
and timezone tests pass. - Daylight-saving edge cases are covered.

## 10. E06 --- Check-ins and Streaks

### EH-060 --- Implement binary check-in

**Priority:** P0 · **Size:** M

**Status:** Done --- binary completion with idempotent one-row-per-occurrence semantics and
undo/correction. Evidence: `docs/EverHabit_Vertical_Slice_Verification_v1.0.md` and
`docs/EverHabit_Streak_Slice_Verification_v1.0.md`.

Acceptance criteria: - User can complete a binary habit occurrence. -
Duplicate occurrence behavior is clear. - User can correct an accidental
entry.

### EH-061 --- Implement numerical and count check-ins

**Priority:** P0 · **Size:** M

Acceptance criteria: - Numeric and integer values validate correctly. -
Units are displayed. - Invalid negative or out-of-range values are
rejected according to product rules.

### EH-062 --- Implement duration check-in

**Priority:** P0 · **Size:** M

Acceptance criteria: - Duration can be recorded. - Negative duration is
rejected. - Display formatting is consistent.

### EH-063 --- Implement configurable streak tolerance

**Priority:** P0 · **Size:** XL

**Status:** Done (2026-12-23, `9abec9e`) --- global tolerance 0--5 (default 1), neutral skip,
derived `MISSED`, completion rate. Evidence:
`docs/EverHabit_Streak_Slice_Verification_v1.0.md`.

Acceptance criteria: - User can configure tolerated missed scheduled
occurrences as one global integer from 0 to 5, default 1; out-of-range
values are rejected. - Streak breaks when consecutive missed scheduled
occurrences exceed tolerance. - Non-scheduled days do not count. -
Future scheduled occurrences do not break a streak. - The current day's
unrecorded occurrence is pending, not missed. - `MISSED` is derived, not
persisted. - Schedule history is respected. - Skip behavior follows the
approved neutral policy: a skip does not consume tolerance, does not
reset the consecutive-miss sequence, does not count as a completion, and
misses before and after a skip concatenate. - Completion rate is
`completed / (completed + missed)` with skips excluded from the
denominator; zero denominator yields no rate. - The other two
`SkippedOccurrenceBehavior` policies remain supported and tested. -
Deterministic unit/property tests cover edge cases including DST, leap
day, year boundary, schedule changes, and retroactive edits.

### EH-064 --- Implement check-in history editing

**Priority:** P0 · **Size:** M

**Status:** Done (2026-12-24) --- date detail offers complete/skip/undo for past and current
scheduled occurrences through validated `EditHistoricalCheckIn`; future and non-scheduled dates
rejected without writes; streak/insights recalculate via shared flows. Evidence:
`docs/EverHabit_Calendar_Slice_Verification_v1.0.md` (v1.2 addendum).

Acceptance criteria: - User can edit or remove a historical check-in. -
Affected streak and insight calculations update. - Changes are
transactional.

## 11. E07 --- Dashboard and Navigation

### EH-070 --- Implement adaptive app shell

**Priority:** P0 · **Size:** L

Acceptance criteria: - Dashboard, Habits, Calendar, Insights, Settings
destinations exist. - Navigation adapts to compact and expanded
windows. - Back navigation is consistent.

### EH-071 --- Implement dashboard

**Priority:** P0 · **Size:** L

Acceptance criteria: - Shows habits scheduled for current local date. -
Shows completion state. - Supports quick check-in. - Empty state is
available. - Non-scheduled habits are not shown as missed.

## 12. E08 --- Calendar and History

### EH-080 --- Implement calendar overview

**Priority:** P0 · **Size:** L

**Status:** Done (2026-12-24) --- month grid with navigation, habit filter, shape-coded
completed/skipped/missed/not-recorded/scheduled states, accessible cell descriptions. Evidence:
`docs/EverHabit_Calendar_Slice_Verification_v1.0.md`. Date detail remains EH-081.

Acceptance criteria: - Month navigation works. - Completed, skipped,
missed, and non-scheduled states are distinguishable. - Status is not
communicated by color alone. - Calendar cells expose accessible
descriptions.

### EH-081 --- Implement date detail

**Priority:** P0 · **Size:** M

**Status:** Done (2026-12-24) --- tapping a calendar day shows its scheduled occurrences with
derived statuses; rows open Habit Details; non-scheduled dates show a neutral empty state.
Evidence: `docs/EverHabit_Calendar_Slice_Verification_v1.0.md` (v1.1 addendum).

Acceptance criteria: - Selecting a date shows relevant scheduled
occurrences. - User can open habit details and history. - Non-scheduled
dates are not incorrectly represented as failures.

## 13. E09 --- Insights

### EH-090 --- Implement completion rate

**Priority:** P0 · **Size:** M

**Status:** Done (2026-12-24) --- all-time/weekly/monthly rates via shared
`CompletionRateCalculator` with approved denominator semantics and explicit period boundaries.
Evidence: `docs/EverHabit_Insights_Slice_Verification_v1.0.md`.

Acceptance criteria: - Completion percentage uses scheduled
opportunities as denominator. - Skipped and missed semantics follow
approved policy. - Period boundaries are explicit.

### EH-091 --- Implement streak summaries

**Priority:** P0 · **Size:** M

**Status:** Done (2026-12-24) --- current/longest streaks from the shared `StreakEngine` on the
insights screen, consistent with Dashboard and Habit Details. Evidence:
`docs/EverHabit_Insights_Slice_Verification_v1.0.md`.

Acceptance criteria: - Current and longest streak use the shared streak
engine. - Dashboard and details display consistent values.

### EH-092 --- Implement weekly/monthly summaries

**Priority:** P0 · **Size:** M

**Status:** Done (2026-12-24) --- ISO-week and calendar-month summaries computed locally in the
domain, presented as text (no chart). Evidence:
`docs/EverHabit_Insights_Slice_Verification_v1.0.md`.

Acceptance criteria: - Summary is computed locally. - Date boundaries
follow the approved timezone policy. - Chart has a textual equivalent.

## 14. E10 --- Reminders and Notifications

### EH-100 --- Implement reminder persistence

**Priority:** P0 · **Size:** M

Acceptance criteria: - Reminder can be created, edited, enabled, and
disabled. - Reminder is associated with a stable habit ID.

### EH-101 --- Implement Android reminder scheduler

**Priority:** P0 · **Size:** XL

Acceptance criteria: - Uses validated AlarmManager/WorkManager
strategy. - Notification permission denial is handled. - Exact-alarm
restrictions are handled. - Duplicate alarms are prevented. -
Reboot/timezone/time changes trigger reconciliation. - Delivery
limitations are communicated.

## 15. E11 --- Widgets and Quick Actions

### EH-110 --- Implement today's overview widget

**Priority:** P0 · **Size:** L

Acceptance criteria: - Shows current scheduled habits. - Updates from
local data. - Provides accessible labels. - Handles stale state.

### EH-111 --- Implement individual habit check-in widget

**Priority:** P0 · **Size:** L

Acceptance criteria: - Action invokes shared domain use case. -
Duplicate check-in is prevented. - Result is reflected in widget state.

## 16. E12 --- Backup and Restore

### EH-120 --- Define versioned backup container

**Priority:** P0 · **Size:** L

Acceptance criteria: - Format includes schema and algorithm metadata. -
KDF parameters, salt, and nonce are represented. - Format is versioned
and documented.

### EH-121 --- Implement encrypted backup creation

**Priority:** P0 · **Size:** XL

Acceptance criteria: - User selects destination. - Password is
requested. - Encryption completes before writing final destination. - No
plaintext temporary file remains. - Success is reported only after
completion.

### EH-122 --- Implement backup validation and restore

**Priority:** P0 · **Size:** XL

Acceptance criteria: - Wrong password and tampering are rejected. -
Payload is validated before restore. - Existing data remains intact on
failure. - Restore is transactional/staged. - Database integrity is
verified after restore.

## 17. E13 --- CSV Import and Export

### EH-130 --- Implement native CSV export

**Priority:** P0 · **Size:** L

Acceptance criteria: - Supported data can be exported. - User chooses
destination. - UI warns CSV is not encrypted. - Export format is
documented.

### EH-131 --- Implement CSV import preview

**Priority:** P0 · **Size:** L

Acceptance criteria: - File can be parsed and mapped. - Invalid rows are
reported. - Duplicate handling is explicit. - Preview does not change
database.

### EH-132 --- Implement transactional CSV import

**Priority:** P0 · **Size:** L

Acceptance criteria: - Import is atomic. - Failure rolls back. - Summary
reports imported, skipped, and invalid rows. - Native CSV round-trip
tests pass.

## 18. E14 --- Accessibility and Adaptive UI

### EH-140 --- Accessibility audit of primary flows

**Priority:** P0 · **Size:** L

Acceptance criteria: - TalkBack can complete create, check-in, history,
and backup flows. - Touch targets meet 48dp guidance. - Text scaling
works. - Contrast is checked. - Reduced-motion preference is respected.

### EH-141 --- Adaptive layout validation

**Priority:** P0 · **Size:** L

Acceptance criteria: - Compact, medium, and expanded layouts are
tested. - Tablet and foldable configurations are usable. - No essential
control is clipped.

## 19. E15 --- CI/CD and Distribution

### EH-150 --- Configure pull request CI

**Priority:** P0 · **Size:** M

Acceptance criteria: - Formatting, static analysis, compile, and unit
tests run. - Database tests run. - Debug build is generated. - Failures
block merge according to repository policy.

### EH-151 --- Configure stable/beta release workflow

**Priority:** P0 · **Size:** L

Acceptance criteria: - Version and changelog are generated/verified. -
Release artifacts are built. - Checksums are produced. - Signing secrets
are protected. - Release notes are published.

### EH-152 --- Establish reproducible build verification

**Priority:** P0 · **Size:** XL

Acceptance criteria: - Toolchains and dependencies are pinned. -
Independent artifact comparison is documented. - Reproducibility results
are retained with release evidence.

### EH-153 --- Validate F-Droid packaging

**Priority:** P0 · **Size:** L

Acceptance criteria: - Clean source build succeeds. - No mandatory GMS
dependency. - Metadata and licensing requirements are met. - Build
process is documented.

## 20. E16 --- Documentation and Governance

### EH-160 --- Publish repository documentation

**Priority:** P0 · **Size:** M

Acceptance criteria: - README, license, contribution guide, code of
conduct, security policy, changelog, roadmap, and architecture docs
exist. - Setup instructions work on a clean development environment.

### EH-161 --- Configure GitHub community workflows

**Priority:** P0 · **Size:** M

Acceptance criteria: - Issue templates exist. - Pull request template
exists. - Discussions guidance exists. - Maintainer review expectations
are documented.

## 21. E17 --- Habo Migration

### EH-170 --- Analyze Habo export format

**Priority:** P1 · **Size:** M

Acceptance criteria: - Representative export obtained. - Format and
fields documented. - Supported and unsupported mappings listed. -
Anonymized fixtures created.

### EH-171 --- Implement Habo importer

**Priority:** P1 · **Size:** L

Acceptance criteria: - Import preview available. - Mapping is tested
against fixtures. - Unsupported data is reported. - Import is
transactional.

## 22. E18 --- Wear OS

### EH-180 --- Validate Wear OS build and target devices

**Priority:** P1 · **Size:** L

Acceptance criteria: - Supported device/API matrix documented. - Build
variant works independently of phone app. - Distribution and dependency
constraints reviewed.

### EH-181 --- Implement standalone watch experience

**Priority:** P1 · **Size:** XL

Acceptance criteria: - Watch has local persistence. - Basic habit
listing and check-in work offline. - Watch remains useful without phone
connection.

### EH-182 --- Prototype phone/watch synchronization

**Priority:** P1 · **Size:** XL

Acceptance criteria: - Transport options tested. - Non-GMS limitations
documented. - Duplicate delivery is idempotent. - Conflict behavior is
defined before general release.

## 23. E19 --- Optional Synchronization

### EH-190 --- Define sync protocol and threat model

**Priority:** P2 · **Size:** XL

Acceptance criteria: - Identity and pairing defined. - Change journal
and tombstones defined. - Conflict resolution specified. - End-to-end
encryption threat model reviewed.

### EH-191 --- Implement optional sync client

**Priority:** P2 · **Size:** XL

Acceptance criteria: - Sync is opt-in. - Local-only use remains
available. - Offline queues and retries work. - Idempotency and conflict
tests pass.

### EH-192 --- Evaluate self-hosted sync

**Priority:** P2 · **Size:** XL

Acceptance criteria: - Deployment requirements documented. - Security
and upgrade model defined. - Hosted service is not required by the
client.

## 24. Definition of Ready

A story is ready for implementation when: - User/business outcome is
clear. - Acceptance criteria are testable. - Dependencies are
identified. - UX and domain behavior are specified where needed. -
Security/privacy implications are considered. - Open product decisions
affecting the story are resolved.

## 25. Definition of Done

A story is done when: - Implementation is complete. - Code is
reviewed. - Unit/integration/UI tests appropriate to the change pass. -
Accessibility is considered for UI changes. - No sensitive data is
logged. - Documentation is updated. - Database migrations are tested
where relevant. - CI passes. - Release notes are updated when
user-visible behavior changes.

## 26. Suggested First Implementation Sequence

1.  EH-001 through EH-004: technical validation.
2.  EH-010 through EH-013: repository foundation.
3.  EH-020 and EH-021: security and encrypted persistence.
4.  EH-030 through EH-032: domain and database.
5.  EH-040 through EH-053: habit and schedule foundations.
6.  EH-060 through EH-064: check-ins and streaks.
7.  EH-070 through EH-092: core user experience.
8.  EH-100 through EH-111: reminders and widgets.
9.  EH-120 through EH-132: backup and CSV.
10. EH-140 through EH-161: accessibility, CI/CD, governance.
11. Stable release readiness review.

**Planning note:** Do not assign calendar dates until technical spikes
are complete and team capacity is known. The largest uncertainty is
encrypted persistence and secure backup implementation.
