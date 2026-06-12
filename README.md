# Fini — Privacy-First Personal Finance for India

> **Your money. Your phone. No cloud.**

Fini is an open-source Android app that tracks your finances entirely on-device. Bank SMS messages are parsed automatically, an on-device LLM answers your questions, and every byte of data stays encrypted on your phone — nothing is ever sent to a server.

---

## Screenshots

<!-- PLACEHOLDER: Add screenshots here — dashboard, game home, chat, analytics, settings -->
<!-- Suggested: dashboard_dark.png, dashboard_light.png, chat.png, analytics.png, game.png -->

---

## Features

### Core
- **Automatic SMS parsing** — reads bank messages at 9 PM daily; extracts amount, merchant, debit/credit, and balance from SBI, HDFC, ICICI, Axis, Kotak, and 30+ Indian bank formats
- **On-device LLM (Qwen3-0.6B)** — AI chat runs locally via llama.cpp; no data leaves the device
- **Optional Groq cloud mode** — bring your own Groq API key for faster responses; key is stored in `EncryptedSharedPreferences`, never in code
- **AES-256 encrypted database** — Room + SQLCipher; passphrase managed by `DatabasePassphraseManager`, never stored in plaintext
- **Biometric / PIN auth gate** — all screens sit behind `AuthScreen`

### Finance
- **Double-entry ledger** — every transaction adjusts a running net-capital figure
- **Budgets** — per-category monthly limits with animated progress bars and over-budget alerts
- **Savings pots** — visual liquid-fill jars for earmarked goals
- **Lending tracker** — record money given/received with contact names and statuses
- **Subscription detection** — auto-detects recurring charges
- **Analytics** — pie charts, trend lines, category breakdowns, custom date ranges
- **CSV / PDF export**

### UX
- **Game home screen** — navigate the app by walking a top-down arcade café; stations open History, Chat, Vault, and Settings
- **Glassmorphism design system** — custom `GlassCard`, `GlassSurface`, `GlassFilterChip`, `GlassBubble`, animated aurora background
- **Full light + dark theme** — theme-aware text and glass tints throughout
- **Password vault** — store arbitrary credentials, encrypted at rest
- **Markdown chat renderer** — custom `MarkdownParser` + `RichTextEditor` for rich AI responses

---

## Architecture

```
com.fini
├── data/
│   ├── db/          — Room entities, DAOs, FiniDatabase (SQLCipher v12)
│   ├── llm/         — LlamaJNI (JNI bridge), LlamaEngine (singleton), GroqClient, ModelDownloader
│   ├── sms/         — SmsParser (regex), SmsReader (ContentResolver), SenderWhitelist
│   ├── chatbot/     — ChatBotAgent, FinancialIntentParser, ToolRegistry
│   ├── export/      — CsvExporter, PdfExporter
│   ├── preferences/ — AppPreferences, SecurePreferences, VaultPreferences
│   └── repository/  — Repository implementations
├── domain/
│   ├── model/       — Pure Kotlin data classes
│   ├── repository/  — Repository interfaces
│   └── usecase/     — ProcessSmsUseCase, GetAnalyticsUseCase, DetectSubscriptionsUseCase, AdjustCapitalUseCase
├── presentation/
│   ├── theme/       — FiniTheme, GlassmorphismStyle (GlassCard, GlassSurface, GlassBubble, FiniBackground…)
│   ├── auth/        — AuthScreen, AuthViewModel
│   ├── main/        — MainScreen, FloatingDockNavBar, AddTransactionSheet
│   ├── game/        — GameScreen (top-down arcade), GameArt (Canvas toolkit), GameViewModel
│   ├── dashboard/   — DashboardScreen, DashboardViewModel
│   ├── history/     — HistoryScreen, HistoryViewModel
│   ├── analytics/   — AnalyticsScreen, AnalyticsViewModel
│   ├── chatbot/     — ChatBotScreen, ChatBotViewModel
│   ├── settings/    — SettingsScreen (tabbed), SettingsViewModel
│   ├── budget/      — BudgetScreen, BudgetViewModel
│   ├── vault/       — VaultScreen (password manager), VaultViewModel
│   └── richtext/    — MarkdownParser, RichTextEditor
├── di/              — Hilt modules (AppModule, DatabaseModule, RepositoryModule)
├── worker/          — SmsProcessingWorker (WorkManager + Hilt)
├── receiver/        — AlarmReceiver (9 PM daily), BootReceiver, AlarmScheduler
└── notification/    — FiniNotificationManager, ClarificationActivity
```

**Navigation model:** The game screen is the single home. Every secondary screen (History, Chat, Analytics, Settings, Vault, Add) opens as a `ModalBottomSheet` from in-game stations or the slim floating dock.

---

## Tech Stack

| Layer | Library |
|-------|---------|
| UI | Jetpack Compose + Material3 |
| DI | Hilt |
| Database | Room + SQLCipher (AES-256) |
| On-device LLM | llama.cpp (JNI) — Qwen3-0.6B GGUF |
| Online LLM (opt-in) | Groq Cloud API (bring your own key) |
| Background work | WorkManager |
| Secure prefs | EncryptedSharedPreferences |
| Build | Gradle (Kotlin DSL), Spotless + ktlint |
| Target | Android 8.0+ (API 26), arm64-v8a |

---

## Building

**Requirements:** Android Studio Hedgehog or later, NDK r27, JDK 17.

```powershell
# Debug APK
.\gradlew assembleDebug

# Release APK
.\gradlew assembleRelease

# Unit tests
.\gradlew test

# Format (ktlint)
.\gradlew spotlessApply

# Compile check only
.\gradlew compileDebugKotlin
```

> **Note:** The app builds for `arm64-v8a` only. `x86_64` is excluded because the llama.cpp `.so` files are not shipped for it. Use an arm64 system image or a physical device for emulator testing.

### Model download

On first launch the app prompts you to download the Qwen3-0.6B GGUF model (~400 MB). The model is stored in `context.filesDir/models/` and never leaves the device.

---

## Privacy

| What | Where it goes |
|------|---------------|
| Bank SMS | Parsed on-device, stored in SQLCipher DB |
| Transactions | Local Room DB only |
| AI chat | Local LLM by default; Groq only if you opt in with your own key |
| Groq API key | `EncryptedSharedPreferences` — never in source code or logs |
| Passwords (vault) | SQLCipher, same encrypted DB |
| Backups | Local file only — you choose the destination |

No analytics SDK. No crash reporter. No cloud sync. No ads.

---

## Contributing

Pull requests are welcome. Please run `.\gradlew spotlessApply` before submitting — CI will fail on formatting errors.

For large changes, open an issue first to discuss the approach.

---

## License

[MIT](LICENSE)

---

<!-- PLACEHOLDER: Add badge row here -->
<!-- Example: ![Build](https://github.com/YOUR_USERNAME/fini/actions/workflows/build.yml/badge.svg) -->
<!-- Add a LICENSE file and update the badge link once the repo is live -->
