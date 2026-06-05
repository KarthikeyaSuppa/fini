package com.fini.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fini.data.preferences.AppPreferences
import com.fini.domain.model.SavingsPot
import com.fini.domain.model.SavingsPotStatus
import com.fini.domain.repository.SavingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class SavingsViewModel @Inject constructor(
    private val savingsRepo: SavingsRepository,
    private val appPreferences: AppPreferences,
) : ViewModel() {

    val pots: StateFlow<List<SavingsPot>> = savingsRepo.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeTotal: StateFlow<Double> = savingsRepo.observeActiveTotal()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    fun addPot(name: String, amount: Double, note: String) {
        if (name.isBlank() || amount <= 0) return
        viewModelScope.launch {
            savingsRepo.add(
                SavingsPot(
                    id = UUID.randomUUID().toString(),
                    name = name.trim(),
                    amount = amount,
                    note = note.trim(),
                )
            )
            // Deduct from capital — pot money is "locked away"
            appPreferences.setCapital(appPreferences.capital.value - amount)
        }
    }

    fun releasePot(pot: SavingsPot) {
        viewModelScope.launch {
            savingsRepo.setStatus(pot.id, SavingsPotStatus.RELEASED, System.currentTimeMillis())
            // Return amount back to capital
            appPreferences.setCapital(appPreferences.capital.value + pot.amount)
        }
    }

    fun markSpent(pot: SavingsPot) {
        viewModelScope.launch {
            savingsRepo.setStatus(pot.id, SavingsPotStatus.SPENT, System.currentTimeMillis())
            // Amount is consumed — does not return to capital
        }
    }

    fun deletePot(id: String) {
        viewModelScope.launch {
            val pot = pots.value.find { it.id == id } ?: return@launch
            if (pot.status == SavingsPotStatus.ACTIVE) {
                // Restore to capital before deleting
                appPreferences.setCapital(appPreferences.capital.value + pot.amount)
            }
            savingsRepo.delete(id)
        }
    }
}
