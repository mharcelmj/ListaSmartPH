# AI Prompt & Verification Log — ListaSmart PH

**Course:** ITMSD 1 Final Project (Weeks 15–18)  
**Student Name:** Lolo, Leandro Alexis S. | **Section:** IT3F    
**Project:** ListaSmart PH — AI Utang & Suki Debt Tracker (Hybrid: Track B Computer Vision + Track C Embedded Process AI)  
**AI Engineering Tools Used:** Antigravity, Android CLI, Google AI Studio (Gemini API)

---

## 1. Key Prompts Used During Development (4 Key Prompts)

### Prompt 1 — Real-World Pivot & Scope Design
> *"Pivot our Track C Embedded Process AI Android project to a Philippine Utang / Debt Tracker (ListaSmart PH) where typing 'Juan utang a sardines, kopiko, mantika 5 pesos' automatically analyzes the items, computes the total, displays every utang product, tracks partial/full bayad, and drafts polite reminders in Taglish, Bisaya, or English."*
* **Outcome:** Designed the 6-view Material 3 architecture, relational Room SQLite schema (`suki_customers`, `utang_entries`, `utang_items`, `payment_records`), and dual strict JSON contracts (`ParsedUtangResponse` & `PoliteReminderResponse`).

### Prompt 2 — Filipino/Taglish/Bisaya Strict JSON Utang Parser Prompt
> *"Design a domain system instruction and strict JSON schema for Gemini (`gemini-4-hydrogen` / `gemini-3.5-flash-lite`) that extracts customer_name, itemized utang products, quantities, PHP unit prices, price_estimated booleans when prices are omitted, due_note, and grand total from messy Taglish/Bisaya shorthand."*
* **Outcome:** Implemented `GeminiUtangService.kt` with strict `response_format` JSON Schema and Kotlin-side arithmetic reconciliation.

### Prompt 3 — Culturally Polite Multi-Language Payment Reminder Engine
> *"Generate short (<320 char), respectful Filipino payment reminders in Taglish, Bisaya, or English summarizing unpaid balance and recent utang items without sounding harsh, wired to Android Clipboard and Share Sheet."*
* **Outcome:** Built the 1-tap AI Polite Payment Reminder panel inside `SukiDetailScreen.kt` with language filter chips, Copy, and Share actions.

### Prompt 4 — Editable Review UX & Custom Branding
> *"Create touch-first Material 3 review cards (`>= 48dp` targets) so users can tap any AI-parsed utang item (especially amber `EST. PRICE` items) to adjust quantity or PHP price before saving to Room, plus a custom vector adaptive launcher icon."*
* **Outcome:** Implemented interactive `ParsedUtangItemCard`, `UtangItemEditDialog`, `RecordBayadSheet`, and custom `ic_launcher_foreground.xml` / `ic_launcher_background.xml`.

---

## 2. Real Bugs & Integration Issues Caught and Fixed (4 Verified Fixes)

### Fix 1 — Literal Quotes in `local.properties` Breaking API Key Injection
* **Issue Caught:** Adding `GEMINI_API_KEY="AQ...."` with double quotes in `local.properties` caused Java `Properties.load()` to retain literal quotes inside the API key string.
* **Fix Applied:** Stripped surrounding quotes cleanly in `local.properties`, `app/build.gradle.kts`, `ListaPreferencesRepository.kt`, and `GeminiUtangService.kt`.

### Fix 2 — Transient `HTTP 503` High-Demand Failures & 3-Model Resilient Fallback
* **Issue Caught:** During live Voice & Note testing, `gemini-4-hydrogen` repeatedly returned `HTTP 503 (service_unavailable)` under peak demand, whereas `gemini-3.5-flash-lite` and `gemini-3.1-flash-lite` returned `200 OK (completed)` structured JSON in under 1 second.
* **Fix Applied:** Prioritized `gemini-3.5-flash-lite` → `gemini-3.1-flash-lite` → `gemini-4-hydrogen` with automatic transient backoff (`HTTP 500/502/503/504/429`) inside `GeminiUtangService.executeStructuredCall(...)` so Voice, Vision, and Reminder calls stay fast and resilient during oral defense.

### Fix 3 — Coroutine Race Condition When Switching to Offline Demo Mode
* **Issue Caught:** Triggering `setDemoMode(true)` and `analyzeUtangNote()` as two separate `viewModelScope.launch` calls could read stale DataStore state before `demoModeEnabled` finished persisting.
* **Fix Applied:** Created sequential `enableDemoAndAnalyze(...)` and `enableDemoAndGenerateReminder(...)` coroutines in `ListaSmartViewModel.kt`.

### Fix 4 — Client-Side Total & Price Reconciliation Guardrail + Dual Entry UX
* **Issue Caught:** Relying solely on a free-text note box slowed down store owners who already know exact Product Name, Qty, and Price — and LLM-estimated prices must never cause mismatched line subtotals vs. grand total.
* **Fix Applied:** Upgraded the **Add Utang** screen with a Material 3 segmented toggle offering **Itemized Form** (Customer + quick-tap suki chips + Product Name, Qty, Price + common Pinoy staple chips) alongside **AI Quick Note** (Gemini natural-language parser), both feeding into one unified editable cart with live `qty * price` auto-totals.

### Fix 5 — Overpayment Validation & Sukli (Change) Helper Caught During Device Testing
* **Issue Caught:** During real device testing, entering a ₱50 payment against a ₱46 unpaid balance was accepted without validation, allowing recorded payments to exceed total debt and skewing the dashboard's **Collected** KPI.
* **Fix Applied:** Added strict overpayment validation in both `RecordBayadSheet` (`SukiDetailScreen.kt`) and `ListaSmartRepository.recordPayment(...)` rejecting any payment above the remaining unpaid balance, plus an inline **Sukli (Change) calculator** (e.g., ₱50 cash − ₱46 debt = ₱4.00 sukli) with a 1-tap **"Use Exact ₱46.00"** button.

### Fix 6 — Duplicate `LazyColumn` Key Crash After Recording First Bayad (Device Testing)
* **Issue Caught:** Recording a *suki*'s first payment caused an immediate app crash (`IllegalArgumentException: Key "1" was already used`) because `SukiDetailScreen`'s single `LazyColumn` rendered both `utang_entries` (`key = { it.entry.id }`) and `payment_records` (`key = { it.id }`), whose SQLite auto-increment IDs both start at `1L`.
* **Fix Applied:** Namespaced both `LazyColumn` item keys (`"entry_${it.entry.id}"` and `"payment_${it.id}"`) in `SukiDetailScreen.kt` so entry and payment rows can never collide.

### Fix 7 — Upgrading AI Value from Optional Text Form to Essential Multimodal Vision + Voice
* **Issue Caught:** Critical product review revealed that typing items into a manual form was already fast without AI, making text-only parsing feel optional.
* **Fix Applied:** Upgraded **Add Utang** into a **Track B (Computer Vision) + Track C** hybrid by adding **Scan Handwritten *Lista*** (Camera via `FileProvider` + Android Photo Picker + `ExifInterface` orientation fix + `<= 1280px` JPEG 80% compression → Gemini Multimodal Vision JSON extraction) and **Hands-Free Voice-to-Utang** (`RecognizerIntent` → Gemini Parser), giving Gemini an irreplaceable role that regular Android code cannot replicate.

### Fix 8 — Philippine *Tindera* Line-Total Convention & Date Filtering (Real Paper Utang Field Test)
* **Issue Caught:** Testing on an actual handwritten *sari-sari* store *utang* notebook revealed that Filipino store owners write `[Qty] [Product] [Line Total]` (e.g., `"Dodong December 3 2026, 2 Kopiko Twin Pack 40"` where ₱40 is already the total for 2 packs at ₱20 each). Our initial prompt treated trailing numbers as unit prices unless `=` appeared, which doubled the charge (`2 × 40 = ₱80`).
* **Fix Applied:** Updated both the Vision and Text/Voice system instructions in `GeminiUtangService.kt` (plus `OfflineDemoUtangEngine.kt` and unit tests) to default `[Qty] [Product] [Amount]` to line total (`unit_price = amount / qty`) unless explicit unit cues (`each`, `@`, `tig-`) appear, and to ignore header date numbers (`December 3 2026`).

---

## 3. Automated Verification & Pre-Defense Device Checklist

### Completed Verification
- [x] **Live Gemini API Verification:** Confirmed real key authentication and `completed` response via `generativelanguage.googleapis.com/v1beta/interactions`.
- [x] **Gradle APK Build (`assembleDebug`):** Compiled clean installable APK at `app/build/outputs/apk/debug/app-debug.apk`.
- [x] **Unit Tests (`testDebugUnitTest`):** Passed `OfflineDemoUtangEngineTest` verifying `"Juan utang a sardines, kopiko, mantika 5 pesos, bayad sa Friday"`, explicit vs. estimated price detection, multi-quantity math, and Bisaya reminder generation.
- [x] **API Key Security Audit:** Verified zero hardcoded keys in `app/src/` and confirmed `local.properties` is excluded in `.gitignore`.

### Physical Device / Emulator Checklist (Complete Before Week 18 Defense)
- [ ] Install `<LastName>_ListaSmartPH.apk` on an Android phone (API 26+) or emulator.
- [ ] Type `"Juan utang a sardines, kopiko, mantika 5 pesos, bayad sa Friday"` in **AI Utang** with **Live Gemini AI** enabled over Wi-Fi and mobile data → verify itemized cards, amber `EST. PRICE` pills, and auto-total.
- [ ] Tap an item to edit price → confirm live total recalculates → tap **Save to Juan's Lista**.
- [ ] Force-close and relaunch the app → verify Juan's itemized utang persists in Room SQLite.
- [ ] Open Juan's ledger → test **Record Bayad** (partial payment) → confirm remaining balance drops accurately.
- [ ] Tap **Draft Taglish / Bisaya Reminder** → test **Copy** and **Share** sheet.
- [ ] Capture 4–6 screenshots from the running app for your Week 18 UI/UX Design Showcase.
