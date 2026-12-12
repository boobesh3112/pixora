---
name: "PIXORA Design System"
description: "Minimal Material 3 Android dark-theme design system for PIXORA, built around deep obsidian navy surfaces, soft dark slate cards, crisp off-white typography, and luminous blue-to-violet brand accents."
---

## Overview

PIXORA is a mobile-first product catalog and instant-sharing application for merchants and creators. The visual language pairs **Material 3** clarity—generous negative space, crisp typographic hierarchy, and tonal dark surface layering—with PIXORA's signature luminous blue-to-violet brand identity on deep obsidian navy (`#0B1120`) and soft dark slate (`#162032` / `#1E293B`) surfaces. The experience feels fast, trustworthy, and effortless: every screen centers on one primary action with zero visual clutter.

## Colors

The default theme mode is **Dark Theme** (Deep Charcoal / Obsidian Navy). The palette derives from PIXORA's luminous brand gradient (`#3B82F6` to `#8B5CF6`) anchored by deep midnight navy (`#0B1120` / `#0F172A`) and elevated soft dark slate (`#162032` / `#1E293B`) with crisp off-white (`#F8FAFC`) and cool muted slate (`#94A3B8`) typography.

- **Primary:** Luminous electric blue (`#3B82F6` / `#60A5FA`) for primary brand moments, active indicators, and key actions.
- **Secondary:** Luminous violet (`#8B5CF6` / `#A78BFA`) used for brand gradient accents and secondary highlights.
- **Surface & Ink:** Deep obsidian navy (`surface: #0B1120`, `background: #0F172A`) and elevated dark slate (`surface-container-low: #162032`, `surface-container: #1E293B`) paired with crisp off-white (`#F8FAFC`) and cool muted slate (`#94A3B8`) for high-contrast readability.

```yaml
colors:
  brand-blue: "#2563EB"
  brand-violet: "#7C3AED"
  brand-navy: "#0B1120"
  light:
    primary: "#0037B0"
    on-primary: "#FFFFFF"
    primary-container: "#1D4ED8"
    on-primary-container: "#CAD3FF"
    secondary: "#712EDD"
    on-secondary: "#FFFFFF"
    secondary-container: "#8B4EF7"
    on-secondary-container: "#FFFBFF"
    tertiary: "#7F2500"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#A73400"
    on-tertiary-container: "#FFC9B7"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FBF8FF"
    on-background: "#141937"
    surface: "#FBF8FF"
    surface-dim: "#D3D8FF"
    surface-bright: "#FBF8FF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F3F2FF"
    surface-container: "#ECECFF"
    surface-container-high: "#E5E6FF"
    surface-container-highest: "#DEE1FF"
    on-surface: "#141937"
    surface-variant: "#E0E1F4"
    on-surface-variant: "#434655"
    outline: "#747686"
    outline-variant: "#C4C5D7"
    inverse-surface: "#292E4D"
    inverse-on-surface: "#F0EFFF"
    inverse-primary: "#B7C4FF"
  dark:
    primary: "#93C5FD"
    on-primary: "#0B1120"
    primary-container: "#3B82F6"
    on-primary-container: "#F8FAFC"
    secondary: "#C4B5FD"
    on-secondary: "#0B1120"
    secondary-container: "#8B5CF6"
    on-secondary-container: "#F8FAFC"
    tertiary: "#FDBA74"
    on-tertiary: "#431407"
    tertiary-container: "#9A3412"
    on-tertiary-container: "#FFEDD5"
    error: "#FCA5A5"
    on-error: "#450A0A"
    error-container: "#7F1D1D"
    on-error-container: "#FEE2E2"
    background: "#0B1120"
    on-background: "#F8FAFC"
    surface: "#0B1120"
    surface-dim: "#070B16"
    surface-bright: "#1E293B"
    surface-container-lowest: "#0F172A"
    surface-container-low: "#162032"
    surface-container: "#1E293B"
    surface-container-high: "#263349"
    surface-container-highest: "#334155"
    on-surface: "#F8FAFC"
    surface-variant: "#1E293B"
    on-surface-variant: "#94A3B8"
    outline: "#64748B"
    outline-variant: "#2A374C"
    inverse-surface: "#F8FAFC"
    inverse-on-surface: "#0F172A"
    inverse-primary: "#3B82F6"
```

## Typography

**Alatsi** provides geometric, confident display letterforms for brand wordmarks and top-level headlines. **Instrument Sans** handles all UI titles, taglines, body copy, and labels with clean neo-grotesque legibility. **Source Code Pro** is reserved for product SKUs, share codes, and technical metadata.

```yaml
typography:
  display-lg:
    fontFamily: "Alatsi"
    fontSize: 40px
    fontWeight: 400
    lineHeight: 44px
    letterSpacing: 1.5px
  display-lg-mobile:
    fontFamily: "Alatsi"
    fontSize: 32px
    fontWeight: 400
    lineHeight: 36px
    letterSpacing: 1.2px
  headline-lg:
    fontFamily: "Alatsi"
    fontSize: 36px
    fontWeight: 400
    lineHeight: 42px
    letterSpacing: 0.5px
  headline-lg-mobile:
    fontFamily: "Alatsi"
    fontSize: 28px
    fontWeight: 400
    lineHeight: 34px
    letterSpacing: 0.25px
  title-lg:
    fontFamily: "Instrument Sans"
    fontSize: 22px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: 0px
  title-md:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 500
    lineHeight: 24px
    letterSpacing: 0.15px
  body-lg:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0.1px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0.2px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 11px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.4px
  mono-sm:
    fontFamily: "Source Code Pro"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile-first Android layout built on a **4px / 8px** spatial grid with generous 24px page margins and 16px component gutters. Vertical rhythm separates brand focal points from secondary indicators using clean negative space rather than dividers.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 16px
  gutter-lg: 24px
  gutter-xl: 32px
  section: 48px
  page-margin: 24px
```

## Elevation & Depth

Material 3 tonal surface layering (`surface-container-lowest` → `surface-container-low` → `surface-container`) conveys hierarchy without heavy drop shadows. Elevated brand marks and floating surfaces use soft, low-opacity cool-tinted ambient shadows (`rgba(20, 25, 55, 0.08)`).

## Shapes

Friendly, precision-rounded Material 3 geometry: squircle app icons (`24px`–`28px`), pill-shaped indicators (`full`), and `12px`–`16px` cards.

```yaml
rounded:
  sm: 4px
  DEFAULT: 8px
  md: 12px
  lg: 16px
  xl: 24px
  2xl: 28px
  full: 9999px
```

## Motion & Micro-interaction

Motion is crisp, calm, and purposeful. Surfaces enter with standard Material 3 deceleration (`cubic-bezier(0.2, 0, 0, 1)`), while loading indicators use smooth, understated linear or ease-in-out transitions. Respect `prefers-reduced-motion`.

```yaml
motion:
  state-change:
    duration: 150ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 300ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 200ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
  loading-indicator:
    duration: 1400ms
    delay: 0ms
    timingFunction: cubic-bezier(0.4, 0, 0.2, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Direct, crisp, and reassuring. Short phrases over long explanations.
- **Capitalisation:** All-caps for the `PIXORA` wordmark; title/sentence case as specified for taglines (`Your Products, One Tap Away.`); sentence case for UI labels and status messages.
- **Button and action labels:** Action-oriented verb phrases (`Share Catalog`, `Add Product`), never generic `OK` or `Submit`.
- **Empty, loading, and error states:** Splash and loading states stay quiet and minimal—rely on subtle visual progress indicators without verbose loading copy.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Loading** → `@components/loading.html` — `loading-linear`, `loading-linear-2`, `loading-circular`, `loading-circular-2`, `loading-meter`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
