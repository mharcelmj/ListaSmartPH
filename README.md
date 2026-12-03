# ListaSmart PH — AI Utang & Suki Debt Tracker

**ITMSD 1 Final Project (DOrSU)** | Native Android (Kotlin + Jetpack Compose + Material 3) | **Hybrid Track B (Computer Vision) + Track C (Embedded Process AI)**

## Overview
**ListaSmart PH** digitizes messy handwritten *lista ng utang* notebooks for Filipino *sari-sari* stores and neighborhood vendors using Google Gemini Multimodal AI:

- **Scan Handwritten *Lista* (Track B — Gemini Vision):** Snap a photo (Camera or Android Photo Picker) of a handwritten paper *utang* list or scratch receipt. The app fixes EXIF orientation, resizes (`<= 1280px`, JPEG 80%), and sends it to Gemini Vision, which extracts the customer name, itemized products, quantities, PHP prices, and auto-calculated total.
- **Hands-Free Voice & Quick Note (Track C — Embedded Process AI):** Tap the Mic button to speak casual Filipino/Taglish/Bisaya shorthand (*"Juan utang dalawang sardines 28, kopiko 14, mantika 5 pesos, bayad sa Friday"*) and convert it straight into structured product cards — or enter items directly via the **Manual Form** (`Product Name`, `Qty`, `Price`).
- **Offline-First Room SQLite Ledger + Overpayment Guardrail:** Every utang product and partial/full *bayad* persists on-device across restarts, with strict overpayment prevention and automatic *sukli* (change) calculation.
- **1-Tap AI Polite SMS Reminder:** Generates respectful **Taglish, Bisaya, or English** payment reminders pre-addressed directly to the *suki*'s saved mobile number (`smsto:`) or shared via Messenger/Viber.

### Screens Built (6 Cohesive Views)
1. **Onboarding & Store Setup** — Store name, default credit limit per suki, reminder language, and optional sample Filipino *suki* data.
2. **Lista Dashboard** — Total Unpaid ₱, Collected ₱, search by suki or product name, filter chips (`All / Unpaid / Over Limit / Paid`), and thumb-zone `+ Log Utang` FAB.
3. **Add Utang (Scan Lista | Voice / Note | Manual Form)** — Unified editable product cart with `- / +` steppers, amber `EST. PRICE` flags when prices are omitted, and live PHP auto-total.
4. **Suki Detail Ledger, Record Bayad & AI SMS Reminder** — Full itemized product history, editable mobile number, overpayment-safe Bayad bottom sheet with *sukli* helper, and 1-tap Taglish/Bisaya/English SMS reminder.
5. **Utang & Bayad Activity History** — Chronological store-wide offline audit trail.
6. **Settings & Security** — On-device Gemini API key override, store profile settings, sample data reset, and an honestly badged **Offline Demo Mode** toggle.

## Tech Stack
- **Language & UI:** Kotlin 2.3, Jetpack Compose (Material 3), Navigation 3, `minSdk 26`
- **Local Persistence:** Room SQLite (`suki_customers`, `utang_entries`, `utang_items`, `payment_records`) + Jetpack DataStore (`Preferences`)
- **AI & Vision Pipeline:** Google Gemini Interactions REST API (`gemini-3.5-flash-lite` → `gemini-3.1-flash-lite` → `gemini-4-hydrogen` resilient fallback) + strict JSON Schema (`kotlinx.serialization`) + `ExifInterface` (`<= 1280px` JPEG 80%) + OkHttp

## API Key Security Setup (Zero Leaked Secrets)
This repository **never** commits API keys (`local.properties` is strictly excluded via `.gitignore`). To run **Live Gemini AI**:
1. Get a free Gemini API key from [Google AI Studio](https://aistudio.google.com/apikey).
2. Copy `local.properties.example` to `local.properties` and add:
   ```properties
   GEMINI_API_KEY=your_gemini_api_key_here
   ```
   *(Or paste your key directly inside the app's **Settings** tab without rebuilding!)*
3. If mobile signal is unavailable during testing, toggle **Offline Demo Mode** in Settings (transparently badged `OFFLINE DEMO MODE` in the UI).

## Build & Verify
```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`
