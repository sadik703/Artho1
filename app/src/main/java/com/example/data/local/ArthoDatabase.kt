package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        BudgetEntity::class,
        SavingsGoalEntity::class,
        GoalContributionEntity::class,
        SyncQueueEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ArthoDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun goalContributionDao(): GoalContributionDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        @Volatile
        private var INSTANCE: ArthoDatabase? = null

        fun getInstance(context: Context): ArthoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ArthoDatabase::class.java,
                    "artho_ledger.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

object DefaultCategories {
    fun list(): List<CategoryEntity> = listOf(
        // Expense categories tailored for Bangladesh everyday life
        CategoryEntity(
            id = "cat_food",
            nameKey = "cat_food",
            type = "EXPENSE",
            iconKey = "restaurant",
            colorHex = 0xFFD97706L,
            isDefault = true
        ),
        CategoryEntity(
            id = "cat_groceries",
            nameKey = "cat_groceries",
            type = "EXPENSE",
            iconKey = "shopping_basket",
            colorHex = 0xFF15803DL,
            isDefault = true
        ),
        CategoryEntity(
            id = "cat_transport",
            nameKey = "cat_transport",
            type = "EXPENSE",
            iconKey = "directions_bus",
            colorHex = 0xFF0369A1L,
            isDefault = true
        ),
        CategoryEntity(
            id = "cat_rent",
            nameKey = "cat_rent",
            type = "EXPENSE",
            iconKey = "home",
            colorHex = 0xFF6D28D9L,
            isDefault = true
        ),
        CategoryEntity(
            id = "cat_utilities",
            nameKey = "cat_utilities",
            type = "EXPENSE",
            iconKey = "bolt",
            colorHex = 0xFFB45309L,
            isDefault = true
        ),
        CategoryEntity(
            id = "cat_mobile",
            nameKey = "cat_mobile",
            type = "EXPENSE",
            iconKey = "wifi",
            colorHex = 0xFF0F766EL,
            isDefault = true
        ),
        CategoryEntity(
            id = "cat_health",
            nameKey = "cat_health",
            type = "EXPENSE",
            iconKey = "medical_services",
            colorHex = 0xFFBE123CL,
            isDefault = true
        ),
        CategoryEntity(
            id = "cat_education",
            nameKey = "cat_education",
            type = "EXPENSE",
            iconKey = "school",
            colorHex = 0xFF1D4ED8L,
            isDefault = true
        ),
        CategoryEntity(
            id = "cat_shopping",
            nameKey = "cat_shopping",
            type = "EXPENSE",
            iconKey = "shopping_bag",
            colorHex = 0xFFA21CAFL,
            isDefault = true
        ),
        CategoryEntity(
            id = "cat_family",
            nameKey = "cat_family",
            type = "EXPENSE",
            iconKey = "favorite",
            colorHex = 0xFFE11D48L,
            isDefault = true
        ),
        CategoryEntity(
            id = "cat_other_expense",
            nameKey = "cat_other_expense",
            type = "EXPENSE",
            iconKey = "category",
            colorHex = 0xFF475569L,
            isDefault = true
        ),
        // Income categories
        CategoryEntity(
            id = "cat_salary",
            nameKey = "cat_salary",
            type = "INCOME",
            iconKey = "work",
            colorHex = 0xFF123D30L,
            isDefault = true
        ),
        CategoryEntity(
            id = "cat_tuition",
            nameKey = "cat_tuition",
            type = "INCOME",
            iconKey = "laptop",
            colorHex = 0xFF047857L,
            isDefault = true
        ),
        CategoryEntity(
            id = "cat_business",
            nameKey = "cat_business",
            type = "INCOME",
            iconKey = "storefront",
            colorHex = 0xFF0E7490L,
            isDefault = true
        ),
        CategoryEntity(
            id = "cat_allowance",
            nameKey = "cat_allowance",
            type = "INCOME",
            iconKey = "account_balance_wallet",
            colorHex = 0xFF65A30DL,
            isDefault = true
        ),
        CategoryEntity(
            id = "cat_gift_income",
            nameKey = "cat_gift_income",
            type = "INCOME",
            iconKey = "card_giftcard",
            colorHex = 0xFFD97706L,
            isDefault = true
        ),
        CategoryEntity(
            id = "cat_other_income",
            nameKey = "cat_other_income",
            type = "INCOME",
            iconKey = "add_card",
            colorHex = 0xFF334155L,
            isDefault = true
        )
    )
}
