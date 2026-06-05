package com.fini.presentation.manual

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fini.domain.model.Category
import com.fini.domain.model.Transaction
import com.fini.domain.model.TransactionSource
import com.fini.domain.model.TransactionType
import com.fini.domain.repository.CategoryRepository
import com.fini.domain.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ManualEntryViewModel @Inject constructor(
    private val transactionRepo: TransactionRepository,
    categoryRepo: CategoryRepository,
) : ViewModel() {

    val categories: StateFlow<List<Category>> = categoryRepo.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun save(
        amount: Double,
        type: TransactionType,
        categoryId: String,
        merchant: String,
        description: String,
        dateMs: Long,
        color: Int? = null,
    ) {
        viewModelScope.launch {
            transactionRepo.add(
                Transaction(
                    id = UUID.randomUUID().toString(),
                    amount = amount,
                    type = type,
                    category = categoryId,
                    merchant = merchant,
                    description = description,
                    date = dateMs,
                    source = TransactionSource.MANUAL,
                    isVerified = true,
                    color = color,
                )
            )
        }
    }
}
