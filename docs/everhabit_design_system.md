---
name: "EverHabit Botanical Bento"
description: "Calm, local-first Botanical Bento design system for EverHabit featuring Deep Canopy dark surfaces, luminous mint and warm amber accents, Fraunces editorial typography, and tactile bento cards."
---

## Overview

EverHabit is a local-first, privacy-respecting habit tracker designed for daily clarity without guilt or visual noise. The **Botanical Bento** design system pairs a grounded Deep Canopy dark-first aesthetic with asymmetrical bento tiles, editorial serif headings, and crisp tabular metrics. Both dark mode (default) and light mode are supported with high-contrast WCAG AA color pairs.

- **Brand personality:** Calm, botanical, tactile, transparent, and supportive.
- **Target audience:** Individuals building daily routines across Android phones, foldables, and tablets who value privacy, offline reliability, and engaging visual clarity over gamified pressure.
- **Emotional response:** Quiet focus during daily check-ins, tactile satisfaction when logging progress, and neutral clarity when reviewing streaks or missed days.

## Colors

The palette is anchored in Deep Canopy surfaces (`#0E1512` canopy, `#16201C` mossbed, `#1E2C26` leaf, `#2A3B34` rim) paired with Ivory text (`#F2F5F2`), Mist secondary text (`#9FB0A7`), Luminous Mint (`#7CE0B8`) for active progress, and Warm Amber (`#F2B880`) for streak tolerance highlights. Light mode translates these roles onto soft botanical parchment (`#F5F8F6`) and deep botanical mint (`#1B6B4F`).

- **Primary:** Luminous Mint (`#7CE0B8` dark / `#1B6B4F` light) for primary check-in actions, momentum arcs, liquid-fill progress, and active navigation pills.
- **Secondary:** Leaf & Mist tones for supporting chips, filter pills, and secondary actions.
- **Tertiary:** Warm Amber (`#F2B880` dark / `#8C5319` light) used sparingly for streak-tolerance callouts and gentle highlights.
- **Surfaces:** Deep Canopy (`#0E1512`, never pure black) in dark mode and soft botanical parchment (`#F5F8F6`) in light mode, stepped through `surface-container-*` tiers.
- **Status & accessibility:** Color is never the sole indicator of habit status; completed, skipped, missed, and non-scheduled states always pair color with icons, shapes, and explicit text labels.

```yaml
colors:
  success: "#2E7D5B"
  on-success: "#FFFFFF"
  warning: "#8C5319"
  on-warning: "#FFFFFF"
  light:
    primary: "#1B6B4F"
    on-primary: "#FFFFFF"
    primary-container: "#BEEAD7"
    on-primary-container: "#0B2E20"
    secondary: "#476356"
    on-secondary: "#FFFFFF"
    secondary-container: "#D3E4DC"
    on-secondary-container: "#142B20"
    tertiary: "#8C5319"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#FCE0C5"
    on-tertiary-container: "#3B2005"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#F5F8F6"
    on-background: "#101B16"
    surface: "#F5F8F6"
    surface-dim: "#DCE5DF"
    surface-bright: "#FFFFFF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#EBF1ED"
    surface-container: "#E1EAE4"
    surface-container-high: "#D5E1DA"
    surface-container-highest: "#C8D7CE"
    on-surface: "#101B16"
    surface-variant: "#D9E4DD"
    on-surface-variant: "#42544C"
    outline: "#5D7067"
    outline-variant: "#C3D1C9"
    inverse-surface: "#16201C"
    inverse-on-surface: "#F2F5F2"
    inverse-primary: "#7CE0B8"
  dark:
    primary: "#7CE0B8"
    on-primary: "#0B241A"
    primary-container: "#194736"
    on-primary-container: "#A8F0D2"
    secondary: "#9FB0A7"
    on-secondary: "#14211B"
    secondary-container: "#1E2C26"
    on-secondary-container: "#F2F5F2"
    tertiary: "#F2B880"
    on-tertiary: "#2B1906"
    tertiary-container: "#4A2D11"
    on-tertiary-container: "#FAD7B4"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#0E1512"
    on-background: "#F2F5F2"
    surface: "#0E1512"
    surface-dim: "#0E1512"
    surface-bright: "#25362F"
    surface-container-lowest: "#090E0C"
    surface-container-low: "#16201C"
    surface-container: "#1E2C26"
    surface-container-high: "#25362F"
    surface-container-highest: "#2E423A"
    on-surface: "#F2F5F2"
    surface-variant: "#1E2C26"
    on-surface-variant: "#9FB0A7"
    outline: "#6E8278"
    outline-variant: "#2A3B34"
    inverse-surface: "#F2F5F2"
    inverse-on-surface: "#16201C"
    inverse-primary: "#1B6B4F"
```

## Typography

EverHabit pairs **Fraunces** for warm editorial display and screen headings with **Plus Jakarta Sans** for clean, friendly UI controls and body copy. **JetBrains Mono** is used for tabular metrics, streak counts, dates, and quick-increment controls. Levels above `32px` include `-mobile` counterparts.

```yaml
typography:
  display-lg:
    fontFamily: "Fraunces"
    fontSize: 36px
    fontWeight: 600
    lineHeight: 44px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Fraunces"
    fontSize: 30px
    fontWeight: 600
    lineHeight: 38px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Fraunces"
    fontSize: 28px
    fontWeight: 600
    lineHeight: 36px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Fraunces"
    fontSize: 22px
    fontWeight: 600
    lineHeight: 30px
    letterSpacing: 0px
  title-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: 0px
  title-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
  mono-md:
    fontFamily: "JetBrains Mono"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0px
```

## Layout & Spacing

EverHabit adapts across Android window size classes on a strict `4px` / `8px` spacing grid, ensuring minimum `48dp` (`48px`) touch targets for all interactive check-in and navigation controls.

- **Compact width (< 600px, phones):** Single-column fluid bento layout with `16px` horizontal page margins and a floating pill bottom navigation dock across the 5 top-level destinations (Pulse/Dashboard, Habits, Calendar, Insights, Settings).
- **Medium width (600px–839px, foldables & small tablets):** Persistent left navigation rail (`80px` wide) in `mossbed` (`surface-container-low`) with a two-pane bento/detail layout and `24px` page margins.
- **Expanded width (>= 840px, tablets):** Persistent navigation rail paired with a two-pane layout bounded to a comfortable `1200px` max content width so line lengths stay readable.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 16px
  gutter-lg: 24px
  gutter-xl: 32px
  section: 32px
  page-margin: 16px
  page-margin-wide: 24px
  touch-target: 48px
```

## Elevation & Depth

Hierarchy is expressed through **Botanical Tonal Layers** and crisp `1px` `outline-variant` (`rim`) borders rather than heavy drop shadows. Base screens sit on `surface` (`#0E1512` dark / `#F5F8F6` light); bento tiles sit on `surface-container-low` (`#16201C` dark / `#EBF1ED` light) with `1px` `outline-variant` borders; interactive inner chips and active controls step up to `surface-container` (`#1E2C26` dark / `#E1EAE4` light).

## Shapes

Bento tiles use generous `24px` (`rounded-xl`) corners to feel organic and approachable, while nested controls and quick-increment chips step down to `16px` (`rounded-lg`) or `12px` (`rounded-md`). Primary actions, filter pills, and the floating bottom dock use full pill (`9999px`) geometry.

```yaml
rounded:
  sm: 4px
  DEFAULT: 8px
  md: 12px
  lg: 16px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Motion is quick, tactile, and strictly functional. Check-in feedback and liquid-level fills animate smoothly, while sheets and dialogs enter with a decelerating curve (`250ms`). All animations respect `prefers-reduced-motion` and animate only `transform`, `opacity`, and color.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 250ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Supportive, neutral, and matter-of-fact. Never shame-based or gamified-anxious. Say `"Not recorded yet"`, `"Tap ring to log"`, `"Skipped · Streak preserved"`, and `"1 of 2 tolerance"`. Avoid `"Failed"`, `"Broken"`, or `"Don't break the chain!"`.
- **Capitalisation:** Sentence case for all headings, navigation labels, buttons, and form labels (e.g., `"Daily Pulse"`, `"Create habit"`, `"Streak tolerance"`).
- **Terminology:** Use `"Habit"`, `"Check-in"`, `"Scheduled"`, `"Settled"`, `"Skipped"`, `"Preserved"`, and `"Tolerance"` consistently across Dashboard, Habits, Calendar, Insights, and Settings.
- **Button and action labels:** Verb phrases or clear increments (`"Save habit"`, `"+1 glass"`, `"+5"`, `"Undo"`, `"Skip"`), never generic `"OK"` or `"Submit"`.
- **Empty & error states:** Explain calmly why a view is empty (`"No habits scheduled today"`) and offer a clear next action (`"Create a habit"` or `"View all habits"`).
- **Numbers & dates:** Use `tabular-nums` for all counts, percentages, durations, and dates.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html`: `button-primary`, `button-secondary`, `button-tertiary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html`: `card-elevated`, `card-action`, `card-interactive`
- **Chip** → `@components/chip.html`: `chip-filter-selected`, `chip-action`, `chip-with-icon`
- **Input Field** → `@components/input-field.html`: `input-field-text`, `input-field-error`, `input-field-icon`
