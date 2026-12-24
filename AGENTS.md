# AGENTS.md

## Repository state

Implementation is underway: a Gradle Kotlin DSL project exists with `app`, `core:designsystem`, `domain` (pure Kotlin/JVM), `data`, and `feature` (`today`, `habit`, `settings`, `calendar`, `insights`) modules, plus JVM, instrumented, and Compose test suites. Core tracking is implemented end to end (see backlog `Status:` lines for EH-040/041/042/050/051/052/060/063/064/080/081/090/091/092). Working commands from a worktree root (needs `local.properties` pointing at the Android SDK; copy it from an existing worktree if missing):

```powershell
.\gradlew.bat :domain:test :data:testDebugUnitTest
.\gradlew.bat :app:assembleDebug :app:assembleRelease
.\gradlew.bat :feature:habit:connectedDebugAndroidTest   # one emulator at a time (EverHabitApi26 or Pixel_10)
```

Do not assume Android tooling beyond what runs here; emulator-only passes are not physical-device proof. Follow the Phase 0 spike exit criteria in `docs/EverHabit_Technical_Spike_v1.0.md` for still-open validation items (formal SQLCipher approval, backup KDF, timezone policy).

`docs/` and `assets/` are intentionally tracked. `.gitignore` already covers Gradle/Android build output, IDE files, local configuration, and signing material (`local.properties`, `*.jks`, `*.keystore`, `keystore.properties`, `google-services.json`); keep secrets out of those paths rather than adding new ignore rules after the fact.

`LICENSE` and `README.md` exist at the repository root. `NOTICE`, `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`, `CHANGELOG.md`, and `ROADMAP.md` are required by backlog story EH-160 but do not exist yet. Do not reference them as if present, and do not copy the GPL text without checking the intended license file setup.

## Sources of truth

Read these before changing requirements or architecture. Precedence when documents disagree: PRD/SAD first, then the specialized docs.

| File | Owns |
| --- | --- |
| `docs/EverHabit_PRD_v1.0.md` | Product scope, priorities, release boundary |
| `docs/EverHabit_SAD_v1.0.md` | Layers, modules, data, security, roadmap |
| `docs/EverHabit_Technical_Spike_v1.0.md` | Pre-implementation validation and exit criteria |
| `docs/EverHabit_Database_Design_v1.0.md` | Entities, constraints, date/time rules |
| `docs/EverHabit_API_Domain_Specification_v1.0.md` | Kotlin contracts, use cases, streak/check-in semantics |
| `docs/EverHabit_UI_UX_Specification_v1.0.md` | Navigation, screens, accessibility, copy tone |
| `docs/everhabit_design_system.md` | Visual tokens (Botanical Bento) |
| `docs/EverHabit_Implementation_Backlog_v1.0.md` | Epics, story IDs (`EH-###`), done criteria, per-story delivery status |
| `docs/EverHabit_*_Verification_v1.0.md` | Per-slice verification records: commands, counts, acceptance mapping, gaps |

## Non-negotiable constraints

- Kotlin + Jetpack Compose + Material 3, Clean Architecture + MVVM, Hilt, Gradle Kotlin DSL.
- Minimum API 26; Google Play Services must never be required for core features.
- No accounts, network dependency, telemetry, ads, or analytics SDKs in the MVP. Do not add a network permission for convenience.
- Local data and backups are encrypted. No raw keys in preferences, logs, or source. Never silence a Keystore key failure by replacing the key and presenting an empty database.
- Domain layer must not import Android UI, Room, SQLCipher, or file-picker classes; `data` implements interfaces declared in `domain`.
- Database changes are explicit Room migrations. No destructive migration in stable releases.
- One check-in per habit per scheduled occurrence; no silent duplicate rows.
- Schedule edits create a new effective version; never rewrite historical schedules or check-ins.
- Restore and CSV import must be previewed, transactional, and non-destructive on failure.

## Domain rules that are easy to get wrong

- Occurrence dates are **local dates** (`LocalDate`, ISO `yyyy-MM-dd`), stored separately from UTC event timestamps. Never round-trip a date through UTC midnight.
- Schedule intervals are inclusive start, **exclusive** end (`effectiveUntilExclusive`).
- Non-scheduled days are never misses; future occurrences never break streaks.
- Streak breaks only when consecutive missed scheduled occurrences `M > T` (tolerance `T`). Completed occurrences reset `M`.
- Approved skip policy (2026-12-23): **neutral** (`DOES_NOT_CONSUME_TOLERANCE`). A skipped occurrence does not consume tolerance, does not reset `M`, does not count as a completion or extend the streak; misses before and after a skip concatenate. Other `SkippedOccurrenceBehavior` values stay supported and tested.
- Tolerance is one global preference: integer 0–5, default 1. Validate in the domain; out-of-range values are rejected.
- `MISSED` is always derived (approved 2026-12-23). Only `COMPLETED` and `SKIPPED` rows are persisted. A scheduled occurrence strictly before the evaluation date with no row is missed; today's unrecorded occurrence is pending.
- Completion rate is `completed / (completed + missed)`; skips, pending, and future occurrences are excluded. Zero denominator has no rate.
- Persisted check-in statuses are `COMPLETED` and `SKIPPED`; `MISSED` is always derived from schedule + current date (decided 2026-12-23).
- Tracking types: `BINARY`, `NUMERICAL`, `COUNT`, `DURATION`. Validate values in the domain, not the UI.
- Every screen and widget must use the same streak/insight use cases — never reimplement calculations in a ViewModel or composable.
- IDs are UUID strings; use value classes (`HabitId`, etc.) as defined in the API spec.

## Open decisions — do not pick unilaterally

These are unresolved and affect behavior. Surface them or follow the user's decision:

- Encrypted SQLite library (SQLCipher is a candidate, not approved).
- Backup KDF (Argon2id vs PBKDF2) and parameters — benchmark, don't hardcode iteration counts.
- User-selected vs device-local timezone policy.
- Wear OS sync transport and non-GMS support.
- Final brand approval (logo, palette, typography).

## Design and content

- `docs/everhabit_design_system.md` is the concrete visual direction: dark-first "Deep Canopy" surfaces, mint/amber accents, Fraunces + Plus Jakarta Sans + JetBrains Mono, 4/8 px grid, 48dp targets, 24px bento tiles. The UI/UX spec still lists branding as pending; use these tokens for visual work but do not claim final brand approval.
- The design system references `components/*.html` sticker sheets that do not exist in this repo. Do not assume they can be imported.
- `docs/Logo/Manrope` is the logo/wordmark typeface, not the app UI typography.
- Never convey habit status by color alone; pair with icon, shape, or text.
- Copy is supportive and neutral: "Not recorded yet", "Skipped", "Streak preserved". Avoid "Failed", "Broken", shaming language, and guaranteed-delivery or guaranteed-security claims.

## Working conventions

- Keep new documents in `docs/` consistent with existing ones: versioned filename (`_v1.0`), metadata header, `---` separators, GFM tables, Mermaid for flows.
- Prototype work belongs on a `spikes/` branch or isolated sample per the spike plan; do not merge experimental shortcuts into the production architecture.
- Security-sensitive spikes require negative tests (wrong key, wrong password, tampered or truncated backup) and device/API 26 evidence; an emulator-only pass is not proof.
- If a change alters public product behavior, update the relevant spec and check the backlog acceptance criteria, not only the code.
