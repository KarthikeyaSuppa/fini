# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Fini is a privacy-first personal finance Android app targeting Indian users. All data is local-only — no cloud sync. The core pillars are:

- **SMS auto-tracking**: Reads bank SMS at 9 PM daily and parses Indian bank transaction patterns (INR/₹, SBI/HDFC/ICICI formats)
- **On-device LLM**: Qwen3-0.6B running via llama.cpp JNI — no data leaves the device
- **Encrypted database**: Room + SQLCipher AES-256 (`fini.db`)
- **Biometric/PIN auth gate**: Screens behind `AuthScreen` before `MainScreen`
- Currency is always INR (₹), locale `en_IN`

## Build & Lint Commands

```powershell
# Build debug APK
.\gradlew assembleDebug

# Build release APK
.\gradlew assembleRelease

# Run unit tests
.\gradlew test

# Run a single test class
.\gradlew test --tests "com.fini.data.sms.SmsParserTest"

# Lint (static analysis)
.\gradlew lint

# Format Kotlin code (ktlint via Spotless)
.\gradlew spotlessApply

# Check formatting without modifying (CI)
.\gradlew spotlessCheck

# Compile-check only (no APK output)
.\gradlew compileDebugKotlin
```

> **Note**: The app builds for `arm64-v8a` only — `x86_64` is excluded because llama.cpp `.so` files are not shipped for it. Emulator testing requires an arm64 system image or a physical device.

## Architecture

### Layer Structure

```
com.fini
├── data/
│   ├── db/          — Room entities, DAOs, FiniDatabase (SQLCipher)
│   ├── llm/         — LlamaJNI (JNI bridge), LlamaEngine (singleton), ModelDownloader
│   ├── sms/         — SmsParser (regex), SmsReader (ContentResolver), SenderWhitelist
│   ├── chatbot/     — ChatBotAgent, FinancialIntentParser
│   ├── export/      — CsvExporter, PdfExporter
│   ├── preferences/ — AppPreferences, SecurePreferences (EncryptedSharedPreferences), VaultPreferences
│   └── repository/  — Repository implementations
├── domain/
│   ├── model/       — Pure Kotlin data classes (Transaction, Category, Budget, etc.)
│   ├── repository/  — Repository interfaces
│   └── usecase/     — Business logic (ProcessSmsUseCase, GetAnalyticsUseCase, DetectSubscriptionsUseCase)
├── presentation/
│   ├── theme/       — FiniTheme, GlassmorphismStyle (GlassCard, GlassSurface, FiniBackground, etc.)
│   ├── auth/        — AuthScreen, AuthViewModel
│   ├── main/        — MainScreen (HorizontalPager + FloatingDockNavBar), MainViewModel
│   ├── dashboard/   — DashboardScreen, DashboardViewModel
│   ├── history/     — HistoryScreen, HistoryViewModel
│   ├── analytics/   — AnalyticsScreen, AnalyticsViewModel
│   ├── chatbot/     — ChatBotScreen, ChatBotViewModel
│   ├── settings/    — SettingsScreen (tabbed), SettingsViewModel
│   ├── budget/      — BudgetScreen, BudgetViewModel
│   ├── categories/  — CategoriesScreen, CategoriesViewModel
│   ├── manual/      — ManualEntryScreen, ManualEntryViewModel
│   ├── vault/       — VaultScreen (password manager), VaultViewModel
│   └── richtext/    — Custom Markdown renderer (MarkdownParser, RichTextEditor)
├── di/              — Hilt modules (AppModule, DatabaseModule, RepositoryModule)
├── worker/          — SmsProcessingWorker (WorkManager + Hilt)
├── receiver/        — AlarmReceiver (9 PM daily SMS scan), BootReceiver, AlarmScheduler
└── notification/    — FiniNotificationManager, ClarificationActivity
```

### Navigation Model

`MainScreen` uses a 3-page `HorizontalPager` (History ← Dashboard → ChatBot) with a `FloatingDockNavBar`. Secondary screens (Analytics, Settings, Budget, Categories+Add) open as `ModalBottomSheet`s via the dock bar — they are **not** navigation destinations.

### UI Design System

All UI uses a glassmorphism design system defined in `GlassmorphismStyle.kt`:

- `GlassCard` — frosted-glass card, replaces Material3 `Card` everywhere
- `GlassSurface` — flat glass panel for nav bars and headers
- `GlassBubble` — asymmetric chat message bubbles (amber tint for user, frosted for bot)
- `GlassFilterChip` — glassmorphic filter chip replacing `FilterChip`
- `GlassScreenHeader` — standard screen title/subtitle header
- `FiniBackground` — full-screen animated aurora mesh background (use `animated = false` on scroll-heavy screens)
- `ShimmerBox` / `SkeletonTransactionCard` — loading state placeholders
- Theme colours via `LocalIsDark` composition local — always check dark/light via `LocalIsDark.current`, not `isSystemInDarkTheme()`
- `FiniGold`, `FiniBlueAccent`, `FiniTeal`, `FiniViolet` are the brand accent colours (defined in `GlassmorphismStyle.kt`)

### LLM Pipeline

`LlamaEngine` is a `@Singleton` that holds a native context pointer. It uses a `Mutex` to serialize inference calls. Flow:

1. User downloads GGUF model file → stored in `context.filesDir/models/`
2. `LlamaEngine.initialize()` → `LlamaJNI.load()` → `LlamaJNI.loadBackends(nativeLibraryDir)` → `LlamaJNI.initContext()`
3. Inference: `LlamaEngine.chat()` or `LlamaEngine.categorize()` → `LlamaJNI.runInference()`
4. Prompt format: ChatML (`<|im_start|>system/user/assistant ... <|im_end|>`)

The native `.so` files live in `app/src/main/jniLibs/arm64-v8a/`. The JNI bridge is in `app/src/main/cpp/`.

### Database

`FiniDatabase` (Room + SQLCipher, v6) tables: `transactions`, `categories`, `budgets`, `sms_log`, `chat_sessions`, `chat_messages`, `passwords`, `lend_records`. The database passphrase is managed by `DatabasePassphraseManager` and never stored in plaintext.

Always write new migrations in `FiniDatabase.kt` and bump the `version` field.

### SMS Processing

`SmsParser` uses regex to detect INR amounts, debit/credit direction, merchant names, and available balance from bank SMS bodies. `SenderWhitelist` gates which SMS senders are processed. `ProcessSmsUseCase` orchestrates parsing → optional LLM categorization → Room insert. The daily 9 PM scan is triggered by `AlarmReceiver` → `SmsProcessingWorker`.

## Key Conventions

- **Formatting**: Spotless + ktlint. Run `.\gradlew spotlessApply` before committing. Compose composables are PascalCase (ktlint function-naming rule disabled). Wildcard imports are allowed.
- **DI**: Hilt throughout. ViewModels use `@HiltViewModel`. Workers use `@HiltWorker`. Singletons in `AppModule` / `DatabaseModule`.
- **State**: ViewModels expose `StateFlow`; UI collects with `collectAsState()`. No `LiveData`.
- **Glass components**: Never use plain Material3 `Card` — use `GlassCard`. Never use `FilterChip` for date/filter selectors — use `GlassFilterChip`.
- **Currency**: Always display as `₹` with Indian number formatting. Never hardcode dollar signs or generic decimal separators.
