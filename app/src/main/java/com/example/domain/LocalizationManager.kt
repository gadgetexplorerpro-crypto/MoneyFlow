package com.example.domain

object LocalizationManager {

    data class SupportedLanguage(
        val code: String,
        val nativeName: String,
        val englishName: String,
        val isRtl: Boolean = false
    )

    val supportedLanguages = listOf(
        SupportedLanguage("en", "English", "English", false),
        SupportedLanguage("ur", "اردو", "Urdu", true),
        SupportedLanguage("ar", "العربية", "Arabic", true),
        SupportedLanguage("hi", "हिन्दी", "Hindi", false),
        SupportedLanguage("es", "Español", "Spanish", false),
        SupportedLanguage("fr", "Français", "French", false),
        SupportedLanguage("de", "Deutsch", "German", false),
        SupportedLanguage("pt", "Português", "Portuguese", false),
        SupportedLanguage("zh", "中文", "Chinese", false)
    )

    fun isRtl(languageCode: String): Boolean {
        return supportedLanguages.find { it.code == languageCode }?.isRtl == true
    }

    fun translate(key: String, lang: String): String {
        val map = translations[lang] ?: translations["en"]!!
        return map[key] ?: translations["en"]?.get(key) ?: key
    }

    private val translations: Map<String, Map<String, String>> = mapOf(
        "en" to mapOf(
            "nav_home" to "Home",
            "nav_transactions" to "Transactions",
            "nav_budgets" to "Budgets",
            "nav_statistics" to "Statistics",
            "nav_more" to "More",
            "tagline" to "Take Control of Your Money.",
            "total_balance" to "Total Balance",
            "income" to "Income",
            "expenses" to "Expenses",
            "transfers" to "Transfers",
            "monthly_savings" to "Monthly Savings",
            "add_transaction" to "Add Transaction",
            "empty_dashboard_title" to "No Transactions Recorded Yet",
            "empty_dashboard_subtitle" to "Start tracking your real income, expenses, and transfers cleanly offline.",
            "add_first_transaction" to "Add Your First Transaction"
        ),
        "ur" to mapOf(
            "nav_home" to "ہوم",
            "nav_transactions" to "لین دین",
            "nav_budgets" to "بجٹ",
            "nav_statistics" to "اعداد و شمار",
            "nav_more" to "مزید",
            "tagline" to "اپنے پیسوں پر مکمل کنٹرول حاصل کریں۔",
            "total_balance" to "کل بیلنس",
            "income" to "آمدنی",
            "expenses" to "اخراجات",
            "transfers" to "منتقلی",
            "monthly_savings" to "ماہانہ بچت",
            "add_transaction" to "لین دین شامل کریں",
            "empty_dashboard_title" to "ابھی تک کوئی لین دین درج نہیں ہوا",
            "empty_dashboard_subtitle" to "اپنی آمدنی اور اخراجات کا مکمل حساب کتاب رکھیں۔",
            "add_first_transaction" to "اپنا پہلا لین دین شامل کریں"
        ),
        "ar" to mapOf(
            "nav_home" to "الرئيسية",
            "nav_transactions" to "المعاملات",
            "nav_budgets" to "الميزانيات",
            "nav_statistics" to "الإحصائيات",
            "nav_more" to "المزيد",
            "tagline" to "تحكم في أموالك بالكامل.",
            "total_balance" to "إجمالي الرصيد",
            "income" to "الدخل",
            "expenses" to "المصروفات",
            "transfers" to "التحويلات",
            "monthly_savings" to "المدخرات الشهرية",
            "add_transaction" to "إضافة معاملة",
            "empty_dashboard_title" to "لا توجد معاملات مسجلة بعد",
            "empty_dashboard_subtitle" to "ابدأ بتتبع دخلك ومصروفاتك بدقة.",
            "add_first_transaction" to "أضف معاملتك الأولى"
        ),
        "hi" to mapOf(
            "nav_home" to "होम",
            "nav_transactions" to "लेन-देन",
            "nav_budgets" to "बजट",
            "nav_statistics" to "आंकड़े",
            "nav_more" to "अधिक",
            "tagline" to "अपने पैसे पर नियंत्रण रखें।",
            "total_balance" to "कुल शेष",
            "income" to "आय",
            "expenses" to "खर्च",
            "transfers" to "ट्रांसफर",
            "monthly_savings" to "मासिक बचत",
            "add_transaction" to "लेन-देन जोड़ें",
            "empty_dashboard_title" to "अभी तक कोई लेन-देन नहीं",
            "empty_dashboard_subtitle" to "अपनी आय और खर्चों को ट्रैक करना शुरू करें।",
            "add_first_transaction" to "अपना पहला लेन-देन जोड़ें"
        ),
        "es" to mapOf(
            "nav_home" to "Inicio",
            "nav_transactions" to "Transacciones",
            "nav_budgets" to "Presupuestos",
            "nav_statistics" to "Estadísticas",
            "nav_more" to "Más",
            "tagline" to "Toma el control de tu dinero.",
            "total_balance" to "Balance Total",
            "income" to "Ingresos",
            "expenses" to "Gastos",
            "transfers" to "Transferencias",
            "monthly_savings" to "Ahorro Mensual",
            "add_transaction" to "Añadir Transacción",
            "empty_dashboard_title" to "Sin transacciones registradas",
            "empty_dashboard_subtitle" to "Comienza a registrar tus ingresos y gastos.",
            "add_first_transaction" to "Añade tu primera transacción"
        ),
        "fr" to mapOf(
            "nav_home" to "Accueil",
            "nav_transactions" to "Transactions",
            "nav_budgets" to "Budgets",
            "nav_statistics" to "Statistiques",
            "nav_more" to "Plus",
            "tagline" to "Prenez le contrôle de votre argent.",
            "total_balance" to "Solde Total",
            "income" to "Revenus",
            "expenses" to "Dépenses",
            "transfers" to "Virements",
            "monthly_savings" to "Épargne Mensuelle",
            "add_transaction" to "Ajouter une Transaction",
            "empty_dashboard_title" to "Aucune transaction enregistrée",
            "empty_dashboard_subtitle" to "Commencez à suivre vos revenus et dépenses.",
            "add_first_transaction" to "Ajouter votre première transaction"
        ),
        "de" to mapOf(
            "nav_home" to "Start",
            "nav_transactions" to "Buchungen",
            "nav_budgets" to "Budgets",
            "nav_statistics" to "Statistiken",
            "nav_more" to "Mehr",
            "tagline" to "Übernehmen Sie die Kontrolle über Ihr Geld.",
            "total_balance" to "Gesamtsaldo",
            "income" to "Einnahmen",
            "expenses" to "Ausgaben",
            "transfers" to "Umbuchungen",
            "monthly_savings" to "Monatliche Ersparnis",
            "add_transaction" to "Buchung hinzufügen",
            "empty_dashboard_title" to "Noch keine Buchungen",
            "empty_dashboard_subtitle" to "Erfassen Sie Ihre Einnahmen und Ausgaben.",
            "add_first_transaction" to "Erste Buchung hinzufügen"
        ),
        "pt" to mapOf(
            "nav_home" to "Início",
            "nav_transactions" to "Transações",
            "nav_budgets" to "Orçamentos",
            "nav_statistics" to "Estatísticas",
            "nav_more" to "Mais",
            "tagline" to "Assuma o controle do seu dinheiro.",
            "total_balance" to "Saldo Total",
            "income" to "Receitas",
            "expenses" to "Despesas",
            "transfers" to "Transferências",
            "monthly_savings" to "Economia Mensal",
            "add_transaction" to "Adicionar Transação",
            "empty_dashboard_title" to "Nenhuma transação registrada",
            "empty_dashboard_subtitle" to "Comece a acompanhar suas finanças.",
            "add_first_transaction" to "Adicionar primeira transação"
        ),
        "zh" to mapOf(
            "nav_home" to "首页",
            "nav_transactions" to "账单",
            "nav_budgets" to "预算",
            "nav_statistics" to "统计",
            "nav_more" to "更多",
            "tagline" to "掌控您的个人财务。",
            "total_balance" to "总资产余额",
            "income" to "收入",
            "expenses" to "支出",
            "transfers" to "转账",
            "monthly_savings" to "本月结余",
            "add_transaction" to "记一笔",
            "empty_dashboard_title" to "暂无账单记录",
            "empty_dashboard_subtitle" to "立即开始离线管理您的收入、支出与预算。",
            "add_first_transaction" to "记录第一笔账单"
        )
    )
}
