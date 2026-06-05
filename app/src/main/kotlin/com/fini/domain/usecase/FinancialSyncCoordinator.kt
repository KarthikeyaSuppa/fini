package com.fini.domain.usecase

import com.fini.data.preferences.AppPreferences
import com.fini.domain.repository.LendRepository
import com.fini.domain.repository.SavingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for the user's effective available balance.
 *
 * effectiveNet = capital − cashLentTotal − savingsPotsTotal
 *
 * Online lends are NOT subtracted here because they are already reflected
 * in the user's bank account as DEBIT transactions (the capital figure
 * the user enters already accounts for them).
 */
@Singleton
class FinancialSyncCoordinator @Inject constructor(
    private val appPreferences: AppPreferences,
    private val lendRepository: LendRepository,
    private val savingsRepository: SavingsRepository,
) {
    val effectiveNet: Flow<Double> = combine(
        appPreferences.capital,
        lendRepository.observeOfflineLentTotal(),
        savingsRepository.observeActiveTotal(),
    ) { capital, cashLent, savingsPots ->
        capital - cashLent - savingsPots
    }
}
