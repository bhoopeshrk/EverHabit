# EverHabit --- Technical Spike and Validation Plan

**Version:** 1.0\
**Date:** 23 November 2026\
**Status:** Proposed engineering validation plan\
**Parent documents:** EverHabit PRD v1.0; EverHabit SAD v1.0

------------------------------------------------------------------------

## 1. Purpose

This document defines time-boxed technical experiments that must be
completed before committing to the full EverHabit implementation. The
purpose is to validate high-risk architectural assumptions early,
especially encrypted persistence, Android API 26 compatibility, backup
encryption, F-Droid buildability, and reproducible builds.

A spike is an experiment, not production code. Each spike must
produce: - A reproducible test project or isolated branch. - A short
record of versions and configuration. - Test results on representative
devices or emulators. - Identified limitations and unresolved risks. - A
recommendation: accept, reject, or investigate further.

## 2. Validation Scope and Priority

  ----------------------------------------------------------------------------
  ID               Spike                             Priority Why it matters
  ---------------- -------------------- --------------------- ----------------
  TS-01            Room + encrypted                  Critical Core user data
                   SQLite compatibility                       must be
                                                              encrypted

  TS-02            Android Keystore key              Critical Database key
                   lifecycle                                  protection and
                                                              recovery

  TS-03            API 26 baseline                   Critical Minimum
                   compatibility                              supported OS

  TS-04            Password-protected                Critical Safe data
                   backup                                     portability

  TS-05            F-Droid-compatible                Critical Distribution
                   build                                      requirement

  TS-06            Reproducible build                    High Release
                   pipeline                                   integrity

  TS-07            Reminder scheduling                   High Android OS
                   behavior                                   restrictions

  TS-08            Wear OS transport        High, later phase Non-GMS sync
                   feasibility                                constraint

  TS-09            Widget compatibility                Medium Launcher and OS
                                                              compatibility

  TS-10            Import performance                  Medium User data
                   and safety                                 integrity
  ----------------------------------------------------------------------------

## 3. Spike Execution Rules

1.  Use a dedicated `spikes/` branch or isolated sample project.
2.  Pin all toolchain and dependency versions.
3.  Do not use real personal data in test fixtures.
4.  Record device model, Android version, API level, build variant, and
    dependency versions.
5.  Include a negative test for every security-sensitive experiment.
6.  Do not treat a successful emulator test as proof of device-wide
    compatibility.
7.  Do not merge experimental shortcuts into production architecture
    without review.
8.  Record all licenses and transitive dependencies.

## 4. TS-01 --- Room and Encrypted SQLite

### Objective

Validate that the selected encrypted SQLite implementation can be used
reliably through Room on API 26 and current Android versions.

### Candidate approach

Evaluate SQLCipher or another maintained encrypted SQLite option. Do not
assume compatibility solely from a sample application or marketing
documentation.

### Experiment

Build a minimal application that: - Opens an encrypted database. -
Creates a table and inserts sample records. - Reads and updates
records. - Closes and reopens the database. - Performs a schema
migration. - Performs a transaction that is intentionally rolled back. -
Rejects opening the database with an incorrect key. - Verifies that the
database file is not readable as ordinary SQLite plaintext.

### Test matrix

-   API 26 emulator/device.
-   One intermediate Android version.
-   Current supported Android version.
-   Low-memory device profile.
-   Cold start and process recreation.
-   Database upgrade from one test schema to another.

### Acceptance criteria

-   Room operations work without bypassing the intended encryption
    layer.
-   Wrong-key behavior is deterministic and safely handled.
-   Migration works while encryption remains enabled.
-   No plaintext database copy is left in application storage.
-   Performance is acceptable for expected habit history sizes.
-   Dependency licenses and F-Droid build implications are documented.

### Deliverables

-   Minimal proof-of-concept repository or branch.
-   Dependency/license assessment.
-   Performance notes.
-   Decision record selecting or rejecting the candidate.

## 5. TS-02 --- Android Keystore Key Lifecycle

### Objective

Validate secure generation, protection, retrieval, and failure handling
for the database encryption key on API 26+.

### Experiment

-   Generate random database key material using a cryptographically
    secure random generator.
-   Protect the key material using Android Keystore.
-   Persist only the protected representation required to recover the
    key.
-   Reopen the database after process death and device restart.
-   Test behavior when the Keystore key becomes unavailable or
    invalidated.
-   Test supported fallback behavior on devices without verified
    hardware-backed storage.

### Acceptance criteria

-   Raw database keys are never stored in ordinary preferences or logs.
-   Key retrieval succeeds during normal supported operation.
-   Invalidated or unavailable keys produce a safe, explicit recovery
    state.
-   The application never silently creates a replacement key and
    presents an empty database as if the user's data were intact.
-   Hardware-backed protection is claimed only when verified.

### Open design question

Define the exact recovery UX for a device whose Keystore-protected key
is permanently unavailable. The likely recovery path is restore from a
user-created encrypted backup.

## 6. TS-03 --- Android API 26 Compatibility

### Objective

Verify that the proposed architecture and selected dependencies support
the minimum Android version.

### Experiment

Create a small app with: - Compose navigation and Material 3. - Room and
encryption. - DataStore. - Hilt. - WorkManager. - AndroidX Biometric. -
File selection through Storage Access Framework. - Notification
scheduling.

Run compile, install, launch, and core interaction tests on API 26.

### Acceptance criteria

-   No dependency silently raises the effective minimum SDK above 26.
-   No required feature crashes because an API is unavailable.
-   Feature-specific fallbacks are documented.
-   The build and tests can run in CI.

## 7. TS-04 --- Password-Protected Backup

### Objective

Validate a versioned backup container with authenticated encryption and
password-based key derivation.

### Candidate design

-   AES-256-GCM for authenticated encryption.
-   Argon2id if a maintained implementation is compatible with project
    licensing and supported devices.
-   Otherwise PBKDF2-HMAC-SHA-256 with a benchmarked work factor.
-   Unique cryptographically random salt per backup.
-   Unique nonce per encryption operation.
-   Versioned header containing algorithm identifiers and KDF
    parameters.
-   Authenticated metadata.
-   No plaintext temporary files.

### Experiment

Test: - Correct password. - Incorrect password. - Modified ciphertext. -
Modified header. - Truncated file. - Unsupported format version. - Large
dataset. - Interrupted export. - Interrupted restore. - Restore into a
non-empty database. - Low-end supported device performance.

### Acceptance criteria

-   Tampering is detected before data is accepted.
-   Wrong passwords do not modify the existing database.
-   Restore is staged or transactional and can roll back.
-   KDF parameters are stored with the backup.
-   Passwords and derived keys are not logged or persisted.
-   No plaintext temporary backup is left behind.
-   Backup and restore complete within an acceptable measured time on
    target devices.

### Security review

The final container format and cryptographic implementation must receive
a focused review before stable release. Do not invent a custom
cryptographic primitive.

## 8. TS-05 --- F-Droid Build Compatibility

### Objective

Confirm that the project can be built and distributed under F-Droid
requirements without proprietary dependencies or undisclosed network
downloads.

### Experiment

-   Build a clean release variant from source.
-   Inspect dependency graph and licenses.
-   Identify dependencies requiring prebuilt binaries or network access
    during build.
-   Remove or isolate proprietary service integrations.
-   Verify app functionality without Google Play Services.
-   Prepare metadata and reproducible build configuration.

### Acceptance criteria

-   Source build does not require private credentials.
-   No mandatory proprietary SDK is included.
-   No unapproved network download occurs during build.
-   License and source requirements are understood.
-   A documented F-Droid packaging path exists.

## 9. TS-06 --- Reproducible Builds

### Objective

Determine whether two independent builds from the same source and
toolchain produce equivalent release artifacts.

### Experiment

-   Pin JDK, Gradle, Android Gradle Plugin, Kotlin, SDK build tools, and
    dependencies.
-   Enable dependency verification.
-   Build from clean environments.
-   Compare unsigned or normalized artifacts using a documented method.
-   Identify nondeterministic metadata and timestamps.
-   Record signing as a separate release operation.

### Acceptance criteria

-   Independent builds can be compared reliably.
-   Any remaining nondeterminism is documented and addressed or
    explicitly accepted.
-   Build instructions are sufficient for an independent contributor to
    reproduce the artifact.

## 10. TS-07 --- Reminder Scheduling

### Objective

Validate reminders across Android permission and background-execution
restrictions.

### Experiment

Test: - Notification permission granted and denied. - Exact-alarm access
granted and denied where relevant. - Reboot. - Timezone change. - Device
clock change. - Doze and battery optimization. - App update. - Multiple
reminders. - Disabled or deleted habit.

### Acceptance criteria

-   Duplicate alarms are not created.
-   Deleted/disabled reminders are cancelled.
-   Reconciliation restores eligible reminders.
-   UI accurately explains permission and OS limitations.
-   The app does not promise guaranteed exact delivery.

## 11. TS-08 --- Wear OS Transport Feasibility

### Objective

Determine how standalone Wear OS operation and phone/watch
synchronization can coexist with the no-mandatory-GMS requirement.

### Experiment

Prototype: - Standalone watch persistence. - A transport abstraction. -
Wear OS Data Layer on a supported GMS device. - At least one alternative
transport candidate for a supported non-GMS configuration, if such
target devices are in scope. - Offline queue and retry behavior.

### Acceptance criteria

-   Watch remains usable without phone connectivity.
-   Sync is idempotent.
-   Duplicate message delivery does not duplicate check-ins.
-   Supported device matrix and limitations are documented.
-   Universal compatibility is not claimed without evidence.

## 12. TS-09 --- Widgets

Validate Glance/AppWidget support on API 26 and current Android
versions, including: - Data refresh. - Check-in action. - Stale state. -
Launcher differences. - Process death. - Accessibility and touch target
behavior.

## 13. TS-10 --- Import Safety and Performance

Validate: - Streaming or bounded-memory CSV parsing. - File size
limits. - Invalid encoding and malformed rows. - Duplicate detection. -
Preview before commit. - Transactional import. - Large-file
responsiveness. - No file path or imported sensitive data in logs.

## 14. Consolidated Decision Register

  ----------------------------------------------------------------------------
  Decision          Evidence required Owner                  Status
  ----------------- ----------------- ---------------------- -----------------
  Encrypted SQLite  API 26, Room,     Engineering            Open
  library           migration,                               
                    F-Droid, license                         
                    tests                                    

  Key lifecycle     Keystore          Engineering/Security   Open
                    prototype and                            
                    recovery test                            

  Backup KDF        Device benchmarks Engineering/Security   Open
                    and security                             
                    review                                   

  Backup container  Tamper and        Engineering            Open
  format            restore tests                            

  F-Droid build     Clean source      Release maintainer     Open
                    build                                    

  Reproducibility   Independent       Release maintainer     Open
                    artifact                                 
                    comparison                               

  Reminder strategy OS/device test    Android engineering    Open
                    matrix                                   

  Wear sync         GMS/non-GMS       Wear engineering       Open
  transport         prototype                                
  ----------------------------------------------------------------------------

## 15. Recommended Execution Order

1.  TS-01 and TS-02 together.
2.  TS-03.
3.  TS-04.
4.  TS-05 and TS-06.
5.  TS-07 and TS-10.
6.  TS-09.
7.  TS-08 when Wear OS work is scheduled.

**Exit condition:** Critical spikes TS-01 through TS-06 have documented
decisions and no unresolved blocker that invalidates the PRD or SAD
baseline.
