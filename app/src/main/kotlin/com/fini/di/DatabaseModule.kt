package com.fini.di

import android.content.Context
import com.fini.data.db.DatabasePassphraseManager
import com.fini.data.db.FiniDatabase
import com.fini.data.db.dao.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.runBlocking
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FiniDatabase {
        val passphraseManager = DatabasePassphraseManager(context)
        val passphrase = runBlocking { passphraseManager.getOrCreatePassphrase() }
        return FiniDatabase.build(context, passphrase)
    }

    @Provides fun provideTransactionDao(db: FiniDatabase): TransactionDao = db.transactionDao()
    @Provides fun provideCategoryDao(db: FiniDatabase): CategoryDao = db.categoryDao()
    @Provides fun provideBudgetDao(db: FiniDatabase): BudgetDao = db.budgetDao()
    @Provides fun provideSmsLogDao(db: FiniDatabase): SmsLogDao = db.smsLogDao()
    @Provides fun provideChatSessionDao(db: FiniDatabase): ChatSessionDao = db.chatSessionDao()
    @Provides fun provideChatMessageDao(db: FiniDatabase): ChatMessageDao = db.chatMessageDao()
    @Provides fun providePasswordDao(db: FiniDatabase): PasswordDao = db.passwordDao()
    @Provides fun provideLendDao(db: FiniDatabase): LendDao = db.lendDao()
    @Provides fun provideSavingsPotDao(db: FiniDatabase): SavingsPotDao = db.savingsPotDao()
    @Provides fun provideUserSubscriptionDao(db: FiniDatabase): UserSubscriptionDao = db.userSubscriptionDao()
}
