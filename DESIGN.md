---
name: HomeCare Android
description: Material Design 3 Jetpack Compose tokens, shapes, touch-target and Operate-mode design rules for HomeCare Customer & Technician Android apps
colors:
  brand-primary: "#0f7a3a"
  brand-primary-dark-approved: "#15803d"
  brand-hero-dark: "#0e3a25"
  brand-secondary: "#007b4d"
  brand-accent: "#d97706"
  light-canvas: "#edf2ef"
  light-surface: "#ffffff"
  light-surface-variant: "#e3ebe6"
  light-text-primary: "#111815"
  light-text-secondary: "#52625a"
  light-border: "#d4dfd8"
  dark-canvas: "#090c0b"
  dark-surface: "#111614"
  dark-surface-variant: "#161c19"
  dark-text-primary: "#f1f5f3"
  dark-text-secondary: "#94a39b"
  dark-border: "#232d28"
  rail-obsidian: "#0c1713"
  status-success: "#15803d"
  status-warning: "#b45309"
  status-danger: "#dc2626"
  status-info: "#0f766e"
typography:
  headline:
    fontFamily: "Be Vietnam Pro (res/font, offline)"
    fontSize: "22sp"
    fontWeight: 600
    lineHeight: 1.36
    letterSpacing: "-0.2sp"
  title:
    fontFamily: "Be Vietnam Pro (res/font, offline)"
    fontSize: "18sp"
    fontWeight: 600
    lineHeight: 1.44
  body:
    fontFamily: "Be Vietnam Pro (res/font, offline)"
    fontSize: "14sp"
    fontWeight: 400
    lineHeight: 1.43
  label:
    fontFamily: "Be Vietnam Pro (res/font, offline)"
    fontSize: "14sp"
    fontWeight: 500
    lineHeight: 1.43
  mono:
    fontFamily: "Monospace (HcTypography.monoCode)"
    fontSize: "11sp"
    fontWeight: 500
    lineHeight: 1.45
rounded:
  xs: "4dp"
  sm: "8dp"
  md: "12dp"
  lg: "16dp"
  xl: "24dp"
  full: "999dp"
spacing:
  xs: "4dp"
  sm: "8dp"
  md: "12dp"
  base: "16dp"
  lg: "20dp"
  xl: "24dp"
  xxl: "32dp"
components:
  button-primary:
    backgroundColor: "{colors.brand-primary}"
    textColor: "{colors.light-surface}"
    rounded: "{rounded.md}"
    height: "50dp"
  button-outlined:
    backgroundColor: "{colors.light-surface}"
    textColor: "{colors.brand-primary}"
    rounded: "{rounded.md}"
    height: "50dp"
  status-badge:
    backgroundColor: "{colors.light-surface-variant}"
    textColor: "{colors.status-success}"
    rounded: "{rounded.sm}"
    padding: "4dp 8dp"
---

# Design System: HomeCare Android

## Overview

**Creative North Star: "The Field-Ready Emerald Companion"**

HomeCare Android is a native Kotlin + Jetpack Compose Material Design 3 design system powering both the **Customer** (`customer` flavor) and **Technician** (`technician` flavor) apps. Brand tokens are authored directly in Compose (`ui/theme/Color.kt`, `Theme.kt`, `Type.kt`, `DesignTokens.kt`) and surfaced through shared reusable components (`ui/components/Hc*.kt`). Do not port Web CSS patterns, raw hex literals inside screens, or non-Material controls onto Android.

**Key Characteristics:**
- Brand-locked Material 3 `ColorScheme` (`dynamicColor = false` in `Theme.kt`) pairing `{colors.brand-primary}` with sage-tinted light surfaces and obsidian-emerald dark surfaces.
- Field-legible `sp` typography and strict `48dp` minimum touch targets (`HcTouchTarget.minSize = 48.dp`) designed for outdoor sunlight and one-handed operation.
- Deep forest-obsidian technician hero accents (`{colors.rail-obsidian}`) paired with `HcStatusBadgeColors` domain-aware Vietnamese status tags.

## Colors

Brand and surface roles come from `MaterialTheme.colorScheme` (`LightColorScheme` / `DarkColorScheme` in `Theme.kt`) and `HcStatusBadgeColors` in `DesignTokens.kt`.

### Primary
- **Emerald Primary (`HcBrandPrimary`)** (`{colors.brand-primary}`): Light `colorScheme.primary` with `Color.White` `onPrimary` (`5.43:1` WCAG AA) for primary CTAs and key highlights.
- **Emerald Dark Approved** (`{colors.brand-primary-dark-approved}`): Dark `colorScheme.primary` fill paired with `Color.White` (`5.02:1`), while `{colors.brand-hero-dark}` anchors Technician hero cards and dark semantic hero surfaces.
- **Emerald Secondary (`HcBrandSecondary`)** (`{colors.brand-secondary}`): Supporting accent role and secondary containers (`HcBrandSecondaryContainer`).

### Neutral
- **Sage Canvas & Surface** (`{colors.light-canvas}` / `{colors.light-surface}` / `{colors.light-surface-variant}`): Light screen backgrounds, cards, and variant containers.
- **Obsidian Dark Surfaces** (`{colors.dark-canvas}` / `{colors.dark-surface}` / `{colors.dark-surface-variant}`): True dark Material 3 scheme; never fake dark mode by inverting colors.
- **Semantic Text & Hairline Outlines** (`{colors.light-text-primary}` / `{colors.light-text-secondary}` / `{colors.dark-text-primary}` / `{colors.dark-text-secondary}`): Always read `MaterialTheme.colorScheme.onSurface` and `onSurfaceVariant`.
- **Semantic Status** (`HcStatusSuccess`, `HcStatusWarning`, `HcStatusDanger`, `HcStatusInfo`): Domain-mapped (`GENERAL`, `BOOKING`, `RETURN`, `ORDER`) in `HcStatusBadgeColors.forStatus(...)`.

### Named Rules
**The No-Gray-Literal Rule.** Never use `Color.DarkGray` or `Color.Gray` literals in Compose components; always read `MaterialTheme.colorScheme.onSurface` / `onSurfaceVariant` so dark mode stays legible (`>= 4.5:1`).
**The Semantic-Ink Contrast Rule.** Never stack `Color.White` text over `#16A34A` in filled buttons (`3.30:1`, fails AA); use `#15803D` (`5.02:1`) for dark primary filled CTAs.

## Typography

**Display & Body Font:** Offline `Be Vietnam Pro` (`BeVietnamProFontFamily`, Regular 400 / Medium 500 / SemiBold 600 / Bold 700 under `app/src/main/res/font/be_vietnam_pro_*.ttf`, license at `LICENSES/BeVietnamPro-OFL.txt`) assigned across all Material 3 `Typography` roles and `HcTypography`.
**Label/Mono Font:** `FontFamily.Monospace` (`HcTypography.monoCode`, `11.sp`) strictly for copyable booking/order/device codes — never for ordinary metadata captions (`labelMedium`, `12.sp`).

### Hierarchy (Balanced Comfortable)
- **Display / Headline Large / Medium** (`32.sp` Bold / `22.sp` SemiBold / `20.sp` SemiBold): Screen and primary headings (`Page title = 22sp`).
- **Title Large / Medium / Small** (`18.sp` SemiBold / `16.sp` Medium / `14.sp` Medium): Section titles (`18sp`), card titles (`16sp Medium`), and compact labels.
- **Body Large / Medium / Small** (`16.sp` / `14.sp` / `13.sp` Normal): Primary reading and supporting body copy.
- **Label Large / Medium / Small** (`14.sp` / `12.sp` Medium): Control labels, status pills (`badgeLabel = 12sp Medium`), metadata captions (`captionLabel = 12sp Regular`), and navigation items; price highlights (`HcTypography.priceLarge`) use `18.sp` SemiBold, while metric emphasis uses `HcTypography.metricValue` (`22.sp` Bold) and `heroStatValue` (`26.sp` Bold).

### Named Rules
**The Elastic sp Rule.** Declare every text size in `sp` and verify screens at `font_scale = 1.3` (`adb shell settings put system font_scale 1.3`) so stepper columns and filter chips never clip.

## Layout

- **Material Navigation**: Compact phone screens use a Material 3 `NavigationBar` (`5` customer tabs: `Trang chủ`, `Dịch vụ`, `Hoạt động`, `Thiết bị`, `Tài khoản`). Standalone flows such as independent Service Search (`CUSTOMER_SERVICE_CATALOG?search=true`) hide the bottom navigation bar and isolate route-scoped `BookingViewModel` state + DataStore recents (`RecentServiceSearchStore`).
- **Contextual Headers (Customer Polish)**:
  - **Trang chủ (`SuperAppHomeScreen`)**: Collapsing `ServiceHomeHeader` (`AnimatedContent` synced to scroll direction) paired with in-list quick service shortcuts, priority booking card, and featured services.
  - **Dịch vụ (`ServiceCatalogScreen`)**: Tab mode renders search pill + outlined `"Lọc"` button + category chips + vertical cards directly on `surface`/`background` without redundant TopAppBar or Back arrow; Standalone and Search modes preserve Back navigation.
  - **Hoạt động (`CustomerActivityListScreen`)**: `SingleChoiceSegmentedButtonRow` (`Đang xử lý` / `Lịch sử`) + `FilterChip` row (`Tất cả` / `Dịch vụ` / `Đơn hàng`) without redundant TopAppBar.
  - **Thiết bị (`ApplianceInventoryListScreen`)**: Contextual `"Thiết bị gia đình"` header with household switcher and `+ Thêm thiết bị` primary CTA.
- **System Integration**: Honor edge-to-edge `WindowInsets` cleanly once per scaffold boundary (inner tab screens set `WindowInsets(0, 0, 0, 0)` inside `CustomerMainScaffold`) and predictive system Back gestures (including IME-first dismissal on Search).
- **Touch Targets**: Minimum `48.dp x 48.dp` (`HcTouchTarget.minSize = 48.dp`) for every tappable control, icon button, and action row, separated by at least `{spacing.sm}` (`8.dp`).

## Elevation & Depth

- **Hybrid Material 3**: Standard list and detail cards use `HcRadius.lg` (`16.dp`) with `1.dp` `outlineVariant` borders and `HcElevation.none` (`0.dp`), avoiding stacked drop shadows. Priority active-booking banners and quick shortcuts use subtle tonal fills (`primaryContainer` / `warningContainer`), reserving elevation (`bottomBar = 8.dp`, `dialog = 16.dp`) for bottom bars, FABs, sheets, and dialogs.

## Shapes

- Standardize all Compose shapes on `HcRadius` (`xs = 4.dp`, `sm = 8.dp`, `md = 12.dp`, `lg = 16.dp`, `xl = 24.dp`, `full = 999.dp`) rather than ad-hoc `RoundedCornerShape(...)` literals inside feature screens.
- List/detail cards use `{rounded.lg}` (`16.dp`); buttons and text inputs use `{rounded.md}` (`12.dp`); compact badges (`HcStatusBadge`) use `{rounded.sm}` (`8.dp`).

## Components

### Buttons (`ui/components/HcButtons.kt`)
- **Primary (`HcPrimaryButton`)**: Full-width, `50.dp` height (`> 48.dp`), `HcRadius.md` (`12.dp`), `colorScheme.primary` fill + `onPrimary` content, inline `24.dp` progress indicator on loading.
- **Outlined (`HcOutlinedButton`)**: `50.dp` height, `1.5.dp` primary border (`0.65f` alpha enabled), translucent `primaryContainer` tint (`0.35f` alpha).

### Status Badges (`ui/components/HcStatusBadge.kt`, `HcDispatchBadge.kt`)
- **Style**: `HcRadius.sm` (`8.dp`), `8.dp x 4.dp` padding (`HcSpacing.sm`, `HcSpacing.xs`), `12.sp` SemiBold Vietnamese label mapped by `HcStatusBadgeColors.forStatus(status, domain)`.

### Forms & Bottom Sheets (`ui/components/HcInputs.kt`, `HcFormBottomSheet.kt`, `HcSearchablePickerSheet.kt`)
- **Pattern**: Use Material 3 inputs and bottom sheets (`HcFormBottomSheet`) with `WindowInsets` / IME clearance; preserve inputs on validation, conflict, or network error.

### Feedback & Loading (`ui/components/HcStateView.kt`, `HcEmptyState.kt`, `HcShimmerSkeleton.kt`, `HcOfflineBanner.kt`)
- **Rule**: Keep `HcShimmerSkeleton` cleanly separate from blocking circular spinners (never stack both), distinguish API/network errors (`Retry`) from true empty states, and surface `HcOfflineBanner` when offline.

## Do's and Don'ts

### Do:
- **Do** reuse `HcPrimaryButton`, `HcOutlinedButton`, `HcStatusBadge`, `HcStateView`, `HcEmptyState`, `HcOfflineBanner`, `TechWorkExecutionSheet`, and `BookingCreateAutoDispatchScreen`.
- **Do** validate changes on Android emulator/device (`adb exec-out screencap`) across Light mode, Night mode (`adb shell cmd uimode night yes`), and `font_scale = 1.3`.
- **Do** keep Customer Service flows (`Thanh toán trực tiếp`) visually and financially distinct from Commerce (`VNPAY Đơn hàng`).

### Don't:
- **Don't** hardcode `px` text sizes, sub-`48.dp` touch targets (e.g. `46.dp` buttons), or `Color.Gray` / `Color.DarkGray` literals.
- **Don't** stack a spinner on top of shimmer skeletons, swallow system Back, or leak raw enum strings (`DIAGNOSTIC`, `REPAIR`, `AC_CLEANING_MAINTENANCE`) or UTC `Z` timestamps in UI copy.
- **Don't** apply web CSS/Tailwind rules from `homecare-web/DESIGN.md` to Jetpack Compose screens.
