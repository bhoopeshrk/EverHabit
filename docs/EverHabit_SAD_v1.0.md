# EverHabit --- Software Architecture Document (SAD)

**Version:** 1.0\
**Date:** 23 November 2026\
**Status:** Proposed architecture for engineering review\
**Application:** EverHabit\
**Platform:** Android (Kotlin, Jetpack Compose)\
**Minimum Android version:** Android 8.0 / API 26\
**License:** GPL-3.0-or-later

------------------------------------------------------------------------

## 1. Purpose and Scope

This document defines the technical architecture for EverHabit, an
open-source, privacy-focused, local-first habit-tracking application.

The architecture is designed around five priorities:

1.  **Offline-first operation:** Core features work without an account,
    server, or cloud service.
2.  **Privacy and security:** User data remains on-device, with
    encrypted storage and encrypted backups.
3.  **Extensibility:** The design accommodates optional
    cloud/self-hosted synchronization and Wear OS.
4.  **Maintainability:** Modular Kotlin code, clear boundaries,
    automated tests, and documented interfaces.
5.  **Open-source distribution:** GPL-3.0-or-later, F-Droid
    compatibility, Google Play distribution, and reproducible release
    builds.

This SAD defines the architecture and constraints. It does not replace
detailed API specifications, database migration scripts, UI designs, or
implementation tickets.

## 2. Architecture Decisions at a Glance

  Area                   Architectural decision
  ---------------------- ----------------------------------------------------------
  Android language       Kotlin
  UI                     Jetpack Compose + Material 3
  Architecture           Clean Architecture + MVVM
  Dependency injection   Hilt
  Local database         Room with encrypted SQLite implementation
  Settings               DataStore
  Background tasks       WorkManager
  Reminders              AlarmManager where appropriate + NotificationManager
  Security               Android Keystore, encrypted database, biometric app lock
  Backup                 Password-protected authenticated encryption
  Import/export          Native CSV format + configurable CSV mapping
  Wear OS                Standalone-capable app with synchronization boundary
  Networking             Not required for MVP core functionality
  Build                  Gradle Kotlin DSL
  CI/CD                  GitHub Actions
  License                GPL-3.0-or-later

These are architecture selections, not claims that every library
integration has already passed compatibility, security, and F-Droid
review. Those checks are release gates.

## 3. System Context

``` mermaid
flowchart TB
    U[User]
    subgraph Android["EverHabit Android Application"]
        UI[Compose UI]
        VM[ViewModels]
        UC[Domain Use Cases]
        REPO[Repository Interfaces]
        DATA[Repository Implementations]
        DB[(Encrypted Local Database)]
        DS[(DataStore)]
        REM[Reminder Scheduler]
        WID[Home Screen Widgets]
        SEC[Security and Backup]
        IMP[Import and Export]
    end
    OS[Android OS Services]
    FILES[User-selected Files]
    U --> UI
    UI --> VM
    VM --> UC
    UC --> REPO
    REPO --> DATA
    DATA --> DB
    DATA --> DS
    UC --> REM
    REM --> OS
    OS --> WID
    SEC --> DB
    SEC --> FILES
    IMP --> DB
    IMP --> FILES
```

External dependencies are Android operating-system services and
user-selected files. The MVP does not depend on a remote API, analytics
provider, advertising SDK, or authentication service.

## 4. Architectural Principles

-   Domain logic must not depend on Android UI or database
    implementation details.
-   Features must remain usable in airplane mode.
-   UI state must be derived from a single authoritative local data
    source.
-   Database changes must be transactional.
-   Habit history must remain meaningful after schedule changes or
    archiving.
-   Time calculations must use explicit date and timezone rules.
-   Security-sensitive operations must be isolated behind dedicated
    interfaces.
-   Future synchronization must not require rewriting the domain model.
-   Google Play Services must not be a mandatory dependency for the
    Android application.

## 5. Application Architecture

### 5.1 Layered Architecture

``` mermaid
flowchart TD
    subgraph Presentation["Presentation Layer"]
        SC[Compose Screens]
        VM[ViewModels]
        STATE[UI State and Events]
    end
    subgraph Domain["Domain Layer"]
        USE[Use Cases]
        MODEL[Domain Models]
        PORTS[Repository Interfaces]
        ENGINE[Schedule and Streak Engine]
    end
    subgraph Data["Data Layer"]
        REPO[Repository Implementations]
        DAO[Room DAOs]
        MAP[Entity / Domain Mappers]
        LOCAL[(Encrypted Database)]
    end
    subgraph Platform["Platform Services"]
        NOTIF[Notifications]
        WIDGET[Widgets]
        BIO[Biometric Authentication]
        BACKUP[Backup and File Access]
    end
    SC --> VM
    VM --> STATE
    VM --> USE
    USE --> MODEL
    USE --> PORTS
    USE --> ENGINE
    PORTS -. implemented by .-> REPO
    REPO --> DAO
    DAO --> MAP
    DAO --> LOCAL
    USE --> NOTIF
    USE --> WIDGET
    USE --> BIO
    USE --> BACKUP
```

**Presentation layer** - Displays screens and collects user
interactions. - Uses ViewModels to expose immutable UI state. - Must not
directly query Room or perform business calculations. - Uses
lifecycle-aware collection of flows.

**Domain layer** - Contains habit, schedule, check-in, streak, and goal
rules. - Defines repository interfaces and use cases. - Remains
independent of Android framework classes. - Owns calculations that need
deterministic unit tests.

**Data layer** - Implements repositories. - Maps database entities to
domain models. - Owns database transactions, queries, and persistence. -
Preserves data integrity.

**Platform integration layer** - Encapsulates Android-specific
functionality such as notifications, widgets, biometric authentication,
and file access. - Exposes interfaces to the rest of the application
wherever practical.

### 5.2 MVVM Responsibilities

  Component        Responsibility
  ---------------- -----------------------------------------------
  Compose screen   Render state and send user events
  ViewModel        Manage screen state and invoke use cases
  Use case         Perform one business operation
  Repository       Abstract data access
  DAO              Execute database queries
  Domain model     Represent business concepts
  Mapper           Convert between persistence and domain models

Use `StateFlow` for observable screen state and Kotlin coroutines for
asynchronous work. UI events should be handled in the ViewModel or a
dedicated presentation coordinator, not in composables as business
logic.

### 5.3 Error Handling

Use typed domain-level errors for expected failures, such as:

-   Invalid check-in value.
-   Habit not found.
-   Duplicate check-in.
-   Invalid schedule.
-   Backup password mismatch.
-   Unsupported import format.
-   Database migration failure.

Unexpected exceptions must not log habit names, notes, check-in values,
passwords, or encryption keys. User-facing errors should explain what
happened and what action is available.

## 6. Modular Project Structure

``` text
EverHabit/
├── app/
│   └── src/
├── core/
│   ├── common/
│   ├── model/
│   ├── database/
│   ├── datastore/
│   ├── security/
│   ├── notifications/
│   ├── backup/
│   ├── importexport/
│   ├── designsystem/
│   └── navigation/
├── domain/
│   ├── habit/
│   ├── schedule/
│   ├── checkin/
│   ├── streak/
│   ├── insights/
│   └── achievement/
├── data/
│   ├── habit/
│   ├── schedule/
│   ├── checkin/
│   ├── backup/
│   └── importexport/
├── feature/
│   ├── dashboard/
│   ├── habits/
│   ├── checkin/
│   ├── calendar/
│   ├── insights/
│   ├── reminders/
│   ├── achievements/
│   ├── backup/
│   └── settings/
├── wear/
│   └── app/
├── build-logic/
├── gradle/
├── docs/
├── .github/
├── LICENSE
├── NOTICE
└── README.md
```

The `wear` module can be introduced as a separate Android application
module when Wear OS development begins. It should reuse
platform-independent domain logic where practical, without making the
phone application depend on Wear OS libraries.

**Module dependency rules**

-   `feature` modules may depend on `domain` and approved `core`
    modules.
-   `domain` must not depend on `data`, `feature`, or Android UI
    modules.
-   `data` implements interfaces defined by `domain`.
-   `core:database` must not contain business rules.
-   `core:security` must not expose raw encryption keys to feature
    modules.
-   `app` assembles modules and configures dependency injection.
-   `wear:app` must not be required to build or run the Android phone
    application.

Start with logical separation, but avoid creating a separate Gradle
module for every small class. Extract modules when they establish a
meaningful boundary or independent build/test responsibility.

## 7. Core Feature Architecture

### 7.1 Habit Management

A habit is a user-defined activity with a tracking type and schedule.

Supported tracking types:

-   **Binary:** Completed or not completed.
-   **Numerical:** Record a numeric value, such as litres of water.
-   **Count-based:** Record repetitions or occurrences.
-   **Duration-based:** Record elapsed time, such as minutes of reading.

The domain layer validates values and applies the habit configuration.
UI components should adapt to the selected tracking type rather than
implement separate persistence paths.

### 7.2 Scheduling Engine

The schedule engine is a core domain component. It determines when a
habit is expected to occur.

It must support: - Selected weekdays. - Daily schedules. - Custom
recurring schedules. - Start and optional end dates. - Schedule edits
without rewriting historical records. - Local-date-based occurrence
calculation.

A schedule edit creates a new effective schedule period or version. The
system must preserve the schedule that applied to historical dates so
previous streak and completion calculations remain reproducible.

### 7.3 Check-in Engine

Check-ins are recorded against a habit and a scheduled occurrence.

Recommended statuses:

  Status      Meaning
  ----------- ---------------------------------------------------
  Completed   User completed the habit
  Missed      Scheduled opportunity passed without completion
  Skipped     User explicitly marked the opportunity as skipped

A skipped occurrence must not silently count as a completion. Its effect
on streaks should be governed by an explicit product rule rather than
assumed equivalent to a completed check-in.

Persistence should support an optional value, duration, and note
according to the habit type. Validation belongs in the domain layer.

### 7.4 Streak Calculation

EverHabit uses a configurable missed-occurrence tolerance.

Let: - `T` = user-configured tolerated missed scheduled occurrences. -
`M` = consecutive missed scheduled occurrences. - `C` = a completed
scheduled occurrence.

A streak is broken when:

`M > T`

    Tolerance   Consecutive misses Result
  ----------- -------------------- ------------------
            0                    1 Streak breaks
            1                    1 Streak continues
            1                    2 Streak breaks
            2                    2 Streak continues
            2                    3 Streak breaks

The streak engine must evaluate scheduled opportunities, not simply
consecutive calendar dates. A habit scheduled on Monday, Wednesday, and
Friday should not lose its streak because Tuesday was not scheduled.

**Calculation rules**

1.  Determine the schedule applicable to each date.
2.  Generate only scheduled occurrences.
3.  Exclude future occurrences from failure calculations.
4.  Count consecutive missed occurrences.
5.  Apply the configured tolerance.
6.  Preserve historical results when schedules change.
7.  Recalculate when the user edits a historical check-in or schedule.

The calculation must be deterministic and independently unit tested.

**Approved skip rule (2026-12-23):** The default policy is
`DOES_NOT_CONSUME_TOLERANCE` (neutral). A skipped occurrence does not
consume tolerance, does not reset the consecutive-miss counter, does not
count as a completion or extend the streak, and consecutive missed
occurrences on either side of a skip concatenate. The engine still
accepts a `StreakPolicy` so `CONSUMES_TOLERANCE` and `BREAKS_STREAK`
remain supported and unit-tested; one policy governs every screen.

**Approved tolerance setting (2026-12-23):** Global (one value for all
habits), integer 0–5, default 1. Stored as an app preference, not on the
habit row.

**Derived missed occurrences (2026-12-23):** `MISSED` is always derived
from the applicable schedule version and the current local date. Only
explicit `COMPLETED` and `SKIPPED` rows are persisted. A scheduled
occurrence strictly before the evaluation date with no row is missed; the
evaluation date's own unrecorded occurrence is pending, not missed.

**Completion rate (2026-12-23):** completed ÷ (completed + missed), with
skipped and pending occurrences excluded from both numerator and
denominator. When the denominator is zero the rate is undefined.

### 7.5 Dashboard and Insights

The dashboard reads aggregated data from domain use cases and
repositories.

It must not calculate streaks independently from the habit details
screen. All screens consume the same streak and completion calculation
results.

Local insights may include: - Completion percentage. - Current and
longest streak. - Weekly and monthly progress. - Habit history. -
Consistency trends.

These are on-device calculations, not user-behavior telemetry.

### 7.6 Reminders and Notifications

Reminder scheduling is an Android platform responsibility behind a
`ReminderScheduler` interface.

Recommended behavior: - Use WorkManager for deferrable background
work. - Use AlarmManager for user-requested reminder times when
appropriate. - Request exact-alarm access only if the feature genuinely
requires it and applicable Android policy permits it. - Handle
notification permission denial on Android 13 and later. - Reconcile
reminder schedules after reboot, timezone changes, device time changes,
and app updates. - Give each reminder a stable identifier to avoid
duplicate schedules. - Explain when Android restrictions may delay
delivery.

The application must not promise exact delivery under Doze, battery
restrictions, or denied permissions. Reminders should remain local and
must not require a push-notification provider.

### 7.7 Home-Screen Widgets

Widgets should use a platform-specific implementation, such as Jetpack
Glance or the appropriate Android AppWidget APIs after compatibility
validation.

Initial widget types: - Today's habit overview. - Individual habit
check-in. - Progress summary.

Widget interactions should invoke the same domain use cases as the main
app. Widget content is a cached presentation of local data; it must not
become a separate source of truth.

## 8. Data Architecture

### 8.1 Database Technology

Use Room as the persistence abstraction with an encrypted SQLite
implementation.

The exact encryption integration must be selected only after
validating: - Compatibility with API 26. - Compatibility with the
selected Room version. - F-Droid buildability. - License compatibility
with GPL-3.0-or-later. - Database migration behavior. - Security
maintenance and update history.

SQLCipher is a candidate, not an unconditional dependency approval. Its
distribution and licensing implications must be reviewed before release.

### 8.2 Proposed Data Model

``` mermaid
erDiagram
    HABIT ||--o{ HABIT_SCHEDULE : has
    HABIT ||--o{ CHECK_IN : records
    HABIT ||--o{ REMINDER : configures
    HABIT ||--o{ HABIT_GOAL : targets
    CATEGORY ||--o{ HABIT : groups
    HABIT {
        string id PK
        string name
        string description
        string tracking_type
        string unit
        string category_id FK
        boolean archived
        datetime created_at
        datetime updated_at
    }
    HABIT_SCHEDULE {
        string id PK
        string habit_id FK
        string schedule_type
        string schedule_config
        date effective_from
        date effective_until
    }
    CHECK_IN {
        string id PK
        string habit_id FK
        string schedule_id FK
        date occurrence_date
        string status
        decimal numeric_value
        integer duration_seconds
        string note
        datetime created_at
        datetime updated_at
    }
    CATEGORY {
        string id PK
        string name
    }
    REMINDER {
        string id PK
        string habit_id FK
        string local_time
        string days_config
        boolean enabled
    }
    HABIT_GOAL {
        string id PK
        string habit_id FK
        string goal_type
        decimal target_value
    }
```

This is a logical model, not final SQL DDL. Column types, indexes,
constraints, and normalized schedule representation will be specified
during database implementation.

### 8.3 Data Rules

-   Use UUIDs for primary identifiers to support future synchronization.
-   Store occurrence dates as date-only values, not UTC timestamps.
-   Store creation and modification instants separately from occurrence
    dates.
-   Keep historical check-ins when a habit is archived.
-   Do not delete old schedules when a schedule changes.
-   Use database transactions for multi-record operations.
-   Add indexes for habit ID, occurrence date, and relevant schedule
    lookups.
-   Define a unique constraint for the chosen check-in identity.

**Check-in identity decision:** The recommended initial rule is one
check-in per habit per scheduled occurrence. If a habit needs multiple
entries on the same day, those entries should be aggregated or
represented as child records under that occurrence. This avoids
accidental duplicate check-ins while leaving room for count-based and
duration-based tracking.

### 8.4 Time and Timezone Handling

Date-sensitive behavior is particularly important for habit tracking.

The architecture distinguishes: - **Occurrence date:** The local
calendar date the habit belongs to. - **Event instant:** The actual
instant at which a check-in was recorded. - **Timezone context:** The
timezone used to interpret the schedule.

A device timezone change must not silently move historical check-ins to
another date. The schedule engine should use an explicitly defined
timezone policy, with tests for daylight-saving transitions, midnight
boundaries, and travel across timezones.

The default product behavior should be based on the device's current
local calendar, while preserving the original occurrence date for
historical records.

## 9. Security Architecture

### 9.1 Security Objectives

EverHabit should protect habit records, personal notes, progress
history, backups, and application settings against unauthorized access.

The MVP security model must not depend on a remote authentication
service.

### 9.2 Local Database Encryption

Recommended key architecture:

``` mermaid
flowchart TD
    K[Android Keystore]
    MK[Database Key Material]
    DBK[Database Encryption Key]
    SQL[Encrypted SQLite Database]
    K --> MK
    MK --> DBK
    DBK --> SQL
```

Implementation requirements:

1.  Generate cryptographically secure random key material.
2.  Protect key material using Android Keystore.
3.  Use an appropriate authenticated or vetted database encryption
    mechanism.
4.  Never hardcode encryption keys or store raw keys in ordinary
    preferences.
5.  Keep key handling inside security/data infrastructure.
6.  Handle unavailable or invalidated keys without silently replacing
    them and losing access to existing data.
7.  Provide a documented recovery path through user-created encrypted
    backups.

Not all API 26 devices provide the same hardware-backed Keystore
guarantees. The application must check platform capabilities and avoid
claiming hardware-backed protection where it cannot verify it.

### 9.3 Biometric App Lock

Use AndroidX Biometric for optional application access protection.

Biometric authentication is an additional access-control layer. It is
not a replacement for database encryption.

The app must define behavior for: - No biometric hardware. - No enrolled
biometric. - Biometric enrollment changes. - Device credential
fallback. - Authentication cancellation. - Lock timeout and
backgrounding.

Users must retain a supported way to access the app if biometrics are
unavailable, subject to the selected device-credential policy.

### 9.4 Encrypted Backup Architecture

Backups must be portable between supported devices and protected by a
user-defined password.

The actual backup should be a single versioned archive or container
rather than a directory users must manually assemble.

**Encryption proposal** - Authenticated encryption: AES-256-GCM. -
Password-based key derivation: Argon2id, if a suitable maintained
implementation, licensing, and device-performance profile are
validated. - Alternative: PBKDF2-HMAC-SHA-256 with a benchmarked,
sufficiently strong work factor. - Generate a unique random salt for
every backup. - Generate a unique nonce for every encryption
operation. - Store algorithm identifiers, KDF parameters, format
version, and salt in the backup header. - Authenticate metadata as part
of the encrypted container design. - Validate the complete archive
before restoring data.

Do not hardcode an arbitrary KDF iteration count. Benchmark low-end
supported devices and select parameters that provide meaningful
resistance to password guessing without making legitimate backup and
restore impractical.

**Restore flow**

``` mermaid
flowchart TD
    A[Select Backup File]
    B[Read Versioned Header]
    C[Request Password]
    D[Derive Decryption Key]
    E{Authentication Successful?}
    F[Reject and Explain]
    G[Validate Payload and Schema]
    H[Preview Restore]
    I[Transactional Restore]
    J[Verify Database Integrity]
    A --> B --> C --> D --> E
    E -->|No| F
    E -->|Yes| G --> H --> I --> J
```

A failed restore must not leave the user's existing database partially
overwritten. Restore should use a staging database or a transactional
replacement strategy with a verified rollback path.

### 9.5 CSV Export and Import

CSV is an interoperability feature, not a secure backup format.

-   Export only when explicitly initiated by the user.
-   Explain that exported CSV files are not encrypted by EverHabit.
-   Avoid exporting secrets or internal encryption material.
-   Support import preview and field mapping.
-   Validate types, dates, duplicates, and required fields before
    committing.
-   Use transactions for import.
-   Provide a clear import summary and error report.

### 9.6 Permissions and Privacy

The MVP should request only permissions required by enabled features.

  -----------------------------------------------------------------------
  Permission/capability               Reason
  ----------------------------------- -----------------------------------
  Notifications                       Habit reminders

  Exact alarm access, where           User-requested precise reminder
  applicable                          timing

  File access through Storage Access  User-selected import/export/backup
  Framework                           files

  Biometric/device credential         Optional app lock
  -----------------------------------------------------------------------

No mandatory account, contacts access, location access, advertising
identifier, or behavioral analytics permission is required.

## 10. Backup, Restore, and Migration

### 10.1 Backup Service

Define a domain-facing interface such as:

``` kotlin
interface BackupManager {
    suspend fun createBackup(
        destination: BackupDestination,
        password: CharArray
    ): BackupResult

    suspend fun restoreBackup(
        source: BackupSource,
        password: CharArray
    ): RestoreResult
}
```

The final API may change during implementation. Passwords should not be
retained in long-lived objects, logged, or persisted in plaintext.

### 10.2 Backup Versioning

Each backup must include: - Format version. - App version. - Database
schema version. - Encryption algorithm identifier. - KDF identifier and
parameters. - Salt and nonce. - Encrypted payload. -
Integrity/authentication data.

Future versions must support explicit compatibility checks. An
unsupported newer backup must not be treated as an empty or corrupt
backup without explaining the actual reason.

### 10.3 Database Migration

Use Room migration mechanisms and explicit migration tests.

Requirements: - No destructive migration in stable releases. - Test
every supported upgrade path. - Preserve archived habits and history. -
Verify indexes, constraints, and data integrity. - Create a recovery
backup before risky schema transitions where practical. - Document
migration behavior in release notes.

### 10.4 Habo Migration

Habo is the first named migration target.

Do not assume its export schema. Before implementation:

1.  Obtain a representative Habo export file.
2.  Inspect the file structure and field meanings.
3.  Identify habit types, schedule representation, dates, and history
    fields.
4.  Map supported fields to EverHabit domain models.
5.  Identify fields that cannot be represented.
6.  Create anonymized fixtures for automated testing.
7.  Implement a dedicated importer with preview and error reporting.

If the Habo export format cannot represent some historical information,
the importer must report that limitation instead of silently discarding
it.

## 11. Wear OS Architecture

The product requirement is to support both standalone watch usage and
synchronization with the Android phone.

### 11.1 Standalone Operation

The Wear OS app should have: - Its own local database. - Basic habit
listing and check-in. - Offline operation. - Local reminders where
supported. - A compact interface optimized for watch interactions.

The watch must remain usable when the phone is disconnected.

### 11.2 Phone Synchronization

Introduce a synchronization boundary rather than coupling the domain
layer to a particular transport.

``` kotlin
interface DeviceSyncTransport {
    suspend fun sendChanges(changes: List<SyncChange>): SyncResult
    suspend fun receiveChanges(): List<SyncChange>
}
```

The eventual implementation must consider: - Device pairing and
identity. - Offline queues. - Duplicate delivery. - Retry and backoff. -
Data versioning. - Conflict resolution. - User-controlled sync
enablement.

**Platform constraint:** Wear OS Data Layer is a common phone/watch
communication option, but it relies on Google Play Services. Since
EverHabit must not make Google Play Services mandatory, the team must
validate an alternative transport for supported non-GMS configurations
before promising universal phone/watch synchronization.

Therefore, standalone operation and a transport-independent
synchronization interface are architectural requirements. Universal
cross-device sync across every Wear OS distribution is a technical risk
until tested on target devices.

### 11.3 Release Sequencing

Recommended sequencing: - Android phone MVP first. - Wear OS standalone
app in a subsequent release. - Phone/watch synchronization after
transport feasibility and conflict behavior have been validated.

This sequencing preserves the product requirement without putting the
initial phone release at risk.

## 12. Future Synchronization Architecture

Cloud and self-hosted synchronization are not MVP dependencies. However,
the data model should be prepared for them.

### 12.1 Future Sync Components

``` text
Domain
  └── Sync Use Cases
        ├── Sync Repository
        ├── Change Journal
        ├── Conflict Resolver
        └── Sync Transport
              ├── Optional Hosted Service
              └── Optional Self-hosted Service
```

### 12.2 Sync-Ready Data Design

-   UUID identifiers.
-   Created and modified timestamps.
-   Stable record relationships.
-   Explicit deletion markers (tombstones).
-   Schema versioning.
-   Change journal or equivalent synchronization metadata.

### 12.3 Conflict Resolution

Do not assume simple last-write-wins is sufficient for all user data.

For example, two devices might independently record a check-in for the
same occurrence, or edit the same habit schedule while offline.

Recommended future rules: - Independent records merge by stable ID. -
Duplicate check-ins are resolved using occurrence identity and explicit
merge rules. - Schedule changes retain effective-date history. -
Conflicting user edits are surfaced where automatic merging could lose
meaningful information. - Deletes use tombstones so deleted records do
not reappear from another device. - Sync operations must be idempotent.

End-to-end encryption should be part of the future sync threat model,
not retrofitted as an assumption that the server can never see data.

## 13. UI and Navigation Architecture

Use Jetpack Compose and Material 3, with adaptive layouts for phones,
tablets, and foldables.

Proposed top-level destinations: 1. Dashboard. 2. Habits. 3. Calendar.
4. Insights. 5. Settings.

A habit detail screen should expose schedule, tracking type, history,
reminders, and configuration.

**UI principles** - Consistent Material 3 components and design
tokens. - Light and dark themes. - Scalable typography. - TalkBack
labels and meaningful semantic order. - Minimum 48dp touch targets. -
Reduced-motion support. - Clear empty, loading, error, and success
states. - Adaptive navigation for different window sizes. - No essential
information communicated only through color.

The brand name EverHabit is confirmed. Logo, color palette, typography,
and other brand tokens remain to be supplied or approved; they should
not be treated as finalized by this architecture document.

## 14. Build, Dependency, and Distribution Architecture

### 14.1 Build System

-   Gradle Kotlin DSL.
-   Version catalog for dependency management.
-   Centralized dependency and plugin versions.
-   Pinned JDK, Android Gradle Plugin, and Kotlin toolchain.
-   Gradle dependency verification.
-   Separate stable and beta release channels.
-   Build configuration must not embed secrets.

### 14.2 Distribution Variants

  -----------------------------------------------------------------------
  Channel                             Purpose
  ----------------------------------- -----------------------------------
  GitHub Releases                     Direct APK distribution and source
                                      release

  F-Droid                             Open-source distribution and
                                      independent build verification

  Google Play                         Mainstream Android distribution
  -----------------------------------------------------------------------

Build variants should differ only where necessary for distribution. Core
functionality and data behavior must remain consistent.

Any channel-specific service integration must be optional and isolated.
The app must not require Google Play Services for its core
habit-tracking features.

### 14.3 Reproducible Builds

Reproducible builds are a release requirement.

Controls: - Pin toolchain and dependency versions. - Avoid unpinned
dynamic dependency versions. - Use dependency verification and
checksums. - Avoid undeclared or unverified build-time downloads. - Keep
generated artifacts deterministic. - Document the exact release build
environment. - Compare independently produced artifacts. - Publish
checksums and build provenance.

A successful GitHub Actions build does not by itself establish
reproducibility. Independent artifact comparison is required.

### 14.4 Dependency Governance

Every dependency must be reviewed for: - License compatibility with
GPL-3.0-or-later. - Maintenance and security history. - API 26
compatibility. - Offline behavior. - F-Droid build compatibility. -
Unnecessary network or telemetry behavior. - Binary or proprietary SDK
requirements.

Maintain a dependency inventory and third-party notices. Avoid
dependencies that introduce tracking or require a proprietary service
for essential functionality.

## 15. Testing Strategy

Testing must cover domain correctness, data integrity, security,
accessibility, and distribution---not only screen behavior.

  Test level            Main responsibility
  --------------------- ------------------------------------------------
  Unit tests            Domain rules, validation, streaks, schedules
  Repository tests      Persistence behavior and data mapping
  Database tests        Constraints, transactions, and migrations
  Integration tests     Backup, restore, reminders, and import/export
  UI tests              Main user journeys and screen states
  Accessibility tests   TalkBack, scaling, contrast, and touch targets
  Security tests        Key handling, encryption, malformed backups
  Build tests           F-Droid compatibility and reproducibility

### 15.1 Critical Test Scenarios

**Habit and schedule** - Every supported tracking type. - Daily,
selected-weekday, and custom schedules. - Schedule changes with
historical records. - Archived and restored habits. - Duplicate and
invalid check-ins.

**Streak engine** - Tolerance of zero, one, and multiple missed
occurrences. - Non-scheduled days. - Future occurrences. - Schedule
changes. - Explicit skips. - Historical check-in edits. - Month/year
boundaries and daylight-saving transitions.

**Persistence** - App process termination during a write. - Device
restart. - Database migration from every supported schema version. -
Low-storage conditions. - Database corruption recovery behavior.

**Backup and import/export** - Correct password and incorrect
password. - Corrupted or truncated backup. - Unsupported backup
version. - Large backup. - Interrupted restore. - Duplicate CSV
records. - Malformed dates and numeric values. - Native CSV
export/import round trip. - Habo importer tests using verified fixtures.

**Platform** - Android API 26 and representative newer Android
versions. - Notification permission denied. - Exact alarm access
unavailable. - Reboot and timezone change. - Widget refresh and
stale-state recovery. - Airplane mode and no-GMS environment.

### 15.2 Quality Gates

These are proposed release targets, not existing performance claims:

-   100% pass rate for critical schedule and streak test cases.
-   100% pass rate for supported database migration tests.
-   100% pass rate for valid backup restore test cases.
-   100% native CSV round-trip correctness for supported fields.
-   No unresolved critical or high-severity security findings.
-   All primary workflows usable with TalkBack.
-   No required network access for MVP core workflows.
-   Stable release build reproducibility independently verified.

## 16. Observability and Diagnostics

EverHabit's privacy commitments mean the MVP must not transmit
behavioral analytics or install third-party telemetry SDKs.

Diagnostics should be local and user-controlled: - Crash information may
be available through Android system diagnostics. - Provide an option to
create a user-reviewed diagnostic report. - Remove habit names, notes,
values, file paths, and sensitive device data from reports by default. -
Never include passwords, tokens, or encryption key material. - Do not
transmit reports automatically.

A future opt-in diagnostic or crash-reporting capability would require a
separate privacy review and explicit user consent.

## 17. Threat Model

  -----------------------------------------------------------------------
  Threat                              Mitigation
  ----------------------------------- -----------------------------------
  Unauthorized access to app data     Encrypted database and optional app
                                      lock

  Extraction of app files             Keystore-protected key material

  Backup file theft                   Password-based authenticated
                                      encryption

  Brute-force attempts against backup Strong password KDF and unique salt

  Backup tampering                    Authenticated encryption and
                                      validation

  Malformed import files              Strict parsing, size limits, and
                                      transactional import

  Database corruption                 Integrity checks and
                                      user-controlled backups

  Sensitive data in logs              Redaction and minimal logging

  Malicious dependencies              Dependency review and verification

  Supply-chain compromise             Protected release workflow and
                                      artifact verification

  Unauthorized sync in future         Explicit pairing, authentication,
  versions                            and encryption
  -----------------------------------------------------------------------

**Limitations:** Device compromise, rooted devices, malicious
accessibility services, screen capture, and a compromised operating
system can weaken local protections. EverHabit should not claim to
defend against every form of device-level compromise.

## 18. CI/CD and Release Workflow

``` mermaid
flowchart TD
    A[Pull Request]
    B[Static Analysis and Formatting]
    C[Unit and Domain Tests]
    D[Database and Integration Tests]
    E[Compose UI and Accessibility Tests]
    F[Build Debug Variants]
    G{All Checks Pass?}
    H[Review and Merge]
    I[Version and Changelog]
    J[Build Release Artifacts]
    K[Independent Reproducibility Check]
    L[Sign and Verify Artifacts]
    M[Publish Stable or Beta]
    A --> B --> C --> D --> E --> F --> G
    G -->|No| A
    G -->|Yes| H --> I --> J --> K --> L --> M
```

### 18.1 Pull Request Pipeline

Every pull request should run: - Formatting and static analysis. -
Kotlin compilation. - Unit tests. - Database and migration tests. -
Relevant Compose UI tests. - Dependency and license checks. - Debug
build generation.

Changes to security, backup, database, or release configuration should
require additional review.

### 18.2 Release Pipeline

Stable and beta releases should have separate versioning and
distribution processes.

Each stable release should include: - Version number and release
notes. - Source code tag. - APK or approved distribution artifacts. -
SHA-256 checksums. - License and third-party notices. - Build provenance
and reproducibility verification results. - Known issues and upgrade
notes.

Signing keys must be managed securely and must never be committed to the
repository.

## 19. Open-Source Governance and Repository Standards

The repository should include:

``` text
.github/
├── ISSUE_TEMPLATE/
├── PULL_REQUEST_TEMPLATE.md
└── workflows/
docs/
├── architecture/
├── security/
├── development/
└── releases/
```

Required project documents: - `README.md` - `LICENSE` - `NOTICE` -
`CONTRIBUTING.md` - `CODE_OF_CONDUCT.md` - `SECURITY.md` -
`CHANGELOG.md` - `ROADMAP.md` - `ARCHITECTURE.md`

GitHub Issues should be used for bugs and implementation work. GitHub
Discussions should be used for questions, proposals, and broader
community conversations.

The project remains maintainer-led. Contributors can propose changes,
but maintainers retain responsibility for product direction,
architecture decisions, security, and release approval.

## 20. Key Architecture Risks

  -----------------------------------------------------------------------
  Risk                    Impact                  Mitigation / decision
  ----------------------- ----------------------- -----------------------
  SQLCipher and Room      High                    Prototype and validate
  compatibility                                   before locking
                                                  dependency

  API 26 encryption/key   High                    Test on minimum
  support                                         supported Android
                                                  device

  Password KDF            Medium                  Benchmark on lower-end
  performance                                     devices

  F-Droid dependency      High                    Maintain dedicated
  compatibility                                   F-Droid build
                                                  validation

  Wear OS non-GMS         High                    Prototype transport
  synchronization                                 alternatives before
                                                  promising universal
                                                  sync

  Reminder delivery       Medium                  Explain OS limitations
  restrictions                                    and test across Android
                                                  versions

  Timezone and schedule   High                    Keep schedule engine
  complexity                                      isolated and heavily
                                                  tested

  Habo export uncertainty Medium                  Obtain real export
                                                  samples before importer
                                                  development

  Future sync conflicts   High                    Keep stable IDs,
                                                  versioned schedules,
                                                  and tombstones

  Reproducible release    High                    Verify independently
  builds                                          built artifacts
  -----------------------------------------------------------------------

## 21. Implementation Roadmap

  -----------------------------------------------------------------------
  Phase                   Scope                   Exit criteria
  ----------------------- ----------------------- -----------------------
  0\. Technical           Encrypted Room          Architecture risks
  validation              prototype, Keystore,    validated
                          API 26, F-Droid build,  
                          backup encryption       

  1\. Foundation          Gradle structure,       App builds and persists
                          Compose shell, design   encrypted data
                          system, DI, database    

  2\. Core tracking       Habit CRUD, schedules,  Core domain tests pass
                          check-ins, streak       
                          engine                  

  3\. Daily experience    Dashboard, calendar,    Main offline workflow
                          insights, reminders,    complete
                          widgets                 

  4\. Privacy and         App lock, encrypted     Backup and restore
  portability             backup/restore, CSV     verified
                          import/export           

  5\. Open-source release CI/CD, docs, license    Stable release gates
                          audit, reproducible     pass
                          builds                  

  6\. Wear OS             Standalone watch app,   Target devices and
                          followed by phone/watch transport validated
                          sync                    

  7\. Optional            Hosted and self-hosted  Security and merge
  synchronization         sync, conflict          tests pass
                          resolution              
  -----------------------------------------------------------------------

Phase 0 is important: encryption, database compatibility, F-Droid, and
reproducible builds are expensive to retrofit. Validate these before
investing heavily in feature development.

## 22. Decisions Still Requiring Confirmation

  -----------------------------------------------------------------------
  Decision                            Current recommendation
  ----------------------------------- -----------------------------------
  Skipped occurrence and streak       A skip should not count as
  behavior                            completion; decide whether it
                                      consumes the missed-occurrence
                                      allowance

  Multiple check-ins                  One check-in per scheduled
                                      occurrence, with aggregation for
                                      repeated values

  Habo migration                      Obtain a representative export
                                      before defining the importer

  Backup KDF                          Benchmark Argon2id and PBKDF2 on
                                      API 26 devices

  Wear OS synchronization             Validate non-GMS transport options

  Wear OS release                     Standalone and synchronization in a
                                      later release after Android MVP

  Branding                            Confirm logo, colors, and
                                      typography separately

  Database encryption library         Select after compatibility,
                                      license, and security review
  -----------------------------------------------------------------------

## 23. Architecture Acceptance Criteria

The architecture is ready to move into implementation when:

-   [ ] Android application builds with the minimum supported API level.
-   [ ] Core habit functionality works completely offline.
-   [ ] Database encryption and key lifecycle are validated.
-   [ ] Database migration strategy is tested.
-   [ ] Backup encryption and restore are validated.
-   [ ] Schedule and streak logic has comprehensive tests.
-   [ ] Notifications handle Android permission and scheduling
    restrictions.
-   [ ] CSV import/export works without corrupting existing data.
-   [ ] No mandatory Google Play Services dependency exists.
-   [ ] F-Droid build compatibility is verified.
-   [ ] Dependency licenses are reviewed.
-   [ ] CI builds and tests the application.
-   [ ] Stable release reproducibility is independently verified.
-   [ ] Security, contribution, and development documentation is
    available.

## 24. Final Architecture Recommendation

EverHabit should begin as a **modular, local-first Android application
using Kotlin, Jetpack Compose, Clean Architecture, MVVM, and an
encrypted Room-backed database**.

The most important architectural decision is to keep habit schedules,
check-ins, and streak calculations inside a testable domain layer. This
protects the correctness of the application's central functionality as
it grows into Wear OS, optional synchronization, and additional
platforms.

Do not begin by building a cloud backend. First establish a reliable,
private, offline-capable application with secure backup and restore. Add
synchronization only after the standalone data model and conflict rules
are proven.

## 25. Recommended Next Engineering Deliverables

1.  **Technical Spike Document:** Validate Room encryption, Android
    Keystore, API 26 support, backup encryption, F-Droid compatibility,
    and reproducible builds.
2.  **Database Design Document:** Finalize entities, relationships, SQL
    schema, indexes, constraints, and migration strategy.
3.  **API and Domain Specification:** Define use cases, repository
    contracts, schedule rules, check-in behavior, and streak
    calculation.
4.  **UI/UX Specification:** Define navigation, screen requirements,
    design tokens, responsive layouts, and accessibility behavior.
5.  **Implementation Backlog:** Convert the architecture into epics,
    user stories, acceptance criteria, and GitHub issues.

**Recommendation:** Start with the Technical Spike Document before
generating the full Android project. This prevents foundational
choices---especially encryption, F-Droid compatibility, and backup
security---from becoming expensive rework later.
