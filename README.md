<p align="center">
  <img src="assets/Logo_transparent_bg.png" alt="EverHabit logo" width="100">
</p>

<h1 align="center">EverHabit</h1>

<p align="center">
  A private, flexible, open-source habit tracker for Android.<br>
  Local-first, offline, and free of accounts, ads, and telemetry.
</p>

> [!IMPORTANT]
> EverHabit is in active implementation. Core tracking works end to end: create/edit/archive habits, daily and weekday schedules with versioned history, binary check-ins with skip, streaks with configurable tolerance, and an encrypted local database. Calendar, insights, reminders, backup/restore, and numerical/duration check-ins are not implemented yet. Per-story status lives in the [implementation backlog](docs/EverHabit_Implementation_Backlog_v1.0.md); evidence per slice lives in the verification documents under `docs/`.

## Why EverHabit

Most habit trackers ask you to create an account and hand over your daily routines. EverHabit takes the opposite approach:

- **Private by default** — habit data stays on the device, protected by an encrypted database.
- **Offline-first** — every core workflow works without a network connection.
- **Flexible** — track binary, numerical, count-based, or duration-based habits on daily, weekday, or custom schedules.
- **Forgiving streaks** — streaks follow scheduled occurrences, with a configurable missed-occurrence tolerance instead of guilt-driven "don't break the chain" pressure.
- **Portable** — encrypted backup/restore and CSV import/export keep you in control of your data.
- **Open source** — GPL-3.0-or-later, no ads, no subscriptions, no paywalled core features.

## Planned MVP

| Area | Scope |
| --- | --- |
| Habits | Create, edit, archive, and restore habits with four tracking types |
| Schedules | Daily, selected weekdays, custom recurrence, start/end dates, versioned history |
| Check-ins | Complete, skip, and correct occurrences with values, durations, and notes |
| Dashboard | Today's scheduled habits, completion state, and quick check-ins |
| Calendar & history | Completed, skipped, missed, and non-scheduled days |
| Streaks | Scheduled-occurrence streaks with configurable miss tolerance |
| Insights | Completion rate, current/longest streak, weekly and monthly summaries |
| Reminders | Local notifications that respect Android permission and alarm restrictions |
| Widgets | Today overview, individual check-in, and progress summary |
| Security | Encrypted local database, Keystore-protected keys, optional biometric app lock |
| Portability | Password-protected encrypted backups, CSV import/export |
| UX | Material 3 light/dark themes, TalkBack support, adaptive phone/tablet/foldable layouts |

## Technology

| Layer | Choice |
| --- | --- |
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Architecture | Clean Architecture + MVVM |
| Dependency injection | Hilt |
| Persistence | Room with SQLCipher encrypted SQLite (in use; formal approval still pending) |
| Settings | DataStore |
| Background work | WorkManager, AlarmManager for reminders |
| Build | Gradle Kotlin DSL with a version catalog |
| CI/CD | GitHub Actions |
| Minimum Android | 8.0 / API 26 |
| Distribution | GitHub Releases, F-Droid, Google Play |

The app must not require Google Play Services for core functionality.

## Architecture

The planned application is split into four layers with strict dependency rules:

- **Presentation** — Compose screens and ViewModels exposing immutable `StateFlow` UI state. No Room queries or business calculations.
- **Domain** — habit, schedule, check-in, and streak rules, use cases, and repository interfaces. No Android framework or database dependencies.
- **Data** — Room entities, DAOs, mappers, and repository implementations of domain interfaces.
- **Platform** — notifications, widgets, biometrics, file access, and backup adapters behind interfaces.

Schedule and streak logic is deterministic and independently unit tested. Occurrence dates are stored as local dates (never UTC timestamps), and schedule changes create new effective versions instead of rewriting history.

## Repository layout

```text
app/      Android application, entry point, navigation
core/     Design system (theme, tokens, shared components)
domain/   Pure Kotlin domain: models, engines, use cases, ports
data/     Room + encrypted persistence, DataStore settings, Hilt wiring
feature/  Feature modules: today (dashboard), habit, settings, calendar, insights
assets/   Brand assets (logo variants)
docs/     Product, architecture, UX, database, and design specifications
```

## Documentation

| Document | Contents |
| --- | --- |
| [Product Requirements](docs/EverHabit_PRD_v1.0.md) | Vision, personas, functional and non-functional requirements, release scope |
| [Software Architecture](docs/EverHabit_SAD_v1.0.md) | Layers, module boundaries, data, security, sync readiness, roadmap |
| [Technical Spike Plan](docs/EverHabit_Technical_Spike_v1.0.md) | Validation experiments for encryption, API 26, backups, F-Droid, reproducibility |
| [Database Design](docs/EverHabit_Database_Design_v1.0.md) | Entities, constraints, indexes, date handling, migrations |
| [API & Domain Specification](docs/EverHabit_API_Domain_Specification_v1.0.md) | Domain models, repository contracts, use cases, streak semantics |
| [UI/UX Specification](docs/EverHabit_UI_UX_Specification_v1.0.md) | Navigation, screens, interaction patterns, accessibility |
| [Design System](docs/everhabit_design_system.md) | Botanical Bento palette, typography, spacing, motion, components |
| [Implementation Backlog](docs/EverHabit_Implementation_Backlog_v1.0.md) | Epics, stories, acceptance criteria, per-story delivery status, first implementation sequence |
| [Vertical Slice Verification](docs/EverHabit_Vertical_Slice_Verification_v1.0.md) | First end-to-end slice: encrypted Room, create/check-in, dashboard |
| [Streak Slice Verification](docs/EverHabit_Streak_Slice_Verification_v1.0.md) | EH-063: tolerance, neutral skip, derived missed, completion rate |
| [Weekday/Edit/Archive Verification](docs/EverHabit_Weekday_Edit_Archive_Verification_v1.0.md) | EH-051, EH-041, EH-052, EH-042 evidence and gaps |
| [Calendar Slice Verification](docs/EverHabit_Calendar_Slice_Verification_v1.0.md) | EH-080 calendar + EH-081 date detail + EH-064 history editing evidence and gaps |
| [Insights Slice Verification](docs/EverHabit_Insights_Slice_Verification_v1.0.md) | EH-090/091/092 rates, streaks, weekly/monthly summaries evidence and gaps |

## Roadmap

Current status (2026-12-24): phases 0--2 are substantially implemented (encrypted Room on API 26,
Gradle/Compose/Hilt foundation, habit CRUD, schedules, check-ins, streak engine), plus the month
calendar overview and date detail with check-in history editing, plus insights (completion
rates and streak summaries). Stories marked `Done` in the backlog: EH-040, EH-041, EH-042,
EH-050, EH-051, EH-052, EH-060, EH-063, EH-064, EH-080, EH-081, EH-090, EH-091, EH-092. Next up
by backlog sequence: EH-100 reminders (needs the EH-053 timezone decision first). Phase 0 sign-off items that remain open: formal SQLCipher approval,
backup KDF choice, timezone policy (EH-053).

| Phase | Focus |
| --- | --- |
| 0. Technical validation | Encrypted Room, Keystore, API 26, backup encryption, F-Droid, reproducible builds |
| 1. Foundation | Gradle structure, Compose shell, design system, DI, database |
| 2. Core tracking | Habit CRUD, schedules, check-ins, streak engine |
| 3. Daily experience | Dashboard, calendar, insights, reminders, widgets |
| 4. Privacy & portability | App lock, encrypted backup/restore, CSV import/export |
| 5. Open-source release | CI/CD, docs, license audit, reproducible release builds |
| 6. Wear OS | Standalone watch app, then validated phone/watch sync |
| 7. Optional sync | Hosted and self-hosted sync with conflict resolution |

Phase 0 comes first: encryption, API 26 support, F-Droid compatibility, and reproducible builds are expensive to retrofit.

## License

EverHabit is licensed under [GPL-3.0-or-later](https://www.gnu.org/licenses/gpl-3.0.html).
