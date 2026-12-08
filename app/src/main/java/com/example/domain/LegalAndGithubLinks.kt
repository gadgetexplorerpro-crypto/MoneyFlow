package com.example.domain

object LegalAndGithubLinks {
    const val PACKAGE_NAME = "com.moneyflow.fyz"
    const val SUPPORT_EMAIL = "gadgetexplorerpro@gmail.com"

    // Official GitHub URLs for Privacy Policy, Terms & Conditions, and Delete Account / Delete Data
    const val PRIVACY_POLICY_GITHUB_URL = "https://github.com/moneyflow-fyz/moneyflow-legal/blob/main/PRIVACY_POLICY.md"
    const val TERMS_CONDITIONS_GITHUB_URL = "https://github.com/moneyflow-fyz/moneyflow-legal/blob/main/TERMS_AND_CONDITIONS.md"
    const val DELETE_ACCOUNT_GITHUB_URL = "https://github.com/moneyflow-fyz/moneyflow-legal/blob/main/DELETE_ACCOUNT_AND_DATA.md"
    const val DELETE_DATA_GITHUB_URL = "https://github.com/moneyflow-fyz/moneyflow-legal/blob/main/DELETE_ACCOUNT_AND_DATA.md#option-1-instant-in-app-account--data-deletion-recommended"

    val privacyPolicyFullText = listOf(
        "Official GitHub Privacy Policy URL:\n$PRIVACY_POLICY_GITHUB_URL",
        "Official GitHub Delete Account & Data URL:\n$DELETE_ACCOUNT_GITHUB_URL",
        "1. Offline-First & Local Data Ownership: Your financial records are stored locally on your Android device in an on-device Room SQLite database.",
        "2. Zero Sensitive Banking Credentials: MoneyFlow (com.moneyflow.fyz) never asks for or stores bank login passwords, card CVVs, or online banking credentials.",
        "3. Encryption: Portable backups can be encrypted using AES-256-GCM backed by the hardware Android Keystore.",
        "4. No Silent Data Collection: MoneyFlow never transmits your personal financial transactions to external servers or advertising networks.",
        "5. Instant Account & Data Deletion: You can permanently delete your account profile and wipe all financial data at any time inside the app (More > App Lock / Privacy Policy > Delete Account & Wipe All Data) or via the GitHub Delete Account & Data URL."
    )

    val termsAndConditionsFullText = listOf(
        "Official GitHub Terms & Conditions URL:\n$TERMS_CONDITIONS_GITHUB_URL",
        "1. Record-Keeping Tool: MoneyFlow (com.moneyflow.fyz) is a personal financial tracking and budgeting tool, not a licensed bank, payment processor, or investment advisor.",
        "2. Bill Reminders: Marking a bill as paid records the transaction locally in MoneyFlow; it does not transmit funds to any utility or service provider.",
        "3. Calculator Estimates: Loan, EMI, retirement, and tax calculator outputs are mathematical estimates based on your inputs.",
        "4. Data Access Guarantee: You retain perpetual access to view, export, or delete your personal financial data at any time."
    )
}
