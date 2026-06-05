package com.fini.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fini.domain.model.Category
import com.fini.domain.model.Transaction
import com.fini.domain.model.TransactionType
import com.fini.domain.repository.CategoryRepository
import com.fini.domain.repository.TransactionRepository
import com.fini.domain.usecase.GetIncompleteTransactionsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class HistoryFilter { All, Debits, Credits, Unverified }

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val transactionRepo: TransactionRepository,
    private val categoryRepo: CategoryRepository,
    getIncompleteTransactionsUseCase: GetIncompleteTransactionsUseCase,
) : ViewModel() {

    val incompleteTransactions: StateFlow<List<Transaction>> = getIncompleteTransactionsUseCase
        .observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _filter = MutableStateFlow(HistoryFilter.All)
    val filter: StateFlow<HistoryFilter> = _filter

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    val categoryMap: StateFlow<Map<String, Category>> = categoryRepo.observeAll()
        .map { list -> list.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _undoBuffer = MutableStateFlow<Transaction?>(null)
    val undoBuffer: StateFlow<Transaction?> = _undoBuffer
    private var undoClearJob: Job? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    val transactions: StateFlow<List<Transaction>> = combine(_filter, _searchQuery) { f, q ->
        Pair(f, q)
    }.flatMapLatest { (f, q) ->
        if (q.isNotBlank()) {
            transactionRepo.search(q)
        } else {
            transactionRepo.observeAll()
        }.map { list ->
            when (f) {
                HistoryFilter.All -> list
                HistoryFilter.Debits -> list.filter { it.type == TransactionType.DEBIT }
                HistoryFilter.Credits -> list.filter { it.type == TransactionType.CREDIT }
                HistoryFilter.Unverified -> list.filter { !it.isVerified }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setFilter(f: HistoryFilter) { _filter.value = f }
    fun setSearchQuery(q: String) { _searchQuery.value = q }

    fun updateCategory(transaction: Transaction, category: String) {
        viewModelScope.launch {
            transactionRepo.update(transaction.copy(category = category, isVerified = true))
        }
    }

    fun deleteWithUndo(txn: Transaction) {
        undoClearJob?.cancel()
        viewModelScope.launch { transactionRepo.delete(txn.id) }
        _undoBuffer.value = txn
        undoClearJob = viewModelScope.launch {
            delay(4500)
            _undoBuffer.value = null
        }
    }

    fun undoDelete() {
        undoClearJob?.cancel()
        undoClearJob = null
        _undoBuffer.value?.let { txn ->
            viewModelScope.launch { transactionRepo.add(txn) }
            _undoBuffer.value = null
        }
    }

    fun delete(id: String) {
        viewModelScope.launch { transactionRepo.delete(id) }
    }
}
