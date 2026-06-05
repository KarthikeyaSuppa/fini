# Fini — Feature Guide

> **Privacy First:** Everything runs on your device. No cloud, no sync, no data leaves your phone.

---

## Quick Start

1. Launch Fini → set your current bank balance (NET capital)
2. Grant SMS permission → transactions auto-import instantly when bank SMS arrives
3. Swipe left on Dashboard to see Transaction History; swipe right for Chat
4. Tap the floating dock bar at the bottom to access Analytics, Settings, Budget, Categories

---

## Screens

### Dashboard

The home screen. Swipe the pager (← History | Dashboard → Chat).

| Card | What it shows |
|------|--------------|
| Monthly Recap Hero | NET balance, savings rate, month label |
| Month Summary | Income (filtered), Expenses, NET capital, edit-capital button |
| Weekly Recap | 7-day spend, streak, spending personality |
| Savings Pots | Active pots; add/release/mark-spent |
| 50/30/20 Rule | Needs / Wants / Savings breakdown |
| Category Breakdown | Donut chart of top expense categories |
| Subscriptions | Detected recurring payments |
| Burn Rate | Daily average × 30 |
| Forecast | Projected month-end balance |
| Emergency Fund | Months of expenses covered |
| Goals | Savings goals with contribution buttons |
| Insight | One-sentence LLM insight (requires model) |

**Capital & NET:** On first launch enter your real bank balance. This becomes the NET figure. Savings pots and offline lends are deducted from NET automatically.

---

### History (Transactions)

Swipe to the leftmost page or tap History in the dock.

- **Filter chips:** All · Debits · Credits · Unverified
- **Search bar:** Search by merchant name or description
- **Incomplete banner:** Tap to review transactions missing a merchant or note
- **Swipe left to delete:** Removes immediately, shows a 4.5-second Undo snackbar
- **Category badge:** Shows the resolved category name (e.g. "Food" not "food_b29a")
- **Back arrow:** Returns to the Dashboard page

---

### ChatBot

Swipe to the rightmost page or tap Chat in the dock.

Two modes toggled at the top:

#### Chat Mode
- Conversational Q&A about your finances
- Answers questions about spending, budgets, subscriptions, lends
- **Cannot write to the database** — won't pretend to add transactions
- Context window: last ~520 history tokens (~2,000 chars of conversation)
- If model is slow, times out after 15 seconds with a graceful message

#### Agent Mode
- Understands natural language and routes to structured forms
- Uses the on-device LLM to extract: action, amount, merchant, category, person
- Pre-fills confirmation forms before any DB write
- **All writes are human-confirmed** — no silent mutations

**Quick chips:** Tap "This month?", "Add transaction", etc. for instant shortcuts.

**Past Sessions:** Tap the History icon in the header to view previous chat sessions.

---

### Analytics (6 tabs)

Open from the dock bar. Fills the full screen.

| Tab | Contents |
|-----|---------|
| **Charts** | Donut by category, 3-month bar trend, category list; Export PDF / Export CSV |
| **Subscriptions** | Auto-detected recurring + user-managed; color-coded cards |
| **Lend** | Money you've lent out; active/repaid/total; timeline view; online/cash mode |
| **Savings** | Income breakdown, expense breakdown, savings rate chart |
| **Investments** | Investment transactions by platform (Groww, Zerodha, MF, FD, etc.) |
| **Budgets** | Category budget status, progress bars, over-budget alerts |

**Date filters:** All · This Month · Last 3 Months · Last Year · Custom range

---

### Settings (5 tabs)

| Tab | Contents |
|-----|---------|
| **Appearance** | Theme: System / Dark / Light |
| **Security** | Change PIN, biometric unlock toggle, grant permissions |
| **SMS** | Scan time picker, Scan Now button, permission status |
| **AI** | Download / delete model, preset model list, custom URL, status indicators |
| **Finance** | Income keyword management (add/remove salary-detection patterns) |

---

### Vault (Password Manager)

Accessible from the dock. AES-256 encrypted, stored in the same SQLCipher database.

- Add/edit/delete password entries (title, username, email, password, URL, notes)
- Search vault by account name
- Copy to clipboard — no plain-text display without authentication

---

## AI / Chatbot

### Chat Mode vs Agent Mode

| | Chat Mode | Agent Mode |
|--|-----------|------------|
| Purpose | Q&A about finances | Record / modify / delete data |
| Database writes | Never | Only after form confirmation |
| LLM use | Full Q&A with history | JSON intent extraction → form pre-fill |
| Fallback if model missing | Deterministic responses | Empty form shown |

### What the AI CAN Do

**In Chat Mode:**
- Answer spending questions: "How much did I spend on food this month?"
- Summarise balance, income, expenses, savings rate
- List detected subscriptions and budget status
- Perform math calculations: "What's 1500 × 12?"
- Answer follow-up questions using session context

**In Agent Mode (all of the above, plus):**
- Add transactions: "I paid ₹250 at Starbucks"
- Record lends: "I gave Rahul ₹500, he'll return it Friday"
- Modify transactions: "Change that Zomato entry to Swiggy"
- Delete transactions: "Remove the last Blinkit charge"
- Set budgets: "Set food budget to ₹5000"
- Search transactions and show analytics (via built-in tools)
- Batch-categorise multiple transactions

### What the AI CANNOT Do

- Access the internet or any external service
- Read or write files outside the app's sandbox
- Generate images, play audio, or render video
- Answer questions unrelated to personal finance (cooking, coding, etc.)
- Work without the model downloaded (returns deterministic responses)
- Keep context across sessions (each session starts fresh)

### Example Commands

```
Chat Mode:
"What's my total spending this month?"
"Show my top 3 categories"
"Do I have any budget overruns?"
"What did I spend on transport last week?"
"Calculate 45000 / 12"

Agent Mode:
"Add ₹200 coffee expense"
"I lent 500 to Priya, she returns next Tuesday"
"Fix the last Amazon transaction to ₹1299"
"Delete that duplicate Zomato entry"
"Set entertainment budget to ₹2000"
"Show all food transactions this month"
```

### Context Window Limits

| Parameter | Value |
|-----------|-------|
| Model context size (n_ctx) | 1,024 tokens |
| System prompt estimate | ~200 tokens |
| Output reserve | 180 tokens |
| History budget | ~520 tokens (~2,080 chars) |
| Agent extraction max tokens | 150 tokens |
| Inference timeout | 15 seconds |

When the history budget is exceeded, oldest messages are dropped automatically (sliding window). The model never crashes from context overflow.

### Model Requirements

| Model | Size | RAM | Best For |
|-------|------|-----|---------|
| Qwen2.5-0.5B-Q4_K_M | ~400 MB | ~800 MB | Fast, balanced |
| Qwen2.5-1.5B-Q4_K_M | ~1.1 GB | ~1.8 GB | Better reasoning |
| Gemma-2-2B-Q4_K_M | ~1.6 GB | ~2.4 GB | General chat |

- Format: GGUF Q4_K_M only
- Architecture: ARM64 device required (no x86/emulator support)
- Download location: Settings → AI Model
- Storage: `files/models/` (internal, not indexed by media scanner)

---

## SMS Auto-Import

### How It Works

1. **Real-time:** When a bank SMS arrives, `SmsReceiver` fires instantly (via `SMS_RECEIVED` broadcast). The message is parsed and saved within seconds — no waiting for the 9 PM scan.
2. **Daily scan:** At 9 PM (configurable), `AlarmReceiver` triggers `SmsProcessingWorker` which re-reads the SMS inbox from the last processed timestamp. Catches any SMS that the real-time receiver missed.

### Supported Banks / Senders

Any SMS from a sender matching the `SenderWhitelist` pattern (Indian bank alphanumeric sender IDs like `VK-HDFCBK`, `AD-ICICIB`, `VK-SBIINB`, etc.). Full list in `SenderWhitelist.kt`.

### SMS Parsing

The `SmsParser` uses regex to extract:
- Amount (INR/₹ with Indian number format)
- Direction (debit/credit keywords)
- Merchant name (after "at", "to", "for")
- Available balance (after "Avl Bal", "Balance", etc.)
- Transaction date from SMS timestamp

### Deduplication

When two SMS (e.g. a UPI app notification + the bank SMS) refer to the same payment:
- Amount match: ±1%
- Time match: ±5 minutes
- Action: merge into one transaction (keep the richer merchant/balance data)

### Batch Throttling

When scanning large SMS history (Settings → SMS → Scan Now):
- Processes 10 SMS per batch
- 2-second cooldown between batches
- Prevents CPU overheating on heavy scans

---

## Financial Model

### Capital & NET

- **Capital** = your declared bank balance (set on first launch, editable via pencil icon)
- **NET** = capital − active savings pots − offline lends
- **Income** = only CREDIT transactions matching your income keywords (salary, employer, payroll, etc.)
- **Expenses** = all DEBIT transactions, unfiltered

Configure income keywords in Settings → Finance.

### Savings Pots

| Status | Meaning | Effect on NET |
|--------|---------|--------------|
| ACTIVE | Money set aside | Deducted from NET |
| RELEASED | Returned to general use | Added back to NET |
| SPENT | Used for intended purpose | No NET change |

### Lend Lifecycle

| Mode | What happens |
|------|-------------|
| Cash lend | Stored as offline lend; deducted from NET |
| Online lend | Linked to a DEBIT transaction; no additional NET deduction (already reflected) |
| Repaid (cash) | Option to add back to NET capital |
| Repaid (online) | Linked to a CREDIT transaction; NET adjusts via the transaction |

### Transaction Deduplication

Prevents duplicate entries when multiple SMS describe the same payment. Merges within ±1% amount and ±5-minute window.

---

## Performance & Safety

### Inference Timeout (15 seconds)

Both Chat Mode Q&A and Agent Mode JSON extraction time out after 15 seconds. On timeout:
- **Chat Mode:** Shows "⏱ The model is taking too long — try again in a moment."
- **Agent Mode:** Shows an empty form so the user can fill in details manually.

This prevents the UI from freezing under thermal throttle or low-memory conditions.

### Batch SMS Throttling

- Max 10 SMS processed per batch
- 2-second delay between batches when batch count > 1
- Keeps device temperature stable during large imports

### Context Window Safety

- Sliding window algorithm: drops oldest messages when budget is exceeded
- Never crashes the app from context overflow (unlike a fixed buffer)
- If a single message is extremely long, it's still included but earlier context is discarded

### Database Encryption

- SQLCipher AES-256 on `fini.db`
- Passphrase managed by `DatabasePassphraseManager` via Android Keystore
- Never stored in plaintext; zeroed from memory after DB open

---

## Known Limitations

| Limitation | Reason |
|-----------|--------|
| ARM64 device only | llama.cpp JNI libraries built for arm64-v8a only; no x86 emulator support |
| Model must be downloaded | ~400 MB–1.6 GB depending on model choice; no bundled model |
| No cloud sync | By design — all data stays on device |
| LLM forgets across sessions | No persistent memory; each chat session starts fresh |
| Real-time SMS on some devices | Some OEM Android builds delay the `SMS_RECEIVED` broadcast; daily 9 PM scan is the safety net |
| Large SMS imports | 50+ SMS takes ~10 seconds with throttling; very large archives (500+) take ~2 minutes |
| Gemma 2B on low-RAM devices | Requires at least 3 GB free RAM; use Qwen 0.5B on devices with ≤4 GB total RAM |
| Custom GGUF models | Must be Q4_K_M quantization; other quant types may fail to load |

---

## Permissions Required

| Permission | Why |
|------------|-----|
| `READ_SMS` | Read SMS inbox for historical scan and content resolver access |
| `RECEIVE_SMS` | Real-time broadcast when bank SMS arrives |
| `SCHEDULE_EXACT_ALARM` | 9 PM daily scan alarm |
| `RECEIVE_BOOT_COMPLETED` | Reschedule alarm after device restart |
| `USE_BIOMETRIC` | Biometric unlock at app launch |
| `POST_NOTIFICATIONS` | Clarification notifications for ambiguous transactions, budget alerts |
| `FOREGROUND_SERVICE` | LLM background inference (data sync foreground service type) |
| `INTERNET` | Model download only — no financial data transmitted |

---

*Generated from Fini source — last updated June 2026*
