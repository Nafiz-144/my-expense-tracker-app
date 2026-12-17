package com.nafiz.expensetracker.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.nafiz.expensetracker.core.database.AppDatabase
import com.nafiz.expensetracker.core.database.CategoryDao
import com.nafiz.expensetracker.core.database.DatabaseSeeder
import com.nafiz.expensetracker.core.database.MonthlyBudgetDao
import com.nafiz.expensetracker.core.database.TransactionDao
import com.nafiz.expensetracker.data.repository.BackupRepositoryImpl
import com.nafiz.expensetracker.data.repository.BudgetRepositoryImpl
import com.nafiz.expensetracker.data.repository.CategoryRepositoryImpl
import com.nafiz.expensetracker.data.repository.TransactionRepositoryImpl
import com.nafiz.expensetracker.domain.repository.BackupRepository
import com.nafiz.expensetracker.domain.repository.BudgetRepository
import com.nafiz.expensetracker.domain.repository.CategoryRepository
import com.nafiz.expensetracker.domain.repository.TransactionRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context,
        categoryDaoProvider: Provider<CategoryDao>
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "my_expense_tracker.db"
        )
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        DatabaseSeeder.seedDefaultCategories(categoryDaoProvider.get())
                    }
                }

                override fun onOpen(db: SupportSQLiteDatabase) {
                    super.onOpen(db)
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        val dao = categoryDaoProvider.get()
                        if (dao.getAllSync().isEmpty()) {
                            DatabaseSeeder.seedDefaultCategories(dao)
                        }
                    }
                }
            })
            .build()
    }

    @Provides
    fun provideCategoryDao(db: AppDatabase): CategoryDao = db.categoryDao()

    @Provides
    fun provideTransactionDao(db: AppDatabase): TransactionDao = db.transactionDao()

    @Provides
    fun provideMonthlyBudgetDao(db: AppDatabase): MonthlyBudgetDao = db.monthlyBudgetDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindCategoryRepository(impl: CategoryRepositoryImpl): CategoryRepository

    @Binds
    @Singleton
    abstract fun bindTransactionRepository(impl: TransactionRepositoryImpl): TransactionRepository

    @Binds
    @Singleton
    abstract fun bindBudgetRepository(impl: BudgetRepositoryImpl): BudgetRepository

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository
}
