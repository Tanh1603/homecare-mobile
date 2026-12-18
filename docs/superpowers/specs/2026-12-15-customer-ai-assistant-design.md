# HomeCare Native Android Customer AI Assistant — Design Specification & Plan B

**Date:** 2026-12-15  
**Branch:** `feat/customer-ai-assistant` (from `develop` @ `319b861`)  
**Principle:** Ponytail Full Mode — reuse existing Jetpack Compose, Material 3 (`Calm Emerald`, `Be Vietnam Pro`, `Hc*` components), OkHttp/Retrofit, `RoleViewModels`, and `CustomerDependencies`. Zero new Gradle dependencies.

## 1. Architecture

```text
feature/customer/ai/
├── AiModels.kt                  # @Serializable REST + SSE + UiBlock DTOs & domain UI state
├── AiApiService.kt              # Retrofit REST endpoints under /api/v1/ai/
├── AiRunStream.kt               # OkHttp WHATWG SSE parser + numeric Redis Stream ID cursor + reconnect
├── AiRepository.kt              # REST + SSE orchestration & localized Vietnamese error mapping
├── AiChatViewModel.kt           # Role-scoped conversation/run lifecycle, idempotent retry, cancel, history
├── AiMessageComponents.kt       # Native user/assistant turns, clarification choices, grounded resource cards
├── AiAssistantScreen.kt         # Full-screen Welcome + Chat + IME-aware Composer
└── AiConversationHistoryScreen.kt # Lightweight conversation list + active-run/history restoration
```

### Network & Timeout Separation (`HomeCareApiClient.kt`)
- Standard REST client keeps `readTimeout = 10s`.
- Add `createAiService()` with `readTimeout = 60s` for `POST /runs` (bounded server-side AI preparation before `202`).
- Add `createAiSseClient()` with `readTimeout = 0s`, reusing `HostFallbackInterceptor`, `CorrelationAndIdempotencyInterceptor`, and `TokenAuthenticator` (no body logging).

### Session Isolation & Guest Guard
- Registered ONLY in `CustomerNavGraph.kt` (never in `TechnicianNavGraph.kt`).
- `AiChatViewModel` is hosted in `RoleViewModels` via `CustomerDependencies.provideAiChatViewModel()`. Logout or account switch calls `RoleViewModels.clear()` → `ViewModel.onCleared()` cancels SSE streams and drops all private state.
- `roleDestination` redirects unauthenticated/Guest sessions to `AppRoutes.LOGIN`.

### Run Lifecycle, Idempotency & SSE Recovery
1. Freeze `message_id` (UUID) + `expected_version` + `TurnInput` before `POST /runs` (`Đang gửi yêu cầu…`).
2. Ambiguous network error keeps the exact frozen `TurnInput` & `message_id` for manual/safe retry.
3. On `202`, subscribe to `GET /runs/{run_id}/stream` with `Last-Event-ID` (numeric `(timestamp, sequence)` comparison, deduplicated).
4. Terminal snapshot without event ID replaces accumulated text; `done` event reconciles with `GET /runs/{run_id}` when needed.
5. Stop calls `POST /runs/{run_id}/cancel` (`Đang dừng…`) and awaits authoritative terminal status (handles completion-vs-cancel race).

### Native UI & Whitelisted Handoff (Matching 4 Target Mockups)
- **Home entry (`SuperAppHomeScreen.kt`):** Compact Calm Emerald `Trợ lý HomeCare AI` card inside scrollable Home content (above Dịch vụ phổ biến), preserving collapsing header, search bar, and 5 bottom nav tabs.
- **Welcome screen:** Compact top bar (Back + `HomeCare AI` + History icon), sparkle icon, `Bạn cần hỗ trợ gì?`, 4 suggestion prompts (`Tìm dịch vụ phù hợp`, `Kiểm tra bảo hành`, `Xem lịch bảo dưỡng`, `Tìm linh kiện thay thế`), IME-aware composer, and `AI có thể mắc lỗi.` disclaimer.
- **Chat & Clarification:** Right-aligned user bubble (`primaryContainer`), full-width assistant content with `HomeCare AI` header, interactive clarification choice cards (`device_choice` sending `turn_type="selection"` + `selected_ref`), and grounded recommendation cards (`service_card`, `product_card`, `warranty_card`, `maintenance_card`, `booking_card`) reusing `HcInlineRatingBadge`.
- **Whitelisted native navigation:** Only validated UUIDs routed to `CUSTOMER_APPLIANCE_DETAIL`, `CUSTOMER_SERVICE_DETAIL`, `CUSTOMER_PROVIDER_DETAIL`, `CUSTOMER_PRODUCT_DETAIL`, `CUSTOMER_BOOKING_DETAIL`, `CUSTOMER_ADDRESS_BOOK`.

## 2. Plan B Tasks
1. **Task B1:** Add `createAiService()` & `createAiSseClient()` in `HomeCareApiClient.kt`.
2. **Task B2:** Implement `AiModels.kt`, `AiApiService.kt`, `AiRunStream.kt`, and `AiRepository.kt`.
3. **Task B3:** Write unit tests for SSE framing/UTF-8/numeric cursor/dedup/snapshot replacement + REST models + `AiChatViewModel` idempotency, cancel race, reconnect, and account isolation.
4. **Task B4:** Implement `AiChatViewModel.kt`, `AiMessageComponents.kt`, `AiAssistantScreen.kt`, and `AiConversationHistoryScreen.kt`.
5. **Task B5:** Wire `AppRoutes.CUSTOMER_AI_ASSISTANT`, `AppRoutes.CUSTOMER_AI_HISTORY`, `CustomerDependencies`, `CustomerNavGraph`, and `SuperAppHomeScreen` entry card.
6. **Task B6:** Run targeted unit tests + `assembleCustomerDebug` + `assembleTechnicianDebug`.

## 3. References
- Android Compose State Hoisting: https://developer.android.com/develop/ui/compose/state-hoisting
- Compose System Insets: https://developer.android.com/develop/ui/compose/system/insets-ui
- Compose Accessibility: https://developer.android.com/develop/ui/compose/accessibility/api-defaults
- PAIR People + AI Guidebook: https://pair.withgoogle.com/guidebook-v2/chapters
- OkHttp: https://square.github.io/okhttp/
