package com.example.domain

import android.content.Context
import android.content.Intent
import android.net.Uri

enum class LegalPageType(
    val assetFileName: String,
    val title: String
) {
    PRIVACY_POLICY("privacy_policy.html", "Privacy Policy"),
    TERMS_CONDITIONS("terms_conditions.html", "Terms and Conditions"),
    DELETE_ACCOUNT("delete_account.html", "Delete Account"),
    DELETE_DATA("delete_data.html", "Delete Data")
}

object LegalAndGithubLinks {
    const val PACKAGE_NAME = "com.moneyflow.fyz"
    const val SUPPORT_EMAIL = "gadgetexplorerpro@gmail.com"
    const val GITHUB_OWNER = "gadgetexplorerpro-crypto"
    const val GITHUB_REPO = "MoneyFlow"

    // Single authoritative GitHub URL for each legal page
    const val PRIVACY_POLICY_URL =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/blob/main/docs/PRIVACY_POLICY.md"
    const val TERMS_CONDITIONS_URL =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/blob/main/docs/TERMS_AND_CONDITIONS.md"
    const val DELETE_ACCOUNT_URL =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/blob/main/docs/DELETE_ACCOUNT.md"
    const val DELETE_DATA_URL =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/blob/main/docs/DELETE_DATA.md"

    fun githubUrlFor(page: LegalPageType): String = when (page) {
        LegalPageType.PRIVACY_POLICY -> PRIVACY_POLICY_URL
        LegalPageType.TERMS_CONDITIONS -> TERMS_CONDITIONS_URL
        LegalPageType.DELETE_ACCOUNT -> DELETE_ACCOUNT_URL
        LegalPageType.DELETE_DATA -> DELETE_DATA_URL
    }

    fun openUrlInExternalBrowser(context: Context, url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    val privacyPolicyFullText = listOf(
        "1. Offline-First & Local Data Ownership: Your financial records are stored locally on your Android device in an on-device Room SQLite database.",
        "2. Google Sign-In Authentication: When signing in with Google via Android Credential Manager, MoneyFlow uses your basic Google profile (name and email) solely to identify your profile.",
        "3. Zero Sensitive Banking Credentials: MoneyFlow (com.moneyflow.fyz) never asks for or stores bank login passwords, card CVVs, or online banking credentials.",
        "4. Encryption: Portable backups can be encrypted using AES-256-GCM backed by the hardware Android Keystore.",
        "5. Instant Account & Data Deletion: You can permanently delete your account profile and wipe all financial data at any time inside the app (More > Google Login, Privacy & Terms or More > App Lock)."
    )

    val termsAndConditionsFullText = listOf(
        "1. Record-Keeping Tool: MoneyFlow (com.moneyflow.fyz) is a personal financial tracking and budgeting tool, not a licensed bank, payment processor, or investment advisor.",
        "2. Bill Reminders: Marking a bill as paid records the transaction locally in MoneyFlow; it does not transmit funds to any utility or service provider.",
        "3. Calculator Estimates: Loan, EMI, retirement, and tax calculator outputs are mathematical estimates based on your inputs.",
        "4. Data Access Guarantee: You retain perpetual access to view, export, or delete your personal financial data at any time."
    )
}
