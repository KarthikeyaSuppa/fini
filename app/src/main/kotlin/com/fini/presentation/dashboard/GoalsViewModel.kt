package com.fini.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fini.data.preferences.AppPreferences
import com.fini.domain.model.AnalyticsSummary
import com.fini.domain.model.Goal
import com.fini.domain.usecase.GetAnalyticsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar
import java.util.UUID
import javax.inject.Inject

/** Projected end-of-month spendable balance: current net minus the rest of the month at the current burn rate. */
data class Forecast(val projectedBalance: Double, val daysLeft: Int)

@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val appPreferences: AppPreferences,
    getAnalyticsUseCase: GetAnalyticsUseCase,
) : ViewModel() {

    val goals: StateFlow<List<Goal>> = appPreferences.goals

    val forecast: StateFlow<Forecast> = getAnalyticsUseCase.observeCurrentMonth()
        .map { a -> project(a) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Forecast(0.0, 0))

    private fun project(a: AnalyticsSummary): Forecast {
        val cal = Calendar.getInstance()
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val daysLeft = (daysInMonth - dayOfMonth).coerceAtLeast(0)
        val dailyBurn = a.monthlyBurnRate / 30.0
        return Forecast(
            projectedBalance = a.netBalance - dailyBurn * daysLeft,
            daysLeft = daysLeft,
        )
    }

    fun addGoal(name: String, target: Double, targetDate: Long?) {
        if (name.isBlank() || target <= 0) return
        val goal = Goal(id = UUID.randomUUID().toString(), name = name.trim(), targetAmount = target, targetDate = targetDate)
        appPreferences.setGoals(appPreferences.goals.value + goal)
    }

    fun contribute(id: String, amount: Double) {
        if (amount == 0.0) return
        appPreferences.setGoals(
            appPreferences.goals.value.map {
                if (it.id == id) it.copy(savedAmount = (it.savedAmount + amount).coerceAtLeast(0.0)) else it
            },
        )
    }

    fun deleteGoal(id: String) {
        appPreferences.setGoals(appPreferences.goals.value.filterNot { it.id == id })
    }
}
