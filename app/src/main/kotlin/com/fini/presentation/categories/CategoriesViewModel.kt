package com.fini.presentation.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fini.domain.model.Category
import com.fini.domain.model.NeedType
import com.fini.domain.repository.CategoryRepository
import com.fini.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val categoryRepo: CategoryRepository,
    transactionRepo: TransactionRepository,
) : ViewModel() {

    val categories: StateFlow<List<Category>> = categoryRepo.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val usedCategoryIds: StateFlow<Set<String>> = transactionRepo.observeAll()
        .map { txns -> txns.map { it.category }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun add(name: String, icon: String, colorHex: String, needType: NeedType, budget: Double?) {
        viewModelScope.launch {
            val id = name.lowercase().replace(Regex("[^a-z0-9]"), "_") +
                    "_" + UUID.randomUUID().toString().take(6)
            categoryRepo.add(
                Category(
                    id = id,
                    name = name.trim(),
                    icon = icon,
                    colorHex = colorHex,
                    monthlyBudget = budget?.takeIf { it > 0 },
                    needType = needType,
                )
            )
        }
    }

    fun update(category: Category) {
        viewModelScope.launch { categoryRepo.update(category) }
    }

    fun delete(category: Category) {
        viewModelScope.launch { categoryRepo.delete(category) }
    }
}
