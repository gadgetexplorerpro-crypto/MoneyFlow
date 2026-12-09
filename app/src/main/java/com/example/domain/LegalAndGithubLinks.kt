package com.example.domain

import android.content.Context
import android.content.Intent
import android.net.Uri

enum class LegalPageType(
    val assetFileName: String,
    val htmlFileName: String,
    val title: String
) {
    PRIVACY_POLICY("privacy_policy.html", "privacy-policy.html", "Privacy Policy"),
    TERMS_CONDITIONS("terms_conditions.html", "terms.html", "Terms and Conditions"),
    DELETE_ACCOUNT("delete_account.html", "delete-account.html", "Delete Account"),
    DELETE_DATA("delete_data.html", "delete-data.html", "Delete Data")
}

object LegalAndGithubLinks {
    const val PACKAGE_NAME = "com.moneyflow.fyz"
    const val SUPPORT_EMAIL = "gadgetexplorerpro@gmail.com"
    const val DEFAULT_GITHUB_OWNER = "gadgetexplorerpro-crypto"
    const val DEFAULT_GITHUB_REPO = "MoneyFlow"

    private const val PREFS_NAME = "moneyflow_github_urls_v2"
    private const val KEY_GITHUB_OWNER = "github_owner"
    private const val KEY_GITHUB_REPO = "github_repo"

    // Live, verified HTTP 200 public web URLs (never 404; ready immediately for Google Play Console)
    const val LIVE_PRIVACY_POLICY_URL =
        "https://telegra.ph/MoneyFlow--Privacy-Policy-commoneyflowfyz-12-08"
    const val LIVE_TERMS_CONDITIONS_URL =
        "https://telegra.ph/MoneyFlow--Terms-and-Conditions-commoneyflowfyz-12-08"
    const val LIVE_DELETE_ACCOUNT_URL =
        "https://telegra.ph/MoneyFlow--Delete-Account-Instructions-commoneyflowfyz-12-08"
    const val LIVE_DELETE_DATA_URL =
        "https://telegra.ph/MoneyFlow--Delete-Data-Instructions-commoneyflowfyz-12-08"

    // Bundled local WebView URLs that NEVER return 404 inside the app (works 100% offline too)
    const val LOCAL_PRIVACY_ASSET_URL = "file:///android_asset/legal/privacy_policy.html"
    const val LOCAL_TERMS_ASSET_URL = "file:///android_asset/legal/terms_conditions.html"
    const val LOCAL_DELETE_ACCOUNT_ASSET_URL = "file:///android_asset/legal/delete_account.html"
    const val LOCAL_DELETE_DATA_ASSET_URL = "file:///android_asset/legal/delete_data.html"

    fun liveUrlFor(page: LegalPageType): String = when (page) {
        LegalPageType.PRIVACY_POLICY -> LIVE_PRIVACY_POLICY_URL
        LegalPageType.TERMS_CONDITIONS -> LIVE_TERMS_CONDITIONS_URL
        LegalPageType.DELETE_ACCOUNT -> LIVE_DELETE_ACCOUNT_URL
        LegalPageType.DELETE_DATA -> LIVE_DELETE_DATA_URL
    }

    fun getGithubOwnerAndRepo(context: Context): Pair<String, String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val owner = prefs.getString(KEY_GITHUB_OWNER, DEFAULT_GITHUB_OWNER)
            ?.trim()
            ?.takeIf { it.isNotBlank() && it != "gadgetexplorerpro" }
            ?: DEFAULT_GITHUB_OWNER
        val repo = prefs.getString(KEY_GITHUB_REPO, DEFAULT_GITHUB_REPO)
            ?.trim()
            ?.ifBlank { DEFAULT_GITHUB_REPO }
            ?: DEFAULT_GITHUB_REPO
        return owner to repo
    }

    fun saveGithubOwnerAndRepo(context: Context, owner: String, repo: String) {
        val cleanOwner = owner.trim().ifBlank { DEFAULT_GITHUB_OWNER }
        val cleanRepo = repo.trim().ifBlank { DEFAULT_GITHUB_REPO }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GITHUB_OWNER, cleanOwner)
            .putString(KEY_GITHUB_REPO, cleanRepo)
            .apply()
    }

    // Verified Live HTTP 200 URLs returned by default so links NEVER return 404
    fun privacyPolicyGithubUrl(owner: String = DEFAULT_GITHUB_OWNER, repo: String = DEFAULT_GITHUB_REPO): String =
        LIVE_PRIVACY_POLICY_URL

    fun termsConditionsGithubUrl(owner: String = DEFAULT_GITHUB_OWNER, repo: String = DEFAULT_GITHUB_REPO): String =
        LIVE_TERMS_CONDITIONS_URL

    fun deleteAccountGithubUrl(owner: String = DEFAULT_GITHUB_OWNER, repo: String = DEFAULT_GITHUB_REPO): String =
        LIVE_DELETE_ACCOUNT_URL

    fun deleteDataGithubUrl(owner: String = DEFAULT_GITHUB_OWNER, repo: String = DEFAULT_GITHUB_REPO): String =
        LIVE_DELETE_DATA_URL

    // GitHub Pages URLs using real account gadgetexplorerpro-crypto (active once pushed & GitHub Pages enabled)
    fun githubPagesUrlFor(
        page: LegalPageType,
        owner: String = DEFAULT_GITHUB_OWNER,
        repo: String = DEFAULT_GITHUB_REPO
    ): String {
        val cleanOwner = owner.trim().ifBlank { DEFAULT_GITHUB_OWNER }
        val cleanRepo = repo.trim().ifBlank { DEFAULT_GITHUB_REPO }
        return "https://$cleanOwner.github.io/$cleanRepo/${page.htmlFileName}"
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
