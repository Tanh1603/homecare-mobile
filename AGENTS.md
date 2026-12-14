# HomeCare Mobile contributor instructions

Follow `PRODUCT.md` (Customer Service-First, Technician Field-Ready) and `DESIGN.md` (HomeCare Emerald, `Be Vietnam Pro`, Material 3 `ColorScheme` + `LocalHcSemanticColors`, `DesignTokens.kt`, `Hc*` components).

## Architecture & stack rules

- Maintain strict layering: `Compose Screen -> Role-Scoped ViewModel -> Repository -> Retrofit API`.
- Keep Customer and Technician ViewModels, models, and navigation scopes strictly separated and cleared on logout or account switch.
- `MaterialTheme.colorScheme` and `MaterialTheme.hcSemanticColors` are the single source of truth for colors (`dynamicColor = false`). Never import raw light/dark hex constants directly into screens or components.
- Use `MaterialTheme.typography`, `HcSpacing`, `HcRadius`, and `HcTouchTarget` consistently across all screens.

## Engineering principles (SOLID, KISS, DRY, YAGNI)

### SOLID
- **Single Responsibility (S)**: Composables render UI state and emit user intents; ViewModels manage `StateFlow`, coroutine lifecycles, and actions; Repositories own network/cache access; pure validators (`TechnicianWorkflowValidator`, etc.) own UI workflow predicates. Never call Retrofit directly from Composables.
- **Open/Closed (O)**: Extend UI through reusable `Hc*` components and theme tokens rather than branching light/dark hex colors or duplicating card layouts per screen.
- **Liskov Substitution (L)**: Keep `@Serializable` DTO fields backward-compatible with nullable defaults so newer APKs handle legacy payloads and vice versa without crashing deserialization.
- **Interface Segregation (I)**: Keep screen UI state classes focused on what the screen actually displays, and keep independent flows (such as independent Search vs. Service Catalog tab) isolated so they do not mutate each other's ViewModel state.
- **Dependency Inversion (D)**: Depend on Repositories, theme tokens (`MaterialTheme.*`), and string resources (`strings.xml`), never hardcoded URLs, hex colors, or client-side pricing formulas.

### KISS
- Prefer native Material 3 components (`DatePicker`, `TimePicker`, `NavigationBar`, `FilterChip`, `LazyColumn` with stable keys) over hand-rolled inputs or manual date/time text fields (`YYYY-MM-DD`, `HH:mm`).
- Keep field workflows concise: surface the next actionable step first, minimize copy clutter, and avoid carousels when a single image exists.
- Never pre-check confirmation checklists by default or fabricate fallback data (`5.0` stars, fake purchase dates, hardcoded "verified store" claims, or blanket warranty promises).

### DRY
- Centralize Vietnamese status/error formatting (`BookingDto.statusVi`, `formatLocalBookingTime`, `HcStatusBadgeColors`, shared fallback "no image" visual) and assignment predicates (`TechnicianWorkflowValidator.hasPendingOffer`, `canWorkOnAssignment`).
- Never display raw backend enum strings (`ORDER_AUTO_ACTIVATED`, `UNKNOWN`, `PartsRequest`, `AVAILABLE`, `NONE`, etc.) in user-facing UI.
- Never scatter raw `11.sp`/`13.sp` font sizes or duplicate `Color(0x...)` literals across screens.

### YAGNI
- Do not introduce a second design system (`CustomerDesignTokens`), extra UI libraries, or client-side dispatch/search/pricing engines—Backend is authoritative.
- Mirror Backend's exact assignment state machine without adding extra client states: `PLANNED` is internal solver state (hide Accept/Decline and Work buttons), only `OFFERED` shows Accept/Decline, and only `COMMITTED` (or legacy `null`) permits field execution.

## Anti-regression guardrails (do not repeat past bugs)

- **Async state & race conditions**: Cancel in-flight jobs or verify the requested resource/device ID before committing async responses to ViewModel state (never leak Device A's care history/schedules onto Device B when switching quickly). Separate per-resource load errors (`*Error`) from transient snackbar errors (`errorMessage`) so API failures never turn into infinite skeletons or misleading empty states.
- **Truthful operational UI**: Never hardcode technician shift status ("Đang trong ca") or label customer `quotedPrice` totals as technician personal earnings. Keep one authoritative shift toggle (secondary pills are read-only indicators).
- **Dark mode, accessibility & responsive layout**: Use theme foreground/container color pairs that meet WCAG AA in both light and dark modes (including selected bottom-navigation labels/icons). Keep interactive touch targets `>= 48dp`, support `fontScale 1.3` without clipping, handle long text/prices cleanly (`maxLines`, ellipsis, or adaptive button rows), and render a real fallback placeholder when product/service images are missing.
- **Time & availability**: Format all booking times consistently in 24-hour `Asia/Ho_Chi_Minh` matching Backend UTC storage; never hardcode fixed 2-hour slot endings for fixed-duration services.
- **Build & test discipline**: Always run Gradle Wrapper (`.\gradlew.bat test`, `.\gradlew.bat assembleDebug`) from `homecare-mobile/` on Windows PowerShell, never system Gradle and never from the repo root.

## Checkout and assignment regression checks

- Give each logical checkout and payment attempt its own stable key. Pass it unchanged through ViewModel, repository and Retrofit. Reuse it after a timeout, lost response or duplicate tap. A fresh UUID inside every payment retry can start a second attempt.
- Retain enough user-scoped state to reconcile an uncertain result after recreation or restart. Once an order exists, continue payment on that order. Refresh server state before offering another attempt. A deliberate new attempt or changed checkout payload needs a new key. Never reuse another account's draft or keys.
- Test unchanged retries, address and cart changes, duplicate taps, process recreation and a late payment response in the checkout tests. Assert the outgoing keys and order IDs as well as the UI result.
- Keep unit selections tied to their order line and device. Only offer returns for eligible delivered units. Clear stale installation choices when the cart changes. Preserve the single-unit installation rule.
- Derive technician actions from the server's current assignment. Refresh after expiry or reassignment. Test missing legacy fields and stale responses. Never infer commitment from a cached offer.
