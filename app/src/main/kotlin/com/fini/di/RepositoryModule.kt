package com.fini.di

import com.fini.data.repository.BudgetRepositoryImpl
import com.fini.data.repository.CategoryRepositoryImpl
import com.fini.data.repository.ChatSessionRepositoryImpl
import com.fini.data.repository.LendRepositoryImpl
import com.fini.data.repository.PasswordRepositoryImpl
import com.fini.data.repository.SavingsRepositoryImpl
import com.fini.data.repository.TransactionRepositoryImpl
import com.fini.data.repository.UserSubscriptionRepositoryImpl
import com.fini.domain.repository.BudgetRepository
import com.fini.domain.repository.CategoryRepository
import com.fini.domain.repository.ChatSessionRepository
import com.fini.domain.repository.LendRepository
import com.fini.domain.repository.PasswordRepository
import com.fini.domain.repository.SavingsRepository
import com.fini.domain.repository.TransactionRepository
import com.fini.domain.repository.UserSubscriptionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds @Singleton
    abstract fun bindTransactionRepository(impl: TransactionRepositoryImpl): TransactionRepository

    @Binds @Singleton
    abstract fun bindCategoryRepository(impl: CategoryRepositoryImpl): CategoryRepository

    @Binds @Singleton
    abstract fun bindBudgetRepository(impl: BudgetRepositoryImpl): BudgetRepository

    @Binds @Singleton
    abstract fun bindChatSessionRepository(impl: ChatSessionRepositoryImpl): ChatSessionRepository

    @Binds @Singleton
    abstract fun bindPasswordRepository(impl: PasswordRepositoryImpl): PasswordRepository

    @Binds @Singleton
    abstract fun bindLendRepository(impl: LendRepositoryImpl): LendRepository

    @Binds @Singleton
    abstract fun bindSavingsRepository(impl: SavingsRepositoryImpl): SavingsRepository

    @Binds @Singleton
    abstract fun bindUserSubscriptionRepository(impl: UserSubscriptionRepositoryImpl): UserSubscriptionRepository
}
