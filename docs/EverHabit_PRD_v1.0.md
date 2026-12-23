# EverHabit --- Product Requirements Document (PRD)

**Version:** 1.0\
**Date:** 23 November 2026\
**Status:** Product baseline for engineering\
**Application:** EverHabit\
**Platform:** Android-first\
**License:** GPL-3.0-or-later

------------------------------------------------------------------------

## 1. Document Purpose

This Product Requirements Document defines the product vision, target
users, requirements, scope, priorities, constraints, and release
expectations for **EverHabit**, an open-source, privacy-focused
habit-tracking application.

It is intended to align product, design, engineering, testing, and
community contributors before implementation.

## 2. Product Overview

EverHabit helps people build and maintain habits through flexible
tracking, reminders, progress history, useful insights, and optional
gamification.

The product combines:

-   Flexible habit creation and scheduling.
-   Multiple tracking methods.
-   Reliable check-ins and streak calculations.
-   Calendar history and local progress analytics.
-   Reminders and home-screen widgets.
-   Privacy-first local storage and encrypted backups.
-   Import/export for user data portability.
-   A future Wear OS companion and optional synchronization.

### Product positioning

**EverHabit is a private, flexible, open-source habit tracker that puts
the user in control of their routines and data.**

It is not intended to require an account, cloud service, subscription,
advertising, or a third-party analytics platform.

## 3. Product Vision and Principles

### 3.1 Vision

Make habit tracking accessible, adaptable, dependable, and
privacy-respecting for everyday users.

### 3.2 Product principles

1.  **Privacy by default:** Personal habit data stays on the user's
    device unless the user explicitly chooses a future sync option.
2.  **Offline-first:** Core features work without internet access.
3.  **Flexible tracking:** Support different habit types and schedules
    rather than forcing one routine model.
4.  **User control:** Users control their data, reminders, streak
    preferences, and optional gamification.
5.  **Open source:** Development is transparent and community
    contributions are welcome.
6.  **Accessible design:** Support different abilities, devices, and
    screen sizes.
7.  **No coercive monetization:** No ads, subscriptions, or paywalled
    core features.

## 4. Target Audience and Personas

EverHabit is intended for a broad audience: students, professionals,
wellness-oriented users, productivity users, and people who prefer
privacy-conscious software.

### Persona 1 --- Everyday Habit Builder

**Profile:** A person who wants to build practical daily or weekly
routines, such as reading, exercise, hydration, or learning.

**Needs:** - Simple habit creation. - Clear daily checklist. - Flexible
schedules. - Reminders. - Calendar history and visible progress. -
Forgiving, understandable streak rules.

**Success looks like:** The user can quickly record progress and
understand how consistently they have followed their habits.

### Persona 2 --- Intentional Self-Optimizer

**Profile:** A person who tracks measurable activities and wants to
understand trends over time.

**Needs:** - Numerical, count-based, and duration-based tracking. -
Goals and progress summaries. - Historical records. - Data export and
backup. - Detailed insights without surrendering personal data.

**Success looks like:** The user can measure progress, identify
patterns, and retain control of their records.

## 5. Goals and Non-Goals

### 5.1 Product goals

-   Provide a dependable Android habit tracker.
-   Support binary, numerical, count-based, and duration-based habits.
-   Allow flexible recurring schedules.
-   Calculate streaks based on scheduled opportunities.
-   Provide calendar history and useful on-device insights.
-   Support local reminders and home-screen widgets.
-   Protect locally stored information.
-   Provide encrypted backup/restore and CSV import/export.
-   Support phone, tablet, and foldable layouts.
-   Establish an architecture that can support Wear OS and optional
    future sync.
-   Distribute through GitHub Releases, F-Droid, and Google Play.

### 5.2 Non-goals for the MVP

-   Mandatory user accounts.
-   Mandatory cloud storage or server dependency.
-   Social networks, public profiles, or competitive leaderboards.
-   Advertising or subscription monetization.
-   AI-generated coaching or recommendations.
-   Mandatory Google Play Services.
-   Desktop or web application.
-   Full cloud or self-hosted synchronization.
-   Mandatory gamification or rewards.

## 6. Product and Technical Constraints

  Area                   Decision
  ---------------------- ---------------------------------------------
  Application name       EverHabit
  Primary platform       Android
  Language               Kotlin
  UI framework           Jetpack Compose
  Design system          Material 3
  Minimum Android        Android 8.0 / API 26
  Architecture           Clean Architecture + MVVM
  Local persistence      Room with encrypted SQLite implementation
  Settings               DataStore
  Background work        WorkManager
  Distribution           GitHub Releases, F-Droid, Google Play
  License                GPL-3.0-or-later
  Internet requirement   None for MVP core functionality
  Google Play Services   Must not be required for core app operation
  MVP language           English
  Governance             Maintainer-led community

Library choices, especially database encryption, must pass
compatibility, security, licensing, and F-Droid validation before being
locked.

## 7. Functional Requirements

Priority definitions:

-   **P0 --- MVP essential:** Required for the first stable release.
-   **P1 --- Next release:** Important follow-on functionality.
-   **P2 --- Future:** Valuable but not required for initial adoption.

### FR-01 --- Habit Management (P0)

Users must be able to:

-   Create a habit.
-   Edit habit name and description.
-   Select a tracking type.
-   Configure units where applicable.
-   Configure a schedule.
-   Archive a habit.
-   View habit details and history.

Archived habits must retain their historical check-ins.

### FR-02 --- Habit Tracking Types (P0)

EverHabit must support:

  -----------------------------------------------------------------------
  Type                    Expected behavior       Example
  ----------------------- ----------------------- -----------------------
  Binary                  Completed / not         Meditate
                          completed               

  Numerical               Record a numeric        Drink 2.5 litres
                          quantity                

  Count-based             Record a number of      Read 20 pages or
                          occurrences             complete 10 repetitions

  Duration-based          Record elapsed time     Study for 45 minutes
  -----------------------------------------------------------------------

Input validation must be appropriate to each type. Units and display
formatting should be configurable where relevant.

### FR-03 --- Flexible Schedules (P0)

Users must be able to configure:

-   Daily schedules.
-   Selected weekdays.
-   Custom recurring schedules.
-   Start dates.
-   Optional end dates.

A schedule change must not rewrite historical check-ins or reinterpret
past dates without an explicit migration or user action.

### FR-04 --- Check-ins (P0)

Users must be able to record progress for a scheduled occurrence.

Check-ins may include: - Completion status. - Numeric value. - Count. -
Duration. - Optional note.

The product should initially use one check-in per habit per scheduled
occurrence. Repeated measurements can be aggregated or represented
through a structured entry model if required.

### FR-05 --- Dashboard (P0)

The dashboard must provide an overview of: - Habits scheduled for the
current day. - Completion status. - Current streak or progress
indicator. - Quick check-in actions. - Relevant reminders or upcoming
activities.

Dashboard data must be derived from the same domain rules used by habit
detail and calendar screens.

### FR-06 --- Calendar and History (P0)

Users must be able to: - View historical check-ins. - Identify
completed, missed, and skipped occurrences. - Open a date or habit to
inspect details. - Review archived habit history.

Non-scheduled days must not be displayed as missed opportunities.

### FR-07 --- Streak Tracking (P0)

Streaks must be calculated against scheduled occurrences, not
consecutive calendar days.

Users can configure the number of missed scheduled occurrences tolerated
before a streak breaks.

Let `T` be the tolerated number of missed scheduled occurrences and `M`
the consecutive missed scheduled occurrences. The streak breaks when:

`M > T`

Examples: - Tolerance 0: the first missed scheduled occurrence breaks
the streak. - Tolerance 1: one missed scheduled occurrence is tolerated;
the second breaks it. - Tolerance 2: two missed scheduled occurrences
are tolerated; the third breaks it.

Future scheduled occurrences must not break a streak. Non-scheduled days
must not count as misses.

Tolerance is a single global setting (not per habit), an integer from 0
to 5 inclusive, with a default of 1.

**Approved skip rule (2026-12-23):** An explicitly skipped occurrence is
never treated as completed. Under the approved neutral policy it does not
consume tolerance, does not reset the consecutive-miss sequence, and does
not extend the streak; consecutive misses on either side of a skip are
counted together. Skips are excluded from the denominator of completion
rate. The domain keeps `SkippedOccurrenceBehavior` configurable so the
other policies remain testable.

`MISSED` is derived from schedule plus current date, never persisted.

### FR-08 --- Local Insights (P0 basic; P1 advanced)

MVP insights should include: - Completion rate. - Current and longest
streak. - Weekly/monthly summaries. - Basic progress history.

Later enhancements may include: - Heatmaps. - More advanced trend
analysis. - Habit comparisons. - Goal performance and deeper statistics.

All insights are calculated locally. They are not behavioral telemetry.

### FR-09 --- Reminders and Notifications (P0)

Users must be able to configure reminders for habits.

The app must: - Respect Android notification permissions. - Handle
exact-alarm restrictions where applicable. - Reschedule reminders after
reboot and relevant time changes. - Avoid duplicate scheduled
reminders. - Explain when OS restrictions may delay delivery.

The app must not promise exact notification delivery when Android
restrictions or user settings prevent it.

### FR-10 --- Home-Screen Widgets and Quick Actions (P0)

Initial widget types: - Today's habit overview. - Individual habit
check-in. - Progress summary.

Widgets and quick actions must use the same business logic as the main
application and must not become a separate source of truth.

### FR-11 --- Privacy and App Security (P0)

Requirements: - No mandatory account. - Encrypted local database. -
Android Keystore-protected key material. - Optional
biometric/device-credential app lock. - No hardcoded encryption
secrets. - No sensitive information in logs. - No analytics or
third-party behavioral telemetry in MVP. - No unnecessary permissions.

Biometric protection is an additional access-control layer, not a
substitute for database encryption.

### FR-12 --- Backup and Restore (P0)

Users must be able to create and restore password-protected encrypted
backups.

Backup requirements: - Authenticated encryption. - Password-based key
derivation. - Unique random salt and nonce as required by the selected
scheme. - Versioned backup format. - Integrity validation. -
Transactional or staged restore. - Clear handling of incorrect
passwords, unsupported versions, and corrupted files.

The proposed encryption is AES-256-GCM with Argon2id where a maintained,
compatible implementation is validated; otherwise use a suitably
configured PBKDF2-HMAC-SHA-256 implementation. Parameters must be
benchmarked on supported devices rather than arbitrarily fixed.

### FR-13 --- CSV Import and Export (P0)

Users must be able to: - Export supported habit and history data to
CSV. - Import CSV using a native EverHabit format. - Map fields from
generic CSV files. - Preview and validate imported records. - Review
import errors before committing.

CSV exports are not encrypted by the app. The user must be warned before
exporting sensitive data.

### FR-14 --- Habo Migration (P1; subject to format validation)

Habo is the first named migration target.

A dedicated importer must be based on a real representative Habo export.
Its schema, supported fields, schedule representation, and historical
data must be inspected before implementation. Unsupported fields must be
reported rather than silently discarded.

### FR-15 --- Wear OS (P1)

The product should support: - Standalone habit tracking on a Wear OS
device. - Local watch data and offline operation. - Phone/watch
synchronization.

Synchronization transport must be validated. Wear OS Data Layer is a
common option but depends on Google Play Services; an alternative is
required if supporting non-GMS configurations is a firm requirement.

Recommended sequence: phone MVP first, then standalone Wear OS, then
phone/watch synchronization after transport validation.

### FR-16 --- Settings and Customization (P0 basic; P1 expanded)

MVP settings: - Light/dark/system theme. - Reminder preferences. -
Streak tolerance. - App lock. - Backup/restore. - Import/export. - Basic
display preferences.

Later settings may include advanced widget customization, categories,
tags, templates, and additional personalization.

## 8. Non-Functional Requirements

### NFR-01 --- Offline Availability

All MVP core workflows must work without an internet connection.

### NFR-02 --- Privacy

No user habit data or behavioral telemetry is transmitted by the MVP.

### NFR-03 --- Security

Sensitive local data and backups must be encrypted. Secrets must not be
hardcoded or logged.

### NFR-04 --- Performance

Common actions such as opening the dashboard, viewing a habit, and
recording a check-in should feel immediate on supported devices. Large
histories and imports must not block the main UI thread.

### NFR-05 --- Reliability

Database writes and restore operations must be transactional. The app
must handle process termination, device restart, and recoverable
failures without silently losing records.

### NFR-06 --- Accessibility

Support: - TalkBack. - Scalable text. - Adequate contrast. - Minimum
48dp touch targets. - Reduced motion. - Meaningful labels and semantic
order.

### NFR-07 --- Adaptive UI

Support phones, tablets, and foldables with layouts that respond to
available window size.

### NFR-08 --- Maintainability

Use modular Kotlin code, clear layer boundaries, automated tests,
documented decisions, and controlled dependencies.

### NFR-09 --- Compatibility

Support Android 8.0 / API 26 and later. Test on the minimum API and
representative current Android versions.

### NFR-10 --- Build Reproducibility

Release builds must use pinned toolchains and dependencies and be
independently compared to verify reproducibility.

## 9. UX and Navigation Proposal

Top-level destinations:

1.  Dashboard
2.  Habits
3.  Calendar
4.  Insights
5.  Settings

Habit details should expose: - Overview. - Schedule. - Check-in. -
History. - Reminders. - Configuration.

The interface should use Material 3, light/dark themes, adaptive
navigation, accessible controls, and consistent
empty/loading/error/success states.

The application name is confirmed. A finalized logo, color palette,
typography system, and brand token set have not yet been supplied or
approved.

## 10. Data Model --- Conceptual

  -----------------------------------------------------------------------
  Entity                  Purpose                 Key fields
  ----------------------- ----------------------- -----------------------
  Habit                   Habit definition        UUID, name,
                                                  description, tracking
                                                  type, unit, category,
                                                  archive state,
                                                  timestamps

  Category                Habit grouping          UUID, name

  HabitSchedule           Schedule version and    UUID, habit ID,
                          effective period        recurrence
                                                  configuration,
                                                  effective dates

  CheckIn                 Recorded occurrence     UUID, habit ID,
                                                  schedule ID, occurrence
                                                  date, status, value,
                                                  duration, note

  Reminder                Reminder configuration  UUID, habit ID, local
                                                  time, days, enabled

  HabitGoal               Target definition       UUID, habit ID, goal
                                                  type, target value

  Achievement             Optional milestone      UUID, type, earned date

  AppSettings             User preferences        Key/value or typed
                                                  settings

  BackupHistory           Local backup metadata   ID, date, version,
                                                  destination metadata
  -----------------------------------------------------------------------

Design requirements: - UUID identifiers for future synchronization. -
Date-only occurrence values to avoid UTC date shifting. - Separate event
timestamps from occurrence dates. - Preserve historical schedules. -
Preserve history for archived habits. - Add tombstones when
synchronization is introduced. - Define uniqueness for one check-in per
scheduled occurrence.

## 11. Edge Cases and Failure States

The product and implementation must explicitly handle:

-   Timezone changes and travel.
-   Daylight-saving transitions.
-   Device clock changes.
-   Missed and non-scheduled days.
-   Schedule edits and historical schedule versions.
-   Duplicate check-ins.
-   App force-stop and device reboot.
-   Notification permission denial.
-   Exact-alarm restrictions and battery optimization.
-   Database corruption and migration failure.
-   Encryption key unavailability or invalidation.
-   Wrong backup password.
-   Corrupt or unsupported backup format.
-   Interrupted restore.
-   Malformed or duplicate CSV rows.
-   Large import/export operations.
-   Biometric enrollment changes.
-   Widget stale data.
-   Adaptive layout changes.
-   Low storage.
-   App data clearing or uninstall.
-   Archived habits.
-   Multiple reminders.

Failure states must be understandable and must not silently discard user
data.

## 12. Release Scope and Prioritization

### MVP --- First Stable Release

-   Habit management.
-   Binary, numerical, count-based, duration-based tracking.
-   Flexible schedules.
-   Check-ins.
-   Dashboard.
-   Calendar/history.
-   Configurable missed-occurrence tolerance for streaks.
-   Basic local insights.
-   Reminders and notifications.
-   Initial home-screen widgets and quick actions.
-   Encrypted local database.
-   Optional biometric app lock.
-   Encrypted password-protected backup/restore.
-   CSV import/export.
-   Material 3 light/dark themes.
-   Accessibility and adaptive layouts.
-   English language.
-   Settings.
-   Offline-first behavior.

### V2 --- Follow-on Release

-   Wear OS standalone application and validated phone/watch sync.
-   Advanced analytics and heatmaps.
-   Categories, tags, and templates.
-   Advanced goals and achievements.
-   Habo importer after export-format validation.
-   Multiple backup destinations.
-   Customizable widgets.
-   Enhanced notification actions.
-   Routine grouping.

### Later Releases

-   Optional hosted cloud sync.
-   Self-hosted synchronization.
-   End-to-end encrypted synchronization.
-   Multi-device conflict resolution.
-   Community templates.
-   Plugin/extension architecture.
-   Optional AI insights.
-   Desktop companion.
-   Optional social challenges.
-   Additional languages.

## 13. Monetization

EverHabit will be supported through voluntary donations.

The product will not include: - Advertisements. - Subscriptions. -
Paywalls for core functionality. - Mandatory paid accounts.

Donations must not influence the user's access to essential features or
their data portability.

## 14. Open-Source Governance

-   License: GPL-3.0-or-later.
-   Maintainer-led project governance.
-   Users and contributors can propose changes through GitHub.
-   GitHub Issues for bugs and implementation work.
-   GitHub Discussions for questions and proposals.
-   Public roadmap and changelog.
-   Contribution guide and code of conduct.
-   Security disclosure process.
-   Third-party license inventory and notices.

## 15. Distribution and Release Strategy

Distribution channels: - GitHub Releases. - F-Droid. - Google Play
Store.

Requirements: - Stable and beta channels. - Reproducible release
builds. - Pinned toolchains and dependencies. - Dependency
verification. - Checksums and build provenance. - No secrets committed
to source control. - No mandatory Google Play Services dependency for
core features.

A CI build alone does not prove reproducibility; independently built
artifacts must be compared.

## 16. Success Metrics

These are proposed targets, not current performance claims.

### Product quality

-   100% pass rate for critical schedule and streak test cases.
-   100% pass rate for supported database migration tests.
-   100% pass rate for valid backup restore test cases.
-   100% native CSV round-trip correctness for supported fields.
-   All primary workflows usable with TalkBack.
-   No required network access for MVP core workflows.
-   Stable release artifacts independently verified as reproducible.

### Reliability

-   Target crash-free sessions: at least 99.5%, if a privacy-preserving
    and consent-based measurement method is later adopted.
-   Notification delivery target: at least 99% in controlled test
    conditions, recognizing Android OS restrictions.

### Community and adoption

Illustrative first-year aspirations: - 500 installs within 3 months. -
2,000 installs within 6 months. - 10,000 installs within 12 months. -
500 GitHub stars within 12 months. - 10 external contributors. - 20
merged external pull requests.

These adoption figures should be treated as directional goals, not
commitments. Downloads and GitHub stars do not establish active or
retained users. The MVP must not introduce covert tracking to measure
them.

### Community responsiveness

-   Acknowledge issues within 72 hours where maintainer capacity
    permits.
-   Aim for first PR review within 7 days.
-   Document new features.
-   Publish a changelog for each stable release.

## 17. Product Risks and Mitigations

  -----------------------------------------------------------------------
  Risk                    Impact                  Mitigation
  ----------------------- ----------------------- -----------------------
  Encryption library      High                    Validate Room, API 26,
  incompatibility                                 F-Droid and licensing
                                                  in a technical spike

  Reminder restrictions   Medium                  Explain OS limitations
                                                  and test across Android
                                                  versions

  Timezone/streak errors  High                    Isolate domain engine
                                                  and use extensive
                                                  deterministic tests

  Backup password loss    High                    Clearly explain that
                                                  password recovery may
                                                  not be possible;
                                                  encourage verified
                                                  backups

  Habo format uncertainty Medium                  Obtain representative
                                                  exports before
                                                  implementation

  Wear OS transport       High                    Validate non-GMS
  limitations                                     synchronization options

  Future sync conflicts   High                    Use UUIDs, versioned
                                                  schedules and future
                                                  tombstones

  Reproducibility         High                    Pin toolchains and
  failures                                        independently compare
                                                  release artifacts
  -----------------------------------------------------------------------

## 18. Open Questions

1.  ~~Should an explicitly skipped occurrence consume the
    missed-occurrence tolerance?~~ **Resolved 2026-12-23:** neutral —
    skips do not consume tolerance, do not reset the miss sequence, and
    are excluded from completion-rate denominators.
2.  Should users be able to record multiple independent check-ins for
    one scheduled occurrence, or should values be aggregated?
3.  What is the representative Habo export format and which fields can
    be migrated?
4.  Which password KDF performs acceptably on the lowest supported
    devices?
5.  Which phone/watch transport can support the intended non-GMS
    compatibility?
6.  What are the approved logo, color palette, typography, and visual
    brand assets?

These questions should be resolved before the affected features are
finalized, without reopening already confirmed product decisions.

## 19. Product Recommendation

Build EverHabit as a privacy-first, offline-capable Android application
before introducing a backend or cloud synchronization.

Prioritize correctness of schedules, check-ins, streaks, encrypted
persistence, backup/restore, accessibility, and release reproducibility.
Treat Wear OS and synchronization as planned extensions with explicit
technical validation.

**The MVP is successful when users can reliably manage their habits,
understand their progress, and retain control of their data without
creating an account or connecting to a server.**
