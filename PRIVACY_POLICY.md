# MoneyFlow — Privacy Policy

**Package Name:** `com.moneyflow.fyz`  
**Effective Date:** December 4, 2026  
**Contact Email:** gadgetexplorerpro@gmail.com  

## 1. Overview & Offline-First Architecture
MoneyFlow ("Take Control of Your Money") is an offline-first personal finance, budgeting, and calculator application for Android. All core financial features operate locally on your device.

## 2. Information Stored Locally on Your Device
When you use MoneyFlow (either via a Local Profile or Guest Mode), the information you enter—such as accounts, income and expense transactions, budgets, savings goals, bill reminders, debts, credit card limits, net worth records, subscriptions, and receipt attachments—is stored locally in an on-device Room SQLite database.

## 3. Sensitive Financial Credentials We Never Collect
MoneyFlow **never** asks for, collects, or stores:
- Bank login usernames or passwords
- Credit/debit card CVV security codes or full card numbers
- Online banking PINs or OTP codes

## 4. Security & Encryption
- **App Lock:** You may configure a local 4-digit PIN (hashed with SHA-256) and Biometric authentication (`BiometricPrompt`).
- **Backup Encryption:** When exporting JSON backups, MoneyFlow uses AES-256-GCM encryption backed by the hardware **Android Keystore**.
- **Screen Privacy:** You can enable `FLAG_SECURE` in App Lock settings to hide balances in the Android recent-apps switcher.

## 5. Permissions Used
- `POST_NOTIFICATIONS`: Used exclusively to schedule and display local reminders on your device for upcoming bills, budget thresholds, savings milestones, and recurring transactions.
- `VIBRATE`: Used for notification alerts.
- **Android Photo Picker & Storage Access Framework (SAF):** Used for zero-permission receipt photo selection and user-initiated CSV/PDF/JSON file exports.

## 6. How to Delete Your Account & Delete All Data
Because your profile and financial records are stored locally on your device, you have full, immediate control over deleting your account and data at any time:
1. **In-App Data & Account Deletion:** Open **MoneyFlow → More → App Lock (Security & Privacy) → Clear All Financial Data → Wipe All Data**. This immediately and permanently erases all transactions, accounts, budgets, goals, bills, debts, receipts, and profile data from the local database.
2. **Uninstalling the App:** Uninstalling MoneyFlow from your Android device removes the local database and all app-private files.
3. **Support Request:** If you ever used optional backup or need assistance with account/data deletion, see [DELETE_ACCOUNT_AND_DATA.md](./DELETE_ACCOUNT_AND_DATA.md) or email `gadgetexplorerpro@gmail.com`.
