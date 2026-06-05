package com.fini.di

import android.content.Context
import com.fini.data.llm.LlamaEngine
import com.fini.data.llm.ModelDownloader
import com.fini.data.preferences.AppPreferences
import com.fini.data.preferences.SecurePreferences
import com.fini.data.preferences.VaultPreferences
import com.fini.data.sms.SmsReader
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideSecurePreferences(@ApplicationContext context: Context): SecurePreferences =
        SecurePreferences(context)

    @Provides
    @Singleton
    fun provideSmsReader(@ApplicationContext context: Context): SmsReader =
        SmsReader(context)

    @Provides
    @Singleton
    fun provideLlamaEngine(
        @ApplicationContext context: Context,
        appPreferences: AppPreferences,
    ): LlamaEngine = LlamaEngine(context, appPreferences)

    @Provides
    @Singleton
    fun provideModelDownloader(
        @ApplicationContext context: Context,
        appPreferences: AppPreferences,
    ): ModelDownloader = ModelDownloader(context, appPreferences)

    @Provides
    @Singleton
    fun provideVaultPreferences(@ApplicationContext context: Context): VaultPreferences =
        VaultPreferences(context)

}
