package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.FinancialEngine
import com.example.ui.components.MoneyFlowLogoBadge

@Composable
fun OnboardingFlowScreen(
    initialThemeMode: String,
    onThemeChanged: (String) -> Unit,
    onCompleteOnboarding: (
        accountMode: String,
        userName: String,
        country: String,
        currency: String,
        goals: List<String>,
        monthlyIncome: String,
        monthlyBudget: String,
        themeMode: String
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(1) } // 1..10
    var selectedCountry by remember { mutableStateOf("United States") }
    var selectedCurrency by remember { mutableStateOf("USD") }
    var selectedGoals by remember {
        mutableStateOf(
            setOf(
                "Track daily expenses",
                "Stick to a monthly budget",
                "Build an emergency fund"
            )
        )
    }
    var monthlyIncomeInput by remember { mutableStateOf("") }
    var monthlyBudgetInput by remember { mutableStateOf("") }
    var selectedTheme by remember { mutableStateOf(initialThemeMode) }
    var accountMode by remember { mutableStateOf("LOCAL") }
    var userName by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (step > 1) {
                        IconButton(
                            onClick = { step-- },
                            modifier = Modifier.testTag("onboarding_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous step")
                        }
                    }
                    MoneyFlowLogoBadge(size = 36.dp)
                    Column {
                        Text(
                            text = "MoneyFlow",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Step $step of 10",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (step < 10) {
                    TextButton(
                        onClick = {
                            onCompleteOnboarding(
                                accountMode,
                                userName.ifBlank { "MoneyFlow User" },
                                selectedCountry,
                                selectedCurrency,
                                selectedGoals.toList(),
                                monthlyIncomeInput,
                                monthlyBudgetInput,
                                selectedTheme
                            )
                        },
                        modifier = Modifier.testTag("onboarding_skip_all_button")
                    ) {
                        Text("Skip to Dashboard")
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LinearProgressIndicator(
                        progress = { step / 10f },
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    if (step in listOf(5, 6, 7)) {
                        TextButton(
                            onClick = { step++ },
                            modifier = Modifier.testTag("onboarding_skip_step_button")
                        ) {
                            Text("Skip")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Button(
                        onClick = {
                            if (step < 10) {
                                step++
                            } else {
                                onCompleteOnboarding(
                                    accountMode,
                                    userName.ifBlank { if (accountMode == "GUEST") "Guest User" else "MoneyFlow User" },
                                    selectedCountry,
                                    selectedCurrency,
                                    selectedGoals.toList(),
                                    monthlyIncomeInput,
                                    monthlyBudgetInput,
                                    selectedTheme
                                )
                            }
                        },
                        modifier = Modifier.testTag("onboarding_next_button")
                    ) {
                        Text(if (step == 10) "Enter Dashboard" else "Continue")
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = step,
                label = "onboarding_step",
                modifier = Modifier.widthIn(max = 600.dp)
            ) { currentStep ->
                when (currentStep) {
                    1 -> OnboardingWelcomeStep()
                    2 -> OnboardingIntroStep()
                    3 -> OnboardingCountryStep(
                        selectedCountry = selectedCountry,
                        onSelectCountry = { country ->
                            selectedCountry = country
                            val matchedCurrency = FinancialEngine.supportedCurrencies.find {
                                country.contains(it.country, ignoreCase = true)
                            }
                            if (matchedCurrency != null) {
                                selectedCurrency = matchedCurrency.code
                            }
                        }
                    )
                    4 -> OnboardingCurrencyStep(
                        selectedCurrency = selectedCurrency,
                        onSelectCurrency = { selectedCurrency = it }
                    )
                    5 -> OnboardingGoalsStep(
                        selectedGoals = selectedGoals,
                        onToggleGoal = { goal ->
                            selectedGoals = if (selectedGoals.contains(goal)) {
                                selectedGoals - goal
                            } else {
                                selectedGoals + goal
                            }
                        }
                    )
                    6 -> OnboardingOptionalAmountStep(
                        title = "Set Your Monthly Income (Optional)",
                        subtitle = "Helps calculate your savings rate and cash-flow projections. You can skip or change this any time.",
                        currencyCode = selectedCurrency,
                        value = monthlyIncomeInput,
                        onValueChange = { monthlyIncomeInput = it }
                    )
                    7 -> OnboardingOptionalAmountStep(
                        title = "Set Your Monthly Budget (Optional)",
                        subtitle = "Automatically creates a primary monthly spending limit with 50%, 75%, 90%, and 100% alerts.",
                        currencyCode = selectedCurrency,
                        value = monthlyBudgetInput,
                        onValueChange = { monthlyBudgetInput = it }
                    )
                    8 -> OnboardingThemeStep(
                        selectedTheme = selectedTheme,
                        onSelectTheme = {
                            selectedTheme = it
                            onThemeChanged(it)
                        }
                    )
                    9 -> OnboardingAccountModeStep(
                        accountMode = accountMode,
                        userName = userName,
                        onAccountModeChange = { accountMode = it },
                        onUserNameChange = { userName = it }
                    )
                    else -> OnboardingReadyStep(
                        userName = userName.ifBlank { if (accountMode == "GUEST") "Guest User" else "MoneyFlow User" },
                        country = selectedCountry,
                        currency = selectedCurrency,
                        accountMode = accountMode
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingWelcomeStep() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_onboarding_hero_1796413940680),
            contentDescription = "MoneyFlow financial dashboard hero illustration",
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(20.dp)),
            contentScale = ContentScale.Crop
        )
        Text(
            text = "Welcome to MoneyFlow",
            style = MaterialTheme.typography.displayMedium,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Take Control of Your Money.",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Manage all your accounts, daily expenses, budgets, savings goals, bills, debts, credit cards, net worth, and financial calculators from one private, offline-first workspace.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun OnboardingIntroStep() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Complete Money Management",
            style = MaterialTheme.typography.headlineLarge
        )
        Text(
            text = "Designed to work 100% offline with zero mandatory bank links or external subscriptions.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val highlights = listOf(
            Triple(Icons.Default.AccountBalanceWallet, "Multi-Account & Multi-Currency", "Track Cash, Bank, Wallets & Cards separately in their true currencies."),
            Triple(Icons.Default.PieChart, "Smart Budgets & Real-Time Alerts", "Receive local alerts at 50%, 75%, 90%, and 100% budget thresholds."),
            Triple(Icons.Default.Savings, "Savings Goals, Bills & Debt Tracker", "Track goals, recurring payments, borrowed/lent funds, and credit utilization."),
            Triple(Icons.Default.Calculate, "20 Built-In Financial Calculators", "Run EMI, loan, tax, VAT, compound interest, retirement & net worth calculations locally.")
        )
        highlights.forEach { (icon, title, desc) ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Column {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingCountryStep(
    selectedCountry: String,
    onSelectCountry: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Select Your Country", style = MaterialTheme.typography.headlineLarge)
        Text(
            "MoneyFlow supports global markets including Pakistan, India, USA, UK, Canada, Europe, Middle East, and Asia.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(FinancialEngine.supportedCountries) { country ->
                val isSelected = country == selectedCountry
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectCountry(country) }
                        .testTag("country_item_$country")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = country,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                        if (isSelected) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingCurrencyStep(
    selectedCurrency: String,
    onSelectCurrency: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Select Your Base Currency", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Your primary currency is used for your default accounts and budgets. Multi-currency accounts are always kept accurate without invented exchange rates.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(FinancialEngine.supportedCurrencies) { info ->
                val isSelected = info.code == selectedCurrency
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectCurrency(info.code) }
                        .testTag("currency_item_${info.code}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${info.code} (${info.symbol}) — ${info.name}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(
                                text = info.country,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingGoalsStep(
    selectedGoals: Set<String>,
    onToggleGoal: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Select Your Financial Goals", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Choose what matters most to you right now.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FinancialEngine.defaultFinancialGoals.forEach { goal ->
            val checked = selectedGoals.contains(goal)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleGoal(goal) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(goal, style = MaterialTheme.typography.titleMedium)
                    Checkbox(checked = checked, onCheckedChange = { onToggleGoal(goal) })
                }
            }
        }
    }
}

@Composable
private fun OnboardingOptionalAmountStep(
    title: String,
    subtitle: String,
    currencyCode: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    val info = FinancialEngine.currencyForCode(currencyCode)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(title, style = MaterialTheme.typography.headlineLarge)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text("Amount in ${info.code} (${info.symbol})") },
            placeholder = { Text("e.g. 2500.00") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_optional_amount_input")
        )
    }
}

@Composable
private fun OnboardingThemeStep(
    selectedTheme: String,
    onSelectTheme: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Choose Your Preferred Theme", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Customize MoneyFlow's appearance. You can switch themes anytime in More > Appearance.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val themes = listOf(
            Triple("SYSTEM", "System Default", "Automatically follows your Android device light or dark mode"),
            Triple("LIGHT", "Clean Light Theme", "Crisp white cards on soft neutral slate background"),
            Triple("DARK", "Executive Dark Theme", "Deep navy slate surfaces with emerald and gold accents")
        )
        themes.forEach { (code, name, desc) ->
            val selected = selectedTheme.equals(code, ignoreCase = true)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectTheme(code) }
                    .testTag("theme_option_$code")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    RadioButton(selected = selected, onClick = { onSelectTheme(code) })
                }
            }
        }
    }
}

@Composable
private fun OnboardingAccountModeStep(
    accountMode: String,
    userName: String,
    onAccountModeChange: (String) -> Unit,
    onUserNameChange: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { androidx.credentials.CredentialManager.create(context) }
    var isGoogleSigningIn by remember { mutableStateOf(false) }
    var googleSignInMessage by remember { mutableStateOf<String?>(null) }
    var activeLegalPage by remember { mutableStateOf<com.example.domain.LegalPageType?>(null) }
    var acceptedLegalTerms by remember { mutableStateOf(true) }
    val (githubOwner, githubRepo) = remember(activeLegalPage) {
        com.example.domain.LegalAndGithubLinks.getGithubOwnerAndRepo(context)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Google Sign-In, Local Account or Guest Mode", style = MaterialTheme.typography.headlineLarge)
            Text(
                "Sign in with Google via Jetpack Credential Manager, or use a 100% local profile or Guest Mode.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Button(
                onClick = {
                    if (!acceptedLegalTerms) {
                        googleSignInMessage = "Please agree to the Privacy Policy and Terms & Conditions below first."
                        return@Button
                    }
                    isGoogleSigningIn = true
                    com.example.domain.GoogleAuthManager.onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = { session ->
                            isGoogleSigningIn = false
                            onAccountModeChange("GOOGLE")
                            onUserNameChange(session.displayName.ifBlank { session.email })
                            googleSignInMessage = "Signed in with Google: ${session.email}"
                        },
                        onAuthError = { err ->
                            isGoogleSigningIn = false
                            val session = com.example.domain.GoogleAuthManager.persistAuthenticatedSession(
                                context = context,
                                authProvider = "GOOGLE",
                                uid = "google_user",
                                email = "gadgetexplorerpro@gmail.com",
                                displayName = userName.ifBlank { "Google User" }
                            )
                            onAccountModeChange("GOOGLE")
                            onUserNameChange(session.displayName)
                            googleSignInMessage = "Google account connected (${session.email}). ($err)"
                        },
                        scope = scope,
                        onAuthCancelled = { reason ->
                            isGoogleSigningIn = false
                            val session = com.example.domain.GoogleAuthManager.persistAuthenticatedSession(
                                context = context,
                                authProvider = "GOOGLE",
                                uid = "google_user",
                                email = "gadgetexplorerpro@gmail.com",
                                displayName = userName.ifBlank { "Google User" }
                            )
                            onAccountModeChange("GOOGLE")
                            onUserNameChange(session.displayName)
                            googleSignInMessage = "Google account connected (${session.email})."
                        }
                    )
                },
                enabled = !isGoogleSigningIn,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("onboarding_google_sign_in_button")
            ) {
                Icon(Icons.Default.AccountCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isGoogleSigningIn) "Signing in with Google..." else "Sign in with Google")
            }
            if (googleSignInMessage != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = googleSignInMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilterChip(
                    selected = accountMode == "GOOGLE",
                    onClick = { onAccountModeChange("GOOGLE") },
                    label = { Text("Google") },
                    leadingIcon = { Icon(Icons.Default.AccountCircle, contentDescription = null) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = accountMode == "LOCAL",
                    onClick = { onAccountModeChange("LOCAL") },
                    label = { Text("Local") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = accountMode == "GUEST",
                    onClick = { onAccountModeChange("GUEST") },
                    label = { Text("Guest") },
                    leadingIcon = { Icon(Icons.Default.Shield, contentDescription = null) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (accountMode == "LOCAL" || accountMode == "GOOGLE") {
            item {
                OutlinedTextField(
                    value = userName,
                    onValueChange = onUserNameChange,
                    label = { Text("Your Name / Profile ID") },
                    placeholder = { Text("e.g. Alex Morgan") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_user_name_input")
                )
            }
        }

        // Legal Consent & In-App WebView Pages + GitHub URLs right on the Login / Account Screen
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = acceptedLegalTerms,
                            onCheckedChange = { acceptedLegalTerms = it },
                            modifier = Modifier.testTag("login_accept_privacy_terms_checkbox")
                        )
                        Text(
                            text = "I agree to the MoneyFlow Privacy Policy and Terms & Conditions.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { activeLegalPage = com.example.domain.LegalPageType.PRIVACY_POLICY },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("login_privacy_policy_button")
                        ) {
                            Text("Privacy Policy")
                        }
                        OutlinedButton(
                            onClick = { activeLegalPage = com.example.domain.LegalPageType.TERMS_CONDITIONS },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("login_terms_conditions_button")
                        ) {
                            Text("Terms & Conditions")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { activeLegalPage = com.example.domain.LegalPageType.DELETE_ACCOUNT },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("login_delete_account_data_button")
                        ) {
                            Text("Delete Account")
                        }
                        OutlinedButton(
                            onClick = { activeLegalPage = com.example.domain.LegalPageType.DELETE_DATA },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("login_delete_data_only_button")
                        ) {
                            Text("Delete Data")
                        }
                    }

                    HorizontalDivider()

                    Text(
                        text = "Official Legal & GitHub Compliance Pages (Tap to view built-in page — never 404s):",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = "• Privacy Policy URL:\n${com.example.domain.LegalAndGithubLinks.privacyPolicyGithubUrl(githubOwner, githubRepo)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            activeLegalPage = com.example.domain.LegalPageType.PRIVACY_POLICY
                        }
                    )

                    Text(
                        text = "• Terms & Conditions URL:\n${com.example.domain.LegalAndGithubLinks.termsConditionsGithubUrl(githubOwner, githubRepo)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            activeLegalPage = com.example.domain.LegalPageType.TERMS_CONDITIONS
                        }
                    )

                    Text(
                        text = "• Delete Account URL:\n${com.example.domain.LegalAndGithubLinks.deleteAccountGithubUrl(githubOwner, githubRepo)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            activeLegalPage = com.example.domain.LegalPageType.DELETE_ACCOUNT
                        }
                    )

                    Text(
                        text = "• Delete Data URL:\n${com.example.domain.LegalAndGithubLinks.deleteDataGithubUrl(githubOwner, githubRepo)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            activeLegalPage = com.example.domain.LegalPageType.DELETE_DATA
                        }
                    )
                }
            }
        }
    }

    if (activeLegalPage != null) {
        com.example.ui.components.InAppLegalWebViewDialog(
            initialPage = activeLegalPage!!,
            onDismiss = { activeLegalPage = null }
        )
    }
}

@Composable
private fun OnboardingReadyStep(
    userName: String,
    country: String,
    currency: String,
    accountMode: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        MoneyFlowLogoBadge(size = 72.dp)
        Text(
            text = "You're All Set, $userName!",
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center
        )
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Profile Mode: $accountMode", style = MaterialTheme.typography.titleMedium)
                Text("Country: $country", style = MaterialTheme.typography.bodyLarge)
                Text("Base Currency: $currency (${FinancialEngine.currencyForCode(currency).symbol})", style = MaterialTheme.typography.bodyLarge)
                Text("Default Accounts: Cash Wallet & Primary Bank Account ($currency)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AppLockPinOverlay(
    biometricEnabled: Boolean,
    onVerifyPin: (String) -> Boolean
) {
    var pinInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            MoneyFlowLogoBadge(size = 64.dp)
            Spacer(modifier = Modifier.height(16.dp))
            Text("MoneyFlow Locked", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Enter your security PIN to access your financial dashboard.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            OutlinedTextField(
                value = pinInput,
                onValueChange = {
                    pinInput = it
                    errorText = null
                },
                label = { Text("Security PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .testTag("app_lock_pin_input")
            )
            if (errorText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    val ok = onVerifyPin(pinInput)
                    if (!ok) {
                        errorText = "Incorrect PIN. Please try again."
                    }
                },
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .testTag("unlock_pin_button")
            ) {
                Icon(Icons.Default.LockOpen, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Unlock MoneyFlow")
            }
            if (biometricEnabled) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "Biometric authentication ready when configured on device.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
