# EverHabit --- UI/UX Specification

**Version:** 1.0\
**Date:** 23 November 2026\
**Status:** Functional UX baseline; visual identity pending approval\
**Parent documents:** EverHabit PRD v1.0; EverHabit SAD v1.0

------------------------------------------------------------------------

## 1. Purpose

This document defines the information architecture, navigation, screen
requirements, interaction patterns, responsive behavior, accessibility
expectations, and visual-system foundations for EverHabit.

It is a functional specification, not a finalized visual design. The
application name is confirmed, but logo, color palette, typography, and
final brand assets have not yet been approved.

## 2. UX Goals

-   Make daily check-ins quick and understandable.
-   Make habit setup flexible without overwhelming new users.
-   Explain streaks and missed-occurrence tolerance clearly.
-   Make history and progress easy to inspect.
-   Keep privacy and data portability discoverable.
-   Support accessible use across phones, tablets, and foldables.
-   Maintain consistent behavior across screens and widgets.

## 3. UX Principles

1.  **Clarity over decoration:** The user should always understand what
    is scheduled and what action is available.
2.  **Low-friction check-in:** Common check-ins should require as few
    steps as practical.
3.  **No shame-based design:** Missed habits should be presented
    neutrally.
4.  **Transparent streaks:** Explain why a streak continues or breaks.
5.  **Progressive disclosure:** Keep basic habit setup simple and expose
    advanced configuration when needed.
6.  **Privacy visibility:** Make local-only operation and backup options
    understandable.
7.  **Accessibility first:** Do not rely on color, tiny controls, or
    gestures alone.
8.  **Responsive by design:** Use available space intelligently rather
    than simply stretching phone screens.

## 4. Information Architecture

### 4.1 Top-Level Navigation

1.  Dashboard
2.  Habits
3.  Calendar
4.  Insights
5.  Settings

Use a bottom navigation bar on compact phone layouts where appropriate.
Use a navigation rail or adaptive navigation arrangement on larger
windows.

### 4.2 Navigation Diagram

``` mermaid
flowchart TD
    APP[EverHabit]
    APP --> DASH[Dashboard]
    APP --> HABITS[Habits]
    APP --> CAL[Calendar]
    APP --> INS[Insights]
    APP --> SETTINGS[Settings]
    DASH --> DETAIL[Habit Details]
    HABITS --> CREATE[Create / Edit Habit]
    HABITS --> DETAIL
    CAL --> DAY[Date Details]
    DAY --> DETAIL
    INS --> PROGRESS[Habit Progress Details]
    DETAIL --> CHECKIN[Record Check-in]
    DETAIL --> REMINDER[Reminder Settings]
    SETTINGS --> BACKUP[Backup / Restore]
    SETTINGS --> IMPORT[Import / Export]
    SETTINGS --> SECURITY[Privacy / App Lock]
```

## 5. Global UI Requirements

### 5.1 App Shell

-   Consistent app title and navigation.
-   Adaptive navigation based on window size.
-   Clear primary action for adding a habit.
-   Standard system back behavior.
-   Preserve appropriate screen state when navigating between top-level
    destinations.

### 5.2 Themes

-   Light theme.
-   Dark theme.
-   Follow-system option.
-   Color tokens must be centralized.
-   Contrast must be validated in both themes.

The final brand palette remains an approval item. Use neutral Material 3
tokens in the initial prototype rather than inventing a final brand
identity.

### 5.3 Common States

Every data-driven screen must define: - Loading state. - Empty state. -
Error state. - Content state. - Offline state where relevant. -
Permission-required state where relevant.

Because core data is local, network loading indicators should not appear
for ordinary habit operations.

## 6. Screen Specifications

### 6.1 Onboarding

**Purpose:** Explain the app and help the user create their first habit.

Requirements: - Briefly explain local-first privacy. - Explain that no
account is required. - Allow the user to skip optional guidance. -
Provide a first-habit action. - Do not request notification permission
before explaining its value and the user reaches a reminder-related
step. - Do not require account creation or network access.

Acceptance: - User can complete onboarding offline. - User can skip and
access the dashboard. - Onboarding does not block later use.

### 6.2 Dashboard

**Purpose:** Provide a useful view of today's scheduled habits and quick
actions.

Content: - Current date. - Today's scheduled habit list. - Completion
state. - Quick check-in action. - Current progress summary. - Optional
streak indicator. - Add-habit action.

Interactions: - Tap a habit to open details. - Use quick action for a
simple binary check-in. - Open an appropriate value-entry flow for
numerical, count, or duration habits. - Provide undo or edit affordance
after accidental check-in where feasible.

Empty state: - Explain that no habits are scheduled today. - Offer to
create a habit or inspect all habits.

Do not show non-scheduled habits as missed.

### 6.3 Habits List

**Purpose:** Manage active and archived habits.

Content: - Active habits. - Optional category/filter controls when
categories are introduced. - Archived habits in a separate view or
filter. - Search when the number of habits makes it useful.

Interactions: - Create habit. - Open details. - Edit. - Archive. -
Restore archived habit.

Acceptance: - Archiving retains history. - Destructive actions require
confirmation when data could be lost.

### 6.4 Create/Edit Habit

Recommended progressive flow:

**Step 1 --- Basic information** - Habit name. - Optional description. -
Optional category when available.

**Step 2 --- Tracking type** - Binary. - Numerical. - Count-based. -
Duration-based.

**Step 3 --- Schedule** - Daily. - Selected weekdays. - Custom
recurrence. - Start date. - Optional end date.

**Step 4 --- Goal and reminder** - Optional goal. - Optional reminder. -
Explain notification permission only when relevant.

**Step 5 --- Review** - Show a summary before saving if configuration is
complex.

Validation: - Name cannot be empty. - Weekday schedule cannot be
empty. - End date must be valid. - Tracking type must be compatible with
configured value fields.

### 6.5 Habit Details

Content: - Name and description. - Tracking type and unit. - Current
schedule. - Current streak and tolerance explanation. - Progress
summary. - Recent history. - Reminder state.

Actions: - Record check-in. - Edit habit. - Change schedule. - Configure
reminder. - Archive habit.

When a schedule changes, explain that past history remains associated
with its original schedule.

### 6.6 Check-in Flow

The check-in interface adapts to the tracking type.

  Tracking type    Input
  ---------------- ------------------------
  Binary           Complete action
  Numerical        Numeric input and unit
  Count-based      Integer count
  Duration-based   Duration input

Requirements: - Validate input inline. - Prevent invalid negative values
where unsupported. - Allow optional note. - Show the occurrence date. -
Prevent accidental duplicate occurrence entries. - Provide an edit path
for correcting a record.

### 6.7 Calendar

Purpose: Let users understand historical consistency.

Requirements: - Month navigation. - Clear distinction between completed,
skipped, missed, and non-scheduled dates. - Habit filter or
habit-specific calendar. - Date detail view. - Accessible textual
summary for calendar cells.

Do not communicate status using color alone. Use labels, shapes, icons,
or semantic descriptions as appropriate.

### 6.8 Insights

MVP: - Completion rate. - Current and longest streak. - Weekly/monthly
summary. - Progress over time.

Later: - Heatmap. - Comparisons. - Advanced goal analysis.

Requirements: - Explain the period represented. - Explain denominators
for completion percentages. - Do not count non-scheduled days as
misses. - Provide a textual equivalent for charts.

### 6.9 Reminders

Requirements: - Enable/disable reminder. - Select local time. - Select
applicable days where supported. - Explain notification permission. -
Explain exact-alarm access only if the feature requires it. - Show
current reminder status. - Provide a test or preview experience if
feasible.

When Android blocks or delays a reminder, communicate the platform
limitation without claiming guaranteed delivery.

### 6.10 Backup and Restore

Backup: - Choose destination through Storage Access Framework. - Request
password. - Explain password importance and recovery limitations. - Show
progress. - Confirm successful creation.

Restore: - Select backup. - Inspect backup metadata. - Request
password. - Validate and preview. - Explain whether restore replaces
current data. - Require explicit confirmation before replacement. -
Preserve existing data if validation fails.

### 6.11 Import and Export

CSV export: - Explain that CSV is not encrypted. - Let the user select
supported data scope. - Use a user-selected destination. - Provide
completion status.

CSV import: - Select file. - Detect or map columns. - Preview rows. -
Show validation errors. - Let user choose supported duplicate
behavior. - Commit transactionally. - Present a summary.

Habo import should be a dedicated flow only after its export format is
validated.

### 6.12 Settings

Groups: - Appearance. - Habit behavior and streak tolerance. -
Notifications. - Privacy and app lock. - Backup and data portability. -
About and open-source licenses.

Show app version and license information. Link to project documentation
and community channels when available.

## 7. Streak UX and Language

Streaks are configurable and must be understandable.

Suggested explanatory copy:

> "Your streak is based on scheduled habit days. You can choose how many
> scheduled occurrences you may miss before your streak resets."

Provide a clear **global** tolerance setting covering 0 through 5 missed
occurrences inclusive, defaulting to 1. The control lives under Settings
→ Habit behavior and streak tolerance and shows the current value as a
short picker or stepper, not a free-text field.

When a streak remains active after a miss, explain that the configured
tolerance is being used ("1 of 1 tolerance used"). Avoid language that
shames the user.

**Approved skip copy (2026-12-23):** skipping is neutral. Label the
status `Skipped` and pair it with `Streak preserved` (existing copy:
`"Skipped · Streak preserved"`). A short helper line under the actions
explains: "Skipped days do not use your tolerance and do not break your
streak." Do not imply a skip is a completion or that it adds to the
streak. The Skip action is available for the current day's occurrence
and can be undone; undo removes the skipped record.

## 8. Responsive and Adaptive Layouts

### Compact width

-   Bottom navigation where appropriate.
-   Single-column lists.
-   Full-screen or bottom-sheet forms depending on task complexity.
-   Touch-friendly check-in controls.

### Medium width

-   Navigation rail where appropriate.
-   Optional list/detail two-pane layout.
-   Wider calendar and insight presentation.

### Expanded width

-   Multi-pane habit list and detail.
-   More efficient calendar and chart layouts.
-   Avoid excessive line lengths.
-   Keep primary actions reachable.

Use Android window size classes or current adaptive layout guidance. Do
not infer device type solely from model name.

## 9. Accessibility Requirements

-   TalkBack labels for all interactive controls.
-   Meaningful semantic order.
-   Minimum 48dp touch targets.
-   Scalable text without clipped controls.
-   Adequate contrast in both themes.
-   Reduced-motion support.
-   No color-only status communication.
-   Keyboard navigation where applicable.
-   Charts with textual summaries.
-   Accessible date and calendar interactions.
-   Clear focus indication.

Accessibility must be tested on primary workflows, not left to a final
visual audit.

## 10. Interaction and Feedback Standards

-   Confirm destructive actions.
-   Provide undo for reversible accidental actions where practical.
-   Avoid blocking dialogs for routine actions.
-   Use inline validation.
-   Keep progress indicators for longer import/backup operations.
-   Avoid unnecessary animations.
-   Do not show success before the underlying transaction succeeds.
-   Preserve user-entered values when a recoverable error occurs.

## 11. Notifications and Widgets UX

Notifications: - Concise and actionable. - Avoid exposing sensitive
notes or values on the lock screen by default. - Provide user control
over reminder content where appropriate. - Respect notification channels
and Android settings.

Widgets: - Clearly identify stale or unavailable content. - Use
accessible labels. - Avoid requiring precise gestures. - Check-in
actions should have clear feedback and duplicate protection.

## 12. Content and Tone

Use supportive, neutral, non-judgmental language.

Prefer: - "Not recorded yet" - "Scheduled today" - "Skipped" - "Your
progress" - "Streak continues"

Avoid: - Shame-based language. - Threatening warnings. - Implying that a
missed habit is a personal failure. - Misleading claims about guaranteed
reminders or security.

## 13. UX Analytics and Privacy

The MVP must not include third-party behavioral analytics or transmit
user activity.

Usability research, if conducted, should use explicit consent and
anonymized test data. Diagnostic exports must be user-initiated and
reviewed before sharing.

## 14. UI Acceptance Criteria

-   [ ] All top-level destinations are navigable.
-   [ ] User can create all four habit types.
-   [ ] User can configure daily and weekday schedules.
-   [ ] Check-in controls adapt to tracking type.
-   [ ] Dashboard and details use consistent streak results.
-   [ ] Non-scheduled days are not marked missed.
-   [ ] Calendar has accessible textual status.
-   [ ] Reminder permissions are explained contextually.
-   [ ] Backup and restore include safe preview/confirmation.
-   [ ] CSV export warns that data is not encrypted.
-   [ ] Phone, tablet, and foldable layouts are tested.
-   [ ] TalkBack covers all primary workflows.
-   [ ] Text scaling does not clip essential controls.
-   [ ] Light and dark themes meet contrast requirements.
-   [ ] No essential state is communicated by color alone.

## 15. Open UX Decisions

1.  Final logo and visual identity.
2.  Final brand colors and typography.
3.  Exact dashboard information hierarchy.
4.  Whether habit creation uses a single screen or guided steps.
5.  Skip behavior and its streak explanation.
6.  Multiple check-in UX if repeated measurements are approved.
7.  Widget sizes and customization scope.
8.  Exact chart library and chart interaction behavior.
