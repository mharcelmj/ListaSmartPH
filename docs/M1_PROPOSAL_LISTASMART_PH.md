# M1 Project Proposal Brief — ListaSmart PH
**Course:** ITMSD 1 Final Project (4-Week Individual Sprint, Weeks 15–18)  
**Student Name:** ___________________________ | **Section:** ___________  
**App Name:** ListaSmart PH — AI Utang & Suki Tracker  
**Selected AI Track:** Hybrid — **Track B: Computer Vision (Handwritten Lista Scan)** + **Track C: Embedded Process AI (Voice/Note Parser & Polite SMS Reminders)**

---

## 1. Real-World Philippine Problem & Target Users
Filipino *sari-sari* stores and neighborhood vendors rely on handwritten *lista ng utang* notebooks filled with rushed Taglish/Bisaya entries (*"Juan utang sardines, kopiko, mantika 5 pesos"*). Paper notebooks lead to addition errors, lost pages, forgotten partial payments (*bayad*), and awkwardness (*hiya*) when reminding *suki* to settle overdue balances.

**Target Audience:** *Sari-sari* store owners, family neighborhood stores, dorm snack sellers, and small Filipino home vendors.

## 2. Proposed Mobile Solution (Track B Computer Vision + Track C Embedded Process AI)
**ListaSmart PH** is an offline-first Native Android app (Kotlin + Jetpack Compose + Material 3) where Google Gemini performs tasks normal mobile code cannot do:
- **Scan Handwritten *Lista* (Track B — Gemini Multimodal Vision):** Store owners snap a photo (Camera or Android Photo Picker) of a handwritten paper *utang* notebook page or scratch receipt. The app fixes EXIF orientation, resizes the image (`<= 1280px` longest edge, JPEG 80%), and sends it to Gemini Vision, which reads messy Taglish/Bisaya handwriting into structured JSON cards (Customer, itemized products, quantities, PHP prices, and auto-total).
- **Hands-Free Voice-to-Utang & Manual Form (Track C):** Tap the Mic button while handing groceries over the counter to speak casual Filipino/Taglish shorthand (*"Juan utang dalawang sardines 28, kopiko 14, mantika 5 pesos"*), or enter items directly via Product Name, Qty, and Price.
- **Persistent Room SQLite Ledger + Overpayment Guardrail:** Every product owed and every partial/full *bayad* persists offline, with automatic *sukli* (change) calculation preventing overpayments.
- **1-Tap AI Polite SMS Reminder:** Generates respectful **Taglish, Bisaya, or English** payment reminders pre-addressed to the *suki*'s saved mobile number (`smsto:`) or shared via Messenger.

## 3. Core Screen Map (5+ Cohesive Screens)
1. **Onboarding & Store Setup** (Store Name, Default Credit Limit, Reminder Language, Sample Data)
2. **Lista Dashboard** (Total Unpaid ₱, Collected ₱, Search by suki/product, Filters, Suki Cards)
3. **Quick AI Utang Parser** *(Core Track C)* (Filipino/Taglish/Bisaya input + quick example chips → editable product review cards + auto-total)
4. **Suki Detail Ledger & AI Reminder** (Itemized products owed, Partial/Full *Bayad* sheet, Taglish/Bisaya/English AI reminder with Copy & Share)
5. **Activity History** (Chronological store-wide Utang & Bayad audit trail)
6. **Settings & Key Management** (On-device Gemini API key, honest `OFFLINE DEMO MODE` toggle, store settings)

## 4. Gemini API Reliability & Security
- Calls `POST https://generativelanguage.googleapis.com/v1beta/interactions` using `gemini-4-hydrogen` with automatic `HTTP 503/429` fallback to `gemini-3.5-flash-lite` and strict JSON Schema (`ParsedUtangResponse` & `PoliteReminderResponse`).
- Client-side math reconciliation guarantees exact `qty * unit_price_php` subtotals and totals.
- API keys are never committed (`.gitignore` excludes `local.properties`; runtime entry supported in Settings).
