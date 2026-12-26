# MoneyFlow — Privacy Policy

**App Name:** MoneyFlow  
**Package Name:** `com.moneyflow.fyz`  
**Developer Contact:** gadgetexplorerpro@gmail.com  
**Effective Date:** December 8, 2026  

---

## 1. Overview & Local-First Data Ownership
MoneyFlow ("Take Control of Your Money.") is a personal finance, budgeting, and financial calculator application for Android. All personal financial records—including accounts, income and expense transactions, budgets, savings goals, bill reminders, debts, credit card trackers, net worth records, subscriptions, and receipt attachments—are stored locally on your Android device in an on-device Room SQLite database.

## 2. Google Play Data Safety Summary

| Data Category | Collected / Stored | Purpose | Shared with Third Parties? | Retention |
|---|---|---|---|---|
| **Google Sign-In Profile** (Name, Email — optional) | Stored locally on device when you sign in with Google via Android Credential Manager | Account identification and profile display | **No** | Deleted immediately upon sign-out or account deletion |
| **Personal Financial Records** (Transactions, Budgets, Accounts, Bills, Debts, Receipts) | Stored locally on device in Room SQLite | Core personal finance management | **No** | Deleted immediately upon in-app deletion or uninstall |
| **Sensitive Banking Credentials** (Bank passwords, card CVV, OTPs) | **Never collected** | N/A | **No** | N/A |
| **Location, Contacts, SMS, Call Logs, Advertising ID** | **Never collected** | N/A | **No** | N/A |

## 3. Data Security & Encryption
- **App Lock:** Optional 4-digit PIN (hashed using SHA-256) and Biometric unlock.
- **Backup Encryption:** Portable JSON backups are encrypted using AES-256-GCM backed by the hardware **Android Keystore**.
- **Screen Privacy:** Optional `FLAG_SECURE` shield hides financial balances in the Android recent-apps switcher.
- **Zero Third-Party Ads or Trackers:** MoneyFlow does not sell your data or share financial records with advertising networks or data brokers.

## 4. Android Permissions Used
- `INTERNET`: Used solely for optional Google Sign-In via Android Credential Manager and opening legal links when tapped by the user.
- `POST_NOTIFICATIONS` & `VIBRATE`: Used exclusively for local on-device reminders (upcoming bills, budget warnings, savings milestones, and recurring transactions).
- **Android Photo Picker & Storage Access Framework (SAF):** Zero-permission receipt photo selection and user-initiated CSV, PDF, and JSON exports.

## 5. Children's Privacy
MoneyFlow is intended for general financial management and is not directed to children under the age of 13. We do not knowingly collect personal information from children under 13.

## 6. User Rights, Account Deletion & Data Deletion
You retain full, immediate control over your profile and financial data:
- **Delete Account:** [https://github.com/gadgetexplorerpro-crypto/MoneyFlow/blob/main/docs/DELETE_ACCOUNT.md](https://github.com/gadgetexplorerpro-crypto/MoneyFlow/blob/main/docs/DELETE_ACCOUNT.md)
- **Delete Data:** [https://github.com/gadgetexplorerpro-crypto/MoneyFlow/blob/main/docs/DELETE_DATA.md](https://github.com/gadgetexplorerpro-crypto/MoneyFlow/blob/main/docs/DELETE_DATA.md)
- **Terms & Conditions:** [https://github.com/gadgetexplorerpro-crypto/MoneyFlow/blob/main/docs/TERMS_AND_CONDITIONS.md](https://github.com/gadgetexplorerpro-crypto/MoneyFlow/blob/main/docs/TERMS_AND_CONDITIONS.md)

## 7. Contact Us
For any privacy questions or support requests regarding **MoneyFlow (`com.moneyflow.fyz`)**, email **gadgetexplorerpro@gmail.com**.
