package com.fini.presentation.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fini.domain.model.Budget
import com.fini.domain.model.BudgetStatus
import com.fini.domain.model.Category
import com.fini.domain.repository.BudgetRepository
import com.fini.domain.repository.CategoryRepository
import com.fini.domain.usecase.GetAnalyticsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class BudgetViewModel @Inject constructor(
    private val budgetRepo: BudgetRepository,
    categoryRepo: CategoryRepository,
    analyticsUseCase: GetAnalyticsUseCase,
) : ViewModel() {

    val budgetStatuses: StateFlow<List<BudgetStatus>> = analyticsUseCase
        .observeCurrentMonth()
        .map { it.budgetStatuses }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<Category>> = categoryRepo.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setBudget(categoryId: String, limitAmount: Double) {
        viewModelScope.launch {
            val cal = Calendar.getInstance()
            val month = cal.get(Calendar.MONTH) + 1
            val year = cal.get(Calendar.YEAR)
            budgetRepo.add(
                Budget(
                    id = "budget_${categoryId}_${month}_${year}",
                    month = month,
                    year = year,
                    categoryId = categoryId,
                    limitAmount = limitAmount,
                )
            )
        }
    }

    fun deleteBudget(status: BudgetStatus) {
        viewModelScope.launch { budgetRepo.delete(status.budget) }
    }
}
