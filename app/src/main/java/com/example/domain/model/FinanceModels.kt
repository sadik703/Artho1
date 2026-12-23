package com.example.domain.model

enum class TransactionType {
    EXPENSE,
    INCOME;

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class RecordSyncStatus {
    LOCAL_ONLY,
    PENDING,
    SYNCED,
    ERROR;

    companion object {
        fun fromRaw(raw: String?): RecordSyncStatus =
            entries.firstOrNull { it.name == raw } ?: LOCAL_ONLY
    }
}

enum class SyncEntityType {
    TRANSACTION,
    CATEGORY,
    BUDGET,
    GOAL,
    CONTRIBUTION;

    companion object {
        fun fromRaw(raw: String?): SyncEntityType? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class SyncOperation {
    UPSERT,
    DELETE;

    companion object {
        fun fromRaw(raw: String?): SyncOperation =
            entries.firstOrNull { it.name == raw } ?: UPSERT
    }
}

enum class SyncBannerState {
    LOCAL_ONLY,
    WAITING_TO_SYNC,
    SYNCING,
    SYNCED,
    NEEDS_ATTENTION
}

enum class ArthoLanguage(val code: String) {
    EN("en"),
    BN("bn");

    companion object {
        fun fromCode(code: String?): ArthoLanguage =
            entries.firstOrNull { it.code == code } ?: EN
    }
}

enum class CurrencyDisplayMode(val code: String) {
    SYMBOL("symbol"),
    CODE("code");

    companion object {
        fun fromCode(code: String?): CurrencyDisplayMode =
            entries.firstOrNull { it.code == code } ?: SYMBOL
    }
}

enum class ThemePreference(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromCode(code: String?): ThemePreference =
            entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

enum class AccentPalette(val code: String) {
    EMERALD("emerald"),
    OCEAN("ocean"),
    INDIGO("indigo"),
    TERRACOTTA("terracotta"),
    SLATE("slate");

    companion object {
        fun fromCode(code: String?): AccentPalette =
            entries.firstOrNull { it.code == code } ?: EMERALD
    }
}
