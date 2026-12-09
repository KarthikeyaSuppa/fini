# Fini — Privacy-First Personal Finance for India

> **Your money. Your phone. No cloud.**

Fini is a local-only Android personal finance application built for Indian users (`₹` / `en_IN`), combining automated bank & UPI SMS transaction parsing, an AES-256 SQLCipher encrypted Room database, and on-device GGUF LLM inference via `llama.cpp` over C++17 JNI—so no financial data ever leaves the device.

---

## Intent

Built to solve a practical edge-AI problem: personal finance apps either require risky cloud account aggregation or ship brittle keyword rules alone. Fini runs the entire stack locally on Android—regex + LLM transaction categorization, 50/30/20 analytics, subscription cadence detection, an encrypted credential vault, and a tool-calling financial assistant.

---

## Architecture & Workflow

```mermaid
flowchart TB
    SMS[Incoming Bank / UPI SMS<br/>SmsReceiver · AlarmReceiver · BootReceiver] --> WM[WorkManager<br/>SmsProcessingWorker]
    WM --> PARSE[SmsParser + SenderWhitelist<br/>& Deduplication]
    PARSE -->|optional categorization| LLM[LlamaEngine · LlamaJNI<br/>llama.cpp b9482 C++17 JNI]
    PARSE --> DB[(Room + SQLCipher DB<br/>FiniDatabase v7 · EncryptedSharedPreferences)]
    UI[Jetpack Compose UI<br/>MainScreen · Dashboard · History · ChatBot · Analytics · Vault] --> UC[Domain UseCases<br/>Analytics · Subscriptions · FinancialSyncCoordinator]
    UC --> DB
    UI -->|Chat & Tool Calls| AGENT[ChatBotAgent + ToolRegistry<br/>6 FiniTools + IntentParser]
    AGENT --> LLM
    AGENT --> DB
```

### Package Layout (`app/src/main/kotlin/com/fini/`)

| Package | Responsibility |
|---|---|
| `presentation/` | Auth gate (`AuthScreen`, 6-digit salted SHA-256 PIN + `BiometricPrompt`), 3-page `MainScreen` (`History` ↔ `Dashboard` ↔ `ChatBot`), `AnalyticsScreen` (6 tabs), `BudgetScreen`, `CategoriesScreen`, `VaultScreen` (encrypted password vault), `SettingsScreen` (5 tabs), `GlassmorphismStyle` M3 theme, and Markdown `richtext/` renderer. |
| `domain/` | Models (`Transaction`, `Budget`, `Category`, `Goal`, `SavingsPot`, `LendRecord`, `UserSubscription`, `PasswordEntry`, `ChatSession`), repository interfaces, and use cases (`ProcessSmsUseCase`, `GetAnalyticsUseCase`, `DetectSubscriptionsUseCase`, `FinancialSyncCoordinator`, `GetIncompleteTransactionsUseCase`). |
| `data/db/` | `FiniDatabase` (Room + SQLCipher `SupportOpenHelperFactory`, `version = 7`, 10 entities/DAOs, migrations `1→7`) and `DatabasePassphraseManager` (32-byte key in `EncryptedSharedPreferences`). |
| `data/llm/` & `cpp/` | `LlamaJNI`, `Mutex`-serialized `LlamaEngine` (`nCtx = 1024`, `nThreads = 4`), `ModelDownloader` (resumable Hugging Face GGUF download into `filesDir/models/`), `CategorizationPrompt`, and `llama_jni.cpp` (`CMakeLists.txt` linking prebuilt `llama.cpp b9482` `arm64-v8a` `.so` libraries). |
| `data/chatbot/` | Deterministic `FinancialIntentParser` + `DatePhraseParser`, `ChatBotAgent`, and `ToolRegistry` (`SearchTransactionsTool`, `DeepAnalyticsTool`, `BatchEditTool`, `ManageGoalsTool`, `SavingsPotsTool`, `PasswordVaultTool`). |
| `data/sms/`, `export/`, `widget/`, `receiver/`, `worker/` | Bank SMS reader/parser, CSV/PDF exporters, Glance home-screen balance widget (`FiniBalanceWidget`), daily scheduled scan receivers, and `HiltWorkerFactory`-backed `SmsProcessingWorker`. |

---

## Requirements & Versions

- **Gradle:** `8.13` (`gradle-wrapper.properties`)
- **Android Gradle Plugin:** `8.13.2`
- **Kotlin / KSP:** `2.1.21` / `2.1.21-2.0.1` (JVM Target `17`)
- **Android SDK:** `compileSdk = 36`, `targetSdk = 35`, `minSdk = 26` (Android 8.0+)
- **NDK / Native:** CMake `3.22.1`, C++17, **`arm64-v8a` ABI only** (`x86_64` excluded because prebuilt `llama.cpp b9482` `.so` binaries are `arm64-v8a`)
- **Core Libraries:** Jetpack Compose BOM `2025.05.01`, Hilt `2.56.2`, Room `2.7.1`, `sqlcipher-android` `4.5.7`, `glance` `1.1.1`, `biometric` `1.4.0-alpha07`, `security-crypto` `1.1.0-alpha06`, `vico` `2.1.2`, Spotless `6.25.0` (`ktlint` `1.2.1`)

### Supported On-Device Models (Downloaded In-App)
No API keys or environment variables are needed. Inside **Settings → AI**, you can download a GGUF model to `filesDir/models/`:
- `Qwen2.5-0.5B-Instruct-Q4_K_M.gguf` *(default)*
- `Qwen2.5-1.5B-Instruct`
- `Gemma-2-2B-IT`
- Or any custom GGUF download URL

---

## How to Clone & Build

1. **Clone the repository**
   ```bash
   git clone https://github.com/KarthikeyaSuppa/fini.git
   cd fini
   ```

2. **Prerequisites**
   - Android Studio (with Android SDK 36, Android NDK, CMake `3.22.1`, JDK 17)
   - Physical `arm64-v8a` Android device or `arm64-v8a` emulator

3. **Build & Test**
   ```powershell
   # Build Debug APK
   .\gradlew assembleDebug

   # Run unit tests
   .\gradlew test

   # Format check / apply
   .\gradlew spotlessApply
   ```
   > **Current Development Note:** The latest commit (`fix: light-mode visibility...`) started a UI/SMS refactor (`FloatingDockNavBar`, `HistoryScreen`, `GlassmorphismStyle`, and `schemas/8.json`) that requires completing those refactor hooks before `assembleDebug` builds cleanly.

---

## Privacy Summary

| Data Type | Storage & Processing |
|---|---|
| Bank / UPI SMS | Parsed locally on-device (`SmsParser` + optional local `LlamaEngine`) |
| Ledger & Vault | Room + SQLCipher AES-256 database (`EncryptedSharedPreferences` passphrase) |
| AI Chat & Tools | Local `llama.cpp` inference only — zero network telemetry or cloud inference |
| Backups | User-triggered local CSV / PDF exports |

---

## Version Changes & Evolution

- **June 5, 2026:** Initial Fini codebase (`FiniDatabase v7`, `llama.cpp b9482` C++17 JNI integration, Jetpack Compose UI, Hilt DI, SMS WorkManager pipeline, Glance widget, Password Vault, unit tests).
- **June 12, 2026:** Light-mode visibility pass, `AddTransactionSheet`, `schemas/8.json` preview, and documentation updates.

---

## License

Copyright (c) 2026 Karthikeya Suppa. **All Rights Reserved.** See [LICENSE](LICENSE) for details. Third-party `ggml` / `llama.cpp` native binaries remain subject to [their original MIT license](app/src/main/jniLibs/arm64-v8a/LICENSE).
