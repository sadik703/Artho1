package com.example.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.localization.ArthoStrings
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.resolveCategoryLabel
import com.example.domain.BudgetPeriod
import com.example.domain.FinanceCalculator
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.CurrencyDisplayMode
import com.example.presentation.BudgetUiItem
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

object BudgetAlertNotifier {
    const val CHANNEL_ID = "artho_budget_alerts"
    const val EXTRA_OPEN_TAB = "extra_open_tab"
    const val TAB_BUDGETS = "BUDGETS"

    fun hasNotificationPermission(context: Context): Boolean {
        val runtimeOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeOk && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun ensureChannel(context: Context, strings: ArthoStrings) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                strings.budgetAlertsTitle,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = strings.budgetAlertsSubtitle
            }
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Evaluates current budgets against already-notified keys, fires at most one
     * gentle notification per budget period threshold crossing, and returns the
     * updated notified key set so it stays persisted in DataStore.
     */
    fun evaluateAndNotify(
        context: Context,
        budgets: List<BudgetUiItem>,
        alreadyNotifiedKeys: Set<String>,
        currencyMode: CurrencyDisplayMode,
        language: ArthoLanguage,
        strings: ArthoStrings
    ): Set<String> {
        if (!hasNotificationPermission(context) || budgets.isEmpty()) {
            return alreadyNotifiedKeys
        }

        ensureChannel(context, strings)
        val isBn = language == ArthoLanguage.BN
        val updatedKeys = alreadyNotifiedKeys.toMutableSet()
        val nowCal = Calendar.getInstance()
        val currentYearMonth = FinanceCalculator.toYearMonthKey(
            nowCal.get(Calendar.YEAR),
            nowCal.get(Calendar.MONTH)
        )
        val weekBucket = currentWeekBucketKey()

        for (budget in budgets) {
            // Avoid firing notifications while browsing past or future months
            if (budget.period == BudgetPeriod.MONTHLY && budget.entity.yearMonth != currentYearMonth) {
                continue
            }
            val periodBucket = if (budget.period == BudgetPeriod.WEEKLY) {
                weekBucket
            } else {
                budget.entity.yearMonth
            }
            val warningKey = "${budget.entity.id}__${periodBucket}__warning"
            val overKey = "${budget.entity.id}__${periodBucket}__over"
            val comp = budget.computation

            val label = when {
                budget.category != null -> {
                    val catName = resolveCategoryLabel(budget.category, strings)
                    val tag = if (budget.period == BudgetPeriod.WEEKLY) {
                        if (isBn) "সাপ্তাহিক" else "Weekly"
                    } else {
                        if (isBn) "মাসিক" else "Monthly"
                    }
                    "$catName ($tag)"
                }
                budget.period == BudgetPeriod.WEEKLY -> if (isBn) "সাপ্তাহিক বাজেট" else "Weekly budget"
                else -> if (isBn) "মাসিক বাজেট" else "Monthly budget"
            }

            when {
                comp.isOverBudget -> {
                    if (overKey !in updatedKeys) {
                        val overBy = formatMoneyMinor(abs(comp.remainingMinor), currencyMode)
                        val used = formatMoneyMinor(comp.usedMinor, currencyMode)
                        val limit = formatMoneyMinor(comp.limitMinor, currencyMode)
                        val title = if (isBn) {
                            "$label অতিক্রান্ত"
                        } else {
                            "$label exceeded"
                        }
                        val body = if (isBn) {
                            "$overBy বেশি খরচ হয়েছে ($used / $limit)।"
                        } else {
                            "Over by $overBy ($used of $limit)."
                        }
                        postNotification(
                            context = context,
                            notificationId = budget.entity.id.hashCode(),
                            title = title,
                            body = body
                        )
                        updatedKeys.add(warningKey)
                        updatedKeys.add(overKey)
                    }
                }
                comp.isWarning -> {
                    // User dropped back under 100%, allow a future over-budget alert again
                    updatedKeys.remove(overKey)
                    if (warningKey !in updatedKeys) {
                        val left = formatMoneyMinor(comp.remainingMinor.coerceAtLeast(0L), currencyMode)
                        val limit = formatMoneyMinor(comp.limitMinor, currencyMode)
                        val title = if (isBn) {
                            "$label ${comp.rawPercentage}% ব্যবহৃত"
                        } else {
                            "$label at ${comp.rawPercentage}%"
                        }
                        val body = if (isBn) {
                            "$limit সীমার মধ্যে আর $left বাকি আছে।"
                        } else {
                            "$left remaining before your $limit limit."
                        }
                        postNotification(
                            context = context,
                            notificationId = budget.entity.id.hashCode(),
                            title = title,
                            body = body
                        )
                        updatedKeys.add(warningKey)
                    }
                }
                else -> {
                    // Spending dropped back below warning threshold — re-arm alerts for this period
                    updatedKeys.remove(warningKey)
                    updatedKeys.remove(overKey)
                }
            }
        }

        return updatedKeys
    }

    private fun currentWeekBucketKey(): String {
        val (weekStartMillis, _) = FinanceCalculator.weekBounds(System.currentTimeMillis())
        val cal = Calendar.getInstance().apply { timeInMillis = weekStartMillis }
        return String.format(
            Locale.US,
            "w_%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun postNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_BUDGETS)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_budget_alert)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
