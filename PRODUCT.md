# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

- **Customers (`Khách hàng` — `customer` product flavor)**: Households booking home repair, maintenance, installation, or warranty services, comparing fixed-price vs quote-required offerings, approving quotations and revised extra costs, tracking technician arrival/completion, accepting work, and optionally managing registered devices or secondary spare-parts orders.
- **Field Technicians (`Kỹ thuật viên` — `technician` product flavor)**: Organization technicians (`ORG_TECHNICIAN`) managing daily shift readiness, prioritizing today's assigned jobs, navigating/contacting customers, checking in on-site, recording diagnostic findings, uploading work photos, requesting parts usage, and submitting job completion.

## Product Purpose

Provide a responsive, field-reliable native Android app enabling customers to book and verify home services effortlessly and technicians to execute on-site workflows with minimal friction.

## Positioning

A **Service-First, offline-tolerant Material 3 mobile client**: Customer navigation consolidates around 5 primary service tabs (`Trang chủ`, `Dịch vụ`, `Hoạt động`, `Thiết bị`, `Tài khoản`) while keeping Commerce (`Sản phẩm`, `Giỏ hàng`, `Đơn hàng VNPAY`) clearly secondary, and Technician screens focus on Today-First field execution governed by `TechnicianWorkflowValidator`.

## Operating Context

- Native Kotlin + Jetpack Compose Material 3 application (`minSdk = 24`, `targetSdk = 36`, `compileSdk = 36`) built in dual `customer` and `technician` flavors.
- Field conditions include bright outdoor glare, dim hallways, one-handed thumb operation during travel, intermittent mobile connectivity (`HcOfflineBanner`), and tight appointment windows.

## Capabilities and Constraints

- **Platform invariants**: Jetpack Compose + Material Design 3 with offline `Be Vietnam Pro` typography (`400`/`500`/`600`/`700`); contextual headers across the 5 Customer tabs (collapsing Home header, isolated full-screen Service Search with account-scoped DataStore recents, `SingleChoiceSegmentedButtonRow` on Activity); edge-to-edge rendering with single-boundary `WindowInsets`; predictive system Back support; `sp` typography verified up to `font_scale >= 1.3x`.
- **Theming constraint**: Brand-locked HomeCare Emerald palette (`dynamicColor = false` by default in `Theme.kt`; Light primary `0xFF0F7A3A`, approved Dark primary target `0xFF15803D` with `Color.White` ink).
- **Workflow & Financial separation**: Direct Service Requests, Diagnostic Visits, Repair Visits, and `Thanh toán trực tiếp` stay visually distinct from e-commerce `VNPAY Đơn hàng`.
- **Plain Vietnamese copy**: Never display raw backend enums (`AC_CLEANING_MAINTENANCE`, `DIAGNOSTIC`, `ORG_TECH`), raw UTC timestamps (`Z`), or internal decision tags (`D-07`, `D-27`).
- **Verification**: Visual verification uses Android emulator/device captures (`adb exec-out screencap`), dark mode (`uimode night yes`), and `font_scale 1.3`.

## Brand Commitments

- Shared HomeCare Emerald brand palette and logo (`HcBrandLogo`) synced with `../PRODUCT.md`, adapted strictly to native Android Material 3 patterns without web/CSS conventions.

## Evidence on Hand

- Implemented Android Compose codebase: `app/build.gradle.kts`, `app/src/main/java/com/tanh/homecare_mobile/ui/theme/`, `ui/components/`, and customer/technician feature screens.
- Shared domain and V2 audit references in `../docs/product/prd.md` and `../docs/audit/ui-ux-v2/UI_UX_REAUDIT_V2.md`.

## Product Principles

1. **Service-First & Today-First Focus**: Lead Customer navigation with core service discovery/tracking and Technician screens with shift status + today's priority visit.
2. **One Valid Contextual Action**: Surface the primary authorized action matching `TechnicianWorkflowValidator` and backend state; show an explicit waiting/blocked state when waiting on another party.
3. **One-Handed Field Ergonomics**: Maintain `>= 48x48 dp` touch targets (`HcTouchTarget`), `>= 8 dp` spacing, clear high-contrast labels (`Color.DarkGray`/`Color.Gray` literals forbidden), and non-overlapping shimmer/spinner loading states.
4. **Honest Offline & Financial Feedback**: Show explicit offline indicators (`HcOfflineBanner`), error + retry views (`HcStateView`), and clear financial consequences before confirming payments, rejections, disputes, or completion acceptance.

## Accessibility & Inclusion

- **WCAG 2.1 AA**: `>= 4.5:1` contrast for normal text and `>= 3:1` for large text/controls in both Light and Dark Android themes.
- **Android Touch Targets**: Minimum `48x48 dp` (`HcTouchTarget.minSize = 48.dp`, button heights `48.dp` / `52.dp`) with `>= 8 dp` separation.
- **Dynamic Type & Insets**: All text in `sp` via `Typography` / `HcTypography`, verified at `font_scale = 1.3` without clipping; full status/nav bar and IME inset clearance.
