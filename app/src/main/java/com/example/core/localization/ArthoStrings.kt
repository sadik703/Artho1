package com.example.core.localization

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.local.CategoryEntity
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.CurrencyDisplayMode
import com.example.domain.model.SyncBannerState
import com.example.domain.model.TransactionType
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class ArthoStrings(
    val appTitle: String,
    val tagline: String,
    // Onboarding
    val welcomeSubtitle: String,
    val chooseLanguage: String,
    val chooseCurrency: String,
    val getStarted: String,
    // Bottom Navigation
    val navHome: String,
    val navTransactions: String,
    val navBudgets: String,
    val navGoals: String,
    val navInsights: String,
    val quickAddDescription: String,
    // Home / Dashboard
    val netCashFlow: String,
    val cashFlowHelper: String,
    val incomeLabel: String,
    val expenseLabel: String,
    val noTransactionsYet: String,
    val noTransactionsTip: String,
    val addFirstTransaction: String,
    val createBudgetCta: String,
    val settingsButtonDesc: String,
    val heroTabCashFlow: String,
    val heroTabBudgetLeft: String,
    val heroNoBudgetTitle: String,
    val heroNoBudgetDesc: String,
    val heroSafePerDayLabel: String,
    val heroDaysLeftLabel: String,
    val heroOverByLabel: String,
    // Sync states
    val syncLocalOnly: String,
    val syncWaiting: String,
    val syncSyncing: String,
    val syncSynced: String,
    val syncNeedsAttention: String,
    // Transactions
    val searchTransactionsHint: String,
    val filterAll: String,
    val filterIncome: String,
    val filterExpense: String,
    val today: String,
    val yesterday: String,
    val editTransaction: String,
    val addTransaction: String,
    val amountLabel: String,
    val categoryLabel: String,
    val dateLabel: String,
    val noteOptionalLabel: String,
    val save: String,
    val cancel: String,
    val delete: String,
    val confirmDeleteTitle: String,
    val confirmDeleteTransactionMsg: String,
    val validationAmountError: String,
    val validationCategoryError: String,
    val noMatchingTransactions: String,
    val filterByDate: String,
    val noTransactionsOnDate: String,
    // Budgets
    val monthlyBudgets: String,
    val addBudget: String,
    val editBudget: String,
    val overallMonthlyBudget: String,
    val budgetLimitLabel: String,
    val alertThresholdLabel: String,
    val usedLabel: String,
    val remainingLabel: String,
    val overBudgetLabel: String,
    val nearLimitLabel: String,
    val noBudgetsYet: String,
    val noBudgetsTip: String,
    val confirmDeleteBudgetMsg: String,
    val budgetAlertsTitle: String,
    val budgetAlertsSubtitle: String,
    val budgetAlertsEnabledMsg: String,
    val budgetAlertsDeniedMsg: String,
    val budgetAlertsBannerTitle: String,
    val budgetAlertsEnableCta: String,
    // Goals
    val addGoal: String,
    val editGoal: String,
    val goalTitleLabel: String,
    val targetAmountLabel: String,
    val savedSoFarLabel: String,
    val targetDateOptional: String,
    val contribute: String,
    val contributionAmountLabel: String,
    val noGoalsYet: String,
    val noGoalsTip: String,
    // Insights
    val insightsTitle: String,
    val categoryBreakdown: String,
    val noInsightsData: String,
    val transactionsCountLabel: String,
    val showAllCategories: String,
    val allCategoriesTitle: String,
    val searchCategoriesHint: String,
    val noCategoriesMatch: String,
    val cashFlowTrendTitle: String,
    val granularityDaily: String,
    val granularityWeekly: String,
    val granularityMonthly: String,
    val modePeriod: String,
    val modeCumulative: String,
    val positiveLabel: String,
    val negativeLabel: String,
    val evenLabel: String,
    val tapGraphHint: String,
    val noCashFlowDataTip: String,
    val viewGraphCta: String,
    // Settings & Cloud Sync
    val settingsTitle: String,
    val preferencesSection: String,
    val languageSetting: String,
    val currencyDisplaySetting: String,
    val themeSetting: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val accentColorSetting: String,
    val signInWithGoogle: String,
    val googleBackupTitle: String,
    val googleBackupDesc: String,
    val dismissLabel: String,
    val syncNow: String,
    val signOut: String,
    val deleteCloudData: String,
    val deleteCloudDataConfirm: String,
    val categoriesSection: String,
    val addCustomCategory: String,
    val customCategoryName: String,
    val archivedBadge: String,
    val exportCsv: String,
    val exportJsonBackup: String,
    val restoreJsonBackup: String,
    val restoreSuccessMsg: String,
    val restoreErrorMsg: String,
    val clearLocalData: String,
    val clearLocalDataConfirm: String,
    val replayOnboarding: String,
    val privacyNoticeTitle: String,
    val privacyNoticeBody: String,
    val disclaimerFooter: String,
    // App Updates
    val updateAvailableTitle: String,
    val updateAvailableDesc: String,
    val updateNowCta: String,
    val updateLaterCta: String,
    val checkForUpdates: String,
    val checkingForUpdates: String,
    val upToDateMsg: String,
    val updateCheckErrorMsg: String,
    val updateNotConfiguredMsg: String,
    // Categories
    val categoryNames: Map<String, String>
)

val EnglishStrings = ArthoStrings(
    appTitle = "Artho-অর্থ",
    tagline = "Understand your money.",
    welcomeSubtitle = "A calm, offline-first companion to track your income, spending, budgets, and savings goals.",
    chooseLanguage = "Language",
    chooseCurrency = "BDT Display",
    getStarted = "Start tracking",
    navHome = "Home",
    navTransactions = "History",
    navBudgets = "Budgets",
    navGoals = "Savings",
    navInsights = "Insights",
    quickAddDescription = "Add transaction",
    netCashFlow = "Net Cash Flow",
    cashFlowHelper = "Income minus expenses this month",
    incomeLabel = "Income",
    expenseLabel = "Expense",
    noTransactionsYet = "No transactions this month",
    noTransactionsTip = "Tap + below to record your first income or expense in seconds.",
    addFirstTransaction = "Record first entry",
    createBudgetCta = "Create budget",
    settingsButtonDesc = "Settings and account",
    heroTabCashFlow = "Cash Flow",
    heroTabBudgetLeft = "Budget Left",
    heroNoBudgetTitle = "No budget set yet",
    heroNoBudgetDesc = "Set a weekly or monthly limit to see how much you can safely spend.",
    heroSafePerDayLabel = "/day left",
    heroDaysLeftLabel = "days left",
    heroOverByLabel = "Over by",
    syncLocalOnly = "Local only",
    syncWaiting = "Waiting to sync",
    syncSyncing = "Syncing…",
    syncSynced = "Synced",
    syncNeedsAttention = "Needs attention",
    searchTransactionsHint = "Search notes or categories…",
    filterAll = "All",
    filterIncome = "Income",
    filterExpense = "Expense",
    today = "Today",
    yesterday = "Yesterday",
    editTransaction = "Edit Transaction",
    addTransaction = "Add Transaction",
    amountLabel = "Amount",
    categoryLabel = "Category",
    dateLabel = "Date",
    noteOptionalLabel = "Optional note",
    save = "Save",
    cancel = "Cancel",
    delete = "Delete",
    confirmDeleteTitle = "Delete record?",
    confirmDeleteTransactionMsg = "This entry will be removed from your totals and history.",
    validationAmountError = "Enter a valid amount greater than 0",
    validationCategoryError = "Select a category",
    noMatchingTransactions = "No matching transactions found",
    filterByDate = "Pick date",
    noTransactionsOnDate = "No transactions recorded on this date",
    monthlyBudgets = "Monthly Budgets",
    addBudget = "Add Budget",
    editBudget = "Edit Budget",
    overallMonthlyBudget = "Overall Monthly Budget",
    budgetLimitLabel = "Monthly Limit",
    alertThresholdLabel = "Alert threshold (%)",
    usedLabel = "Used",
    remainingLabel = "Remaining",
    overBudgetLabel = "Over budget",
    nearLimitLabel = "Near limit",
    noBudgetsYet = "No budgets set for this month",
    noBudgetsTip = "Set an overall monthly limit or track categories like Food and Transport.",
    confirmDeleteBudgetMsg = "Remove this budget limit?",
    budgetAlertsTitle = "Budget alerts",
    budgetAlertsSubtitle = "Gentle notifications near or over your limit",
    budgetAlertsEnabledMsg = "Budget alerts turned on",
    budgetAlertsDeniedMsg = "Allow notifications in phone settings to receive budget alerts",
    budgetAlertsBannerTitle = "Get notified before you overspend",
    budgetAlertsEnableCta = "Enable",
    addGoal = "New Goal",
    editGoal = "Edit Goal",
    goalTitleLabel = "Goal name",
    targetAmountLabel = "Target amount",
    savedSoFarLabel = "Starting saved (optional)",
    targetDateOptional = "Target date (optional)",
    contribute = "Add savings",
    contributionAmountLabel = "Contribution amount",
    noGoalsYet = "No savings goals yet",
    noGoalsTip = "Create a target for an emergency fund, gadget, Eid trip, or education.",
    insightsTitle = "Insights & Reports",
    categoryBreakdown = "Spending Breakdown",
    noInsightsData = "Add expenses or income this month to see category breakdowns and trends.",
    transactionsCountLabel = "entries",
    showAllCategories = "All",
    allCategoriesTitle = "Choose category",
    searchCategoriesHint = "Search categories…",
    noCategoriesMatch = "No matching categories",
    cashFlowTrendTitle = "Cash flow trend",
    granularityDaily = "Daily",
    granularityWeekly = "Weekly",
    granularityMonthly = "Monthly",
    modePeriod = "Net",
    modeCumulative = "Running",
    positiveLabel = "Positive",
    negativeLabel = "Negative",
    evenLabel = "Even",
    tapGraphHint = "Tap or drag on the graph to inspect",
    noCashFlowDataTip = "Record income or expenses to see your cash flow swing above or below zero.",
    viewGraphCta = "Graph",
    settingsTitle = "Settings & Sync",
    preferencesSection = "Preferences",
    languageSetting = "Language",
    currencyDisplaySetting = "Currency Format",
    themeSetting = "Appearance",
    themeSystem = "System",
    themeLight = "Light",
    themeDark = "Dark",
    accentColorSetting = "Accent Color",
    signInWithGoogle = "Sign in with Google",
    googleBackupTitle = "Back up with Google",
    googleBackupDesc = "Keep your records safely synced across devices. You can also stay offline anytime.",
    dismissLabel = "Not now",
    syncNow = "Sync now",
    signOut = "Sign out",
    deleteCloudData = "Delete cloud backup",
    deleteCloudDataConfirm = "This permanently deletes your synced cloud records while keeping your local device copy intact.",
    categoriesSection = "Categories",
    addCustomCategory = "Add custom category",
    customCategoryName = "Category name",
    archivedBadge = "Archived",
    exportCsv = "Export Transactions (CSV)",
    exportJsonBackup = "Export Full Backup (JSON)",
    restoreJsonBackup = "Restore from JSON Backup",
    restoreSuccessMsg = "Backup restored successfully",
    restoreErrorMsg = "Could not read backup file",
    clearLocalData = "Clear local data",
    clearLocalDataConfirm = "This erases all transactions, budgets, and goals stored on this device. Export a backup first if needed.",
    replayOnboarding = "View intro guide",
    privacyNoticeTitle = "Privacy & Honest Scope",
    privacyNoticeBody = "Your financial amounts and notes are never sent to ad networks. Cloud backup is encrypted in transit and isolated strictly to your Google account.",
    disclaimerFooter = "ARTHO is a personal record-keeping and planning tool, not a bank, payment wallet, or investment adviser.",
    updateAvailableTitle = "New update ready",
    updateAvailableDesc = "Tap Update to download the latest APK and install it over your current app.",
    updateNowCta = "Update",
    updateLaterCta = "Later",
    checkForUpdates = "Check for updates",
    checkingForUpdates = "Checking for updates…",
    upToDateMsg = "You're on the latest version",
    updateCheckErrorMsg = "Could not check right now. Check your internet and try again.",
    updateNotConfiguredMsg = "Updates activate automatically after building via GitHub Actions.",
    categoryNames = mapOf(
        "cat_food" to "Food & Dining",
        "cat_groceries" to "Groceries & Bazaar",
        "cat_transport" to "Transport",
        "cat_rent" to "Rent & Housing",
        "cat_utilities" to "Utilities & Bills",
        "cat_mobile" to "Mobile & Internet",
        "cat_health" to "Health & Medicine",
        "cat_education" to "Education & Study",
        "cat_shopping" to "Shopping",
        "cat_family" to "Family & Gifts",
        "cat_other_expense" to "Other Expense",
        "cat_salary" to "Salary",
        "cat_tuition" to "Tuition & Freelance",
        "cat_business" to "Business",
        "cat_allowance" to "Allowance",
        "cat_gift_income" to "Bonus & Gift",
        "cat_other_income" to "Other Income"
    )
)

val BanglaStrings = ArthoStrings(
    appTitle = "Artho-অর্থ",
    tagline = "আপনার টাকার হিসাব সহজ করুন।",
    welcomeSubtitle = "আয়, খরচ, বাজেট এবং সঞ্চয়ের লক্ষ্য সহজে হিসাব রাখার অফলাইন-ফার্স্ট সঙ্গী।",
    chooseLanguage = "ভাষা",
    chooseCurrency = "টাকার চিহ্ন",
    getStarted = "শুরু করুন",
    navHome = "হোম",
    navTransactions = "লেনদেন",
    navBudgets = "বাজেট",
    navGoals = "সঞ্চয়",
    navInsights = "রিপোর্ট",
    quickAddDescription = "নতুন লেনদেন যোগ করুন",
    netCashFlow = "নিট নগদ প্রবাহ",
    cashFlowHelper = "এই মাসের মোট আয় থেকে মোট খরচ বাদ দিয়ে",
    incomeLabel = "আয়",
    expenseLabel = "খরচ",
    noTransactionsYet = "এই মাসে কোনো লেনদেন নেই",
    noTransactionsTip = "নিচের + বাটনে ট্যাপ করে আপনার প্রথম আয় বা খরচ যোগ করুন।",
    addFirstTransaction = "প্রথম হিসাব যোগ করুন",
    createBudgetCta = "বাজেট তৈরি করুন",
    settingsButtonDesc = "সেটিংস ও অ্যাকাউন্ট",
    heroTabCashFlow = "নগদ প্রবাহ",
    heroTabBudgetLeft = "বাজেট বাকি",
    heroNoBudgetTitle = "এখনো কোনো বাজেট নেই",
    heroNoBudgetDesc = "সাপ্তাহিক বা মাসিক সীমা সেট করে জানুন আর কত খরচ করা নিরাপদ।",
    heroSafePerDayLabel = "/দিন বাকি",
    heroDaysLeftLabel = "দিন বাকি",
    heroOverByLabel = "অতিরিক্ত খরচ",
    syncLocalOnly = "শুধু ফোনে সংরক্ষিত",
    syncWaiting = "সিঙ্কের অপেক্ষায়",
    syncSyncing = "সিঙ্ক হচ্ছে…",
    syncSynced = "সিঙ্ক সম্পন্ন",
    syncNeedsAttention = "মনোযোগ প্রয়োজন",
    searchTransactionsHint = "নোট বা ক্যাটাগরি খুঁজুন…",
    filterAll = "সব",
    filterIncome = "আয়",
    filterExpense = "খরচ",
    today = "আজ",
    yesterday = "গতকাল",
    editTransaction = "লেনদেন সম্পাদনা",
    addTransaction = "নতুন লেনদেন",
    amountLabel = "পরিমাণ",
    categoryLabel = "ক্যাটাগরি",
    dateLabel = "তারিখ",
    noteOptionalLabel = "নোট (ঐচ্ছিক)",
    save = "সংরক্ষণ",
    cancel = "বাতিল",
    delete = "মুছুন",
    confirmDeleteTitle = "তথ্য মুছে ফেলবেন?",
    confirmDeleteTransactionMsg = "এই লেনদেনটি আপনার মোট হিসাব ও তালিকা থেকে বাদ দেওয়া হবে।",
    validationAmountError = "০-এর চেয়ে বড় সঠিক পরিমাণ লিখুন",
    validationCategoryError = "একটি ক্যাটাগরি নির্বাচন করুন",
    noMatchingTransactions = "কোনো মিল পাওয়া যায়নি",
    filterByDate = "তারিখ বাছুন",
    noTransactionsOnDate = "এই তারিখে কোনো লেনদেন পাওয়া যায়নি",
    monthlyBudgets = "মাসিক বাজেট",
    addBudget = "নতুন বাজেট",
    editBudget = "বাজেট সম্পাদনা",
    overallMonthlyBudget = "মোট মাসিক বাজেট",
    budgetLimitLabel = "মাসিক সীমা",
    alertThresholdLabel = "সতর্কতা সীমা (%)",
    usedLabel = "ব্যবহৃত",
    remainingLabel = "বাকি",
    overBudgetLabel = "বাজেট অতিক্রান্ত",
    nearLimitLabel = "সীমার কাছাকাছি",
    noBudgetsYet = "এই মাসে কোনো বাজেট নেই",
    noBudgetsTip = "মোট মাসিক সীমা বা খাবার ও যাতায়াতের মতো খাতের বাজেট সেট করুন।",
    confirmDeleteBudgetMsg = "এই বাজেটটি মুছে ফেলবেন?",
    budgetAlertsTitle = "বাজেট সতর্কবার্তা",
    budgetAlertsSubtitle = "সীমার কাছাকাছি বা অতিক্রম করলে নোটিফিকেশন",
    budgetAlertsEnabledMsg = "বাজেট সতর্কবার্তা চালু হয়েছে",
    budgetAlertsDeniedMsg = "সতর্কবার্তা পেতে ফোনের সেটিংস থেকে নোটিফিকেশন চালু করুন",
    budgetAlertsBannerTitle = "বাড়তি খরচের আগেই নোটিফিকেশন পান",
    budgetAlertsEnableCta = "চালু করুন",
    addGoal = "নতুন লক্ষ্য",
    editGoal = "লক্ষ্য সম্পাদনা",
    goalTitleLabel = "লক্ষ্যের নাম",
    targetAmountLabel = "লক্ষ্য পরিমাণ",
    savedSoFarLabel = "শুরুর সঞ্চয় (ঐচ্ছিক)",
    targetDateOptional = "সম্ভাব্য তারিখ (ঐচ্ছিক)",
    contribute = "টাকা জমা দিন",
    contributionAmountLabel = "জমার পরিমাণ",
    noGoalsYet = "এখনো কোনো সঞ্চয়ের লক্ষ্য নেই",
    noGoalsTip = "জরুরি তহবিল, ভ্রমণ বা পড়াশোনার জন্য একটি সঞ্চয়ের লক্ষ্য তৈরি করুন।",
    insightsTitle = "বিশ্লেষণ ও রিপোর্ট",
    categoryBreakdown = "খরচের খাতসমূহ",
    noInsightsData = "খাতভিত্তিক বিশ্লেষণ দেখতে এই মাসে কিছু আয় বা খরচ যোগ করুন।",
    transactionsCountLabel = "টি লেনদেন",
    showAllCategories = "সবগুলো",
    allCategoriesTitle = "ক্যাটাগরি বেছে নিন",
    searchCategoriesHint = "ক্যাটাগরি খুঁজুন…",
    noCategoriesMatch = "কোনো ক্যাটাগরি পাওয়া যায়নি",
    cashFlowTrendTitle = "নগদ প্রবাহের গ্রাফ",
    granularityDaily = "দৈনিক",
    granularityWeekly = "সাপ্তাহিক",
    granularityMonthly = "মাসিক",
    modePeriod = "নিট",
    modeCumulative = "চলমান",
    positiveLabel = "ইতিবাচক",
    negativeLabel = "ঋণাত্মক",
    evenLabel = "সমান",
    tapGraphHint = "বিস্তারিত দেখতে গ্রাফে ট্যাপ বা ড্র্যাগ করুন",
    noCashFlowDataTip = "শূন্যের ওপরে বা নিচে প্রবাহ দেখতে আয় বা খরচ যোগ করুন।",
    viewGraphCta = "গ্রাফ",
    settingsTitle = "সেটিংস ও সিঙ্ক",
    preferencesSection = "পছন্দসমূহ",
    languageSetting = "ভাষা",
    currencyDisplaySetting = "টাকার প্রদর্শন",
    themeSetting = "থিম",
    themeSystem = "সিস্টেম",
    themeLight = "লাইট",
    themeDark = "ডার্ক",
    accentColorSetting = "অ্যাকসেন্ট রঙ",
    signInWithGoogle = "গুগল দিয়ে সাইন-ইন করুন",
    googleBackupTitle = "গুগল দিয়ে ব্যাকআপ রাখুন",
    googleBackupDesc = "একাধিক ডিভাইসে আপনার হিসাব নিরাপদে সিঙ্ক রাখুন। চাইলে অফলাইনেও ব্যবহার করতে পারেন।",
    dismissLabel = "এখন না",
    syncNow = "এখনই সিঙ্ক করুন",
    signOut = "সাইন-আউট",
    deleteCloudData = "ক্লাউড ব্যাকআপ মুছুন",
    deleteCloudDataConfirm = "এতে ক্লাউডের তথ্য স্থায়ীভাবে মুছে যাবে, তবে আপনার ফোনের স্থানীয় তথ্য অক্ষত থাকবে।",
    categoriesSection = "ক্যাটাগরি",
    addCustomCategory = "নতুন ক্যাটাগরি",
    customCategoryName = "ক্যাটাগরির নাম",
    archivedBadge = "আর্কাইভড",
    exportCsv = "লেনদেন এক্সপোর্ট (CSV)",
    exportJsonBackup = "সম্পূর্ণ ব্যাকআপ (JSON)",
    restoreJsonBackup = "ব্যাকআপ পুনরুদ্ধার (JSON)",
    restoreSuccessMsg = "ব্যাকআপ সফলভাবে পুনরুদ্ধার হয়েছে",
    restoreErrorMsg = "ব্যাকআপ ফাইল পড়া যায়নি",
    clearLocalData = "ফোনের সব তথ্য মুছুন",
    clearLocalDataConfirm = "এতে এই ফোনে সংরক্ষিত সব লেনদেন, বাজেট ও সঞ্চয়ের তথ্য মুছে যাবে।",
    replayOnboarding = "পরিচিতি গাইড দেখুন",
    privacyNoticeTitle = "গোপনীয়তা ও নীতিমালা",
    privacyNoticeBody = "আপনার আর্থিক হিসাব বা নোট কখনোই কোনো বিজ্ঞাপন নেটওয়ার্কে পাঠানো হয় না। ক্লাউড ব্যাকআপ কেবল আপনার নিজস্ব গুগল অ্যাকাউন্টে সংরক্ষিত থাকে।",
    disclaimerFooter = "অর্থ একটি ব্যক্তিগত হিসাব ও পরিকল্পনার অ্যাপ; এটি কোনো ব্যাংক, পেমেন্ট ওয়ালেট বা বিনিয়োগ পরামর্শক নয়।",
    updateAvailableTitle = "নতুন আপডেট এসেছে",
    updateAvailableDesc = "সর্বশেষ APK ডাউনলোড করে ইনস্টল করতে আপডেট বাটনে ট্যাপ করুন।",
    updateNowCta = "আপডেট",
    updateLaterCta = "পরে",
    checkForUpdates = "আপডেট চেক করুন",
    checkingForUpdates = "আপডেট খোঁজা হচ্ছে…",
    upToDateMsg = "আপনি সর্বশেষ সংস্করণ ব্যবহার করছেন",
    updateCheckErrorMsg = "এখন আপডেট চেক করা যাচ্ছে না। ইন্টারনেট সংযোগ পরীক্ষা করুন।",
    updateNotConfiguredMsg = "GitHub Actions দিয়ে বিল্ড করার পর অটো আপডেট চালু হবে।",
    categoryNames = mapOf(
        "cat_food" to "খাবার ও রেস্তোরাঁ",
        "cat_groceries" to "বাজার ও মুদি",
        "cat_transport" to "যাতায়াত ও ভাড়া",
        "cat_rent" to "বাসা ভাড়া",
        "cat_utilities" to "বিদ্যুৎ ও গ্যাস বিল",
        "cat_mobile" to "মোবাইল ও ইন্টারনেট",
        "cat_health" to "স্বাস্থ্য ও ওষুধ",
        "cat_education" to "পড়াশোনা",
        "cat_shopping" to "কেনাকাটা",
        "cat_family" to "পরিবার ও উপহার",
        "cat_other_expense" to "অন্যান্য খরচ",
        "cat_salary" to "বেতন",
        "cat_tuition" to "টিউশনি ও ফ্রিল্যান্স",
        "cat_business" to "ব্যবসা",
        "cat_allowance" to "হাতখরচ",
        "cat_gift_income" to "বোনাস ও উপহার",
        "cat_other_income" to "অন্যান্য আয়"
    )
)

val LocalArthoStrings = staticCompositionLocalOf { EnglishStrings }

fun stringsForLanguage(language: ArthoLanguage): ArthoStrings = when (language) {
    ArthoLanguage.EN -> EnglishStrings
    ArthoLanguage.BN -> BanglaStrings
}

fun resolveCategoryLabel(category: CategoryEntity?, strings: ArthoStrings): String {
    if (category == null) return strings.categoryNames["cat_other_expense"] ?: "Other"
    if (!category.customName.isNullOrBlank()) return category.customName
    val key = category.nameKey ?: category.id
    return strings.categoryNames[key] ?: category.id
}

fun formatMoneyMinor(
    amountMinor: Long,
    currencyMode: CurrencyDisplayMode,
    signedType: TransactionType? = null,
    explicitPlusMinus: Boolean = false
): String {
    val isNegative = amountMinor < 0L
    val absMinor = abs(amountMinor)
    val whole = absMinor / 100L
    val poisha = absMinor % 100L

    val symbols = DecimalFormatSymbols(Locale.US)
    val wholeFormatted = DecimalFormat("#,##0", symbols).format(whole)
    val numberPart = if (poisha == 0L) {
        wholeFormatted
    } else {
        "$wholeFormatted.${String.format(Locale.US, "%02d", poisha)}"
    }

    val prefix = when (currencyMode) {
        CurrencyDisplayMode.SYMBOL -> "৳"
        CurrencyDisplayMode.CODE -> "BDT "
    }

    val sign = when {
        signedType == TransactionType.INCOME -> "+"
        signedType == TransactionType.EXPENSE -> "-"
        isNegative -> "-"
        explicitPlusMinus && amountMinor > 0L -> "+"
        else -> ""
    }

    return "$sign$prefix$numberPart"
}

private val banglaMonths = listOf(
    "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
    "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
)

private val englishMonths = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

fun formatMonthYear(year: Int, monthZeroBased: Int, language: ArthoLanguage): String {
    val safeMonth = monthZeroBased.coerceIn(0, 11)
    return when (language) {
        ArthoLanguage.EN -> "${englishMonths[safeMonth]} $year"
        ArthoLanguage.BN -> "${banglaMonths[safeMonth]} $year"
    }
}

fun formatShortMonth(monthZeroBased: Int, language: ArthoLanguage): String {
    val safeMonth = monthZeroBased.coerceIn(0, 11)
    return when (language) {
        ArthoLanguage.EN -> englishMonths[safeMonth]
        ArthoLanguage.BN -> banglaMonths[safeMonth].take(4)
    }
}

fun formatMonthOption(monthZeroBased: Int, language: ArthoLanguage): String {
    val safeMonth = monthZeroBased.coerceIn(0, 11)
    return when (language) {
        ArthoLanguage.EN -> englishMonths[safeMonth]
        ArthoLanguage.BN -> banglaMonths[safeMonth]
    }
}

fun formatDateHeader(epochMillis: Long, strings: ArthoStrings, language: ArthoLanguage): String {
    val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
    val todayCal = Calendar.getInstance()
    val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }

    return when {
        isSameDay(cal, todayCal) -> strings.today
        isSameDay(cal, yesterdayCal) -> strings.yesterday
        else -> formatFullDate(epochMillis, language)
    }
}

fun formatFullDate(epochMillis: Long, language: ArthoLanguage): String {
    val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val month = cal.get(Calendar.MONTH)
    val year = cal.get(Calendar.YEAR)
    return when (language) {
        ArthoLanguage.EN -> "${englishMonths[month]} $day, $year"
        ArthoLanguage.BN -> "$day ${banglaMonths[month]}, $year"
    }
}

fun formatTimeShort(epochMillis: Long): String {
    val sdf = SimpleDateFormat("h:mm a", Locale.US)
    return sdf.format(Date(epochMillis))
}

private fun isSameDay(a: Calendar, b: Calendar): Boolean =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

fun syncStateLabel(state: SyncBannerState, strings: ArthoStrings): String = when (state) {
    SyncBannerState.LOCAL_ONLY -> strings.syncLocalOnly
    SyncBannerState.WAITING_TO_SYNC -> strings.syncWaiting
    SyncBannerState.SYNCING -> strings.syncSyncing
    SyncBannerState.SYNCED -> strings.syncSynced
    SyncBannerState.NEEDS_ATTENTION -> strings.syncNeedsAttention
}

fun iconForCategoryKey(iconKey: String): ImageVector = when (iconKey) {
    "restaurant" -> Icons.Rounded.Restaurant
    "shopping_basket" -> Icons.Rounded.ShoppingBasket
    "directions_bus" -> Icons.Rounded.DirectionsBus
    "home" -> Icons.Rounded.Home
    "bolt" -> Icons.Rounded.Bolt
    "wifi" -> Icons.Rounded.Wifi
    "medical_services" -> Icons.Rounded.MedicalServices
    "school" -> Icons.Rounded.School
    "shopping_bag" -> Icons.Rounded.ShoppingBag
    "favorite" -> Icons.Rounded.Favorite
    "work" -> Icons.Rounded.Work
    "laptop" -> Icons.Rounded.Laptop
    "storefront" -> Icons.Rounded.Storefront
    "account_balance_wallet" -> Icons.Rounded.AccountBalanceWallet
    "card_giftcard" -> Icons.Rounded.CardGiftcard
    "add_card" -> Icons.Rounded.AddCard
    "savings" -> Icons.Rounded.AccountBalance
    "flight" -> Icons.Rounded.Flight
    "local_cafe" -> Icons.Rounded.LocalCafe
    "local_gas_station" -> Icons.Rounded.LocalGasStation
    "directions_car" -> Icons.Rounded.DirectionsCar
    "smartphone" -> Icons.Rounded.Smartphone
    "fitness_center" -> Icons.Rounded.FitnessCenter
    "volunteer_activism" -> Icons.Rounded.VolunteerActivism
    "child_care" -> Icons.Rounded.ChildCare
    "build" -> Icons.Rounded.Build
    "subscriptions" -> Icons.Rounded.Subscriptions
    "menu_book" -> Icons.AutoMirrored.Rounded.MenuBook
    "checkroom" -> Icons.Rounded.Checkroom
    "pets" -> Icons.Rounded.Pets
    "payments" -> Icons.Rounded.Payments
    "trending_up" -> Icons.AutoMirrored.Rounded.TrendingUp
    else -> Icons.Rounded.Category
}
