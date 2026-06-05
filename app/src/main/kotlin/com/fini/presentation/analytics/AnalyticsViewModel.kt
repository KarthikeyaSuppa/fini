package com.fini.presentation.analytics

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fini.data.export.CsvExporter
import com.fini.data.export.PdfExporter
import com.fini.domain.model.AnalyticsSummary
import com.fini.domain.model.LendRecord
import com.fini.domain.model.Subscription
import com.fini.domain.model.Transaction
import com.fini.domain.model.TransactionType
import com.fini.domain.repository.LendRepository
import com.fini.domain.repository.TransactionRepository
import com.fini.domain.usecase.DetectSubscriptionsUseCase
import com.fini.domain.usecase.GetAnalyticsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

enum class DateFilter(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    LAST_3M("3 Months"),
    LAST_6M("6 Months"),
    THIS_YEAR("This Year"),
}

fun DateFilter.range(): Pair<Long, Long> = when (this) {
    DateFilter.TODAY -> {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = start + 86_400_000L
        start to end
    }
    DateFilter.THIS_WEEK -> {
        val start = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            add(Calendar.WEEK_OF_YEAR, 1)
        }.timeInMillis
        start to end
    }
    DateFilter.THIS_MONTH -> {
        val start = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, 1)
        }.timeInMillis
        start to end
    }
    DateFilter.LAST_3M -> {
        val start = Calendar.getInstance().apply {
            add(Calendar.MONTH, -3)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            add(Calendar.MONTH, 1)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        start to end
    }
    DateFilter.LAST_6M -> {
        val start = Calendar.getInstance().apply {
            add(Calendar.MONTH, -6)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            add(Calendar.MONTH, 1)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        start to end
    }
    DateFilter.THIS_YEAR -> {
        val start = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance().apply {
            add(Calendar.YEAR, 1)
            set(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        start to end
    }
}

sealed class ExportState {
    object Idle : ExportState()
    object Exporting : ExportState()
    data class Done(val uri: Uri) : ExportState()
    data class Error(val message: String) : ExportState()
}

// Investment platform categories for color-coding
enum class InvestmentPlatform(val label: String, val keywords: List<String>) {
    GROWW("Groww", listOf("groww")),
    ZERODHA("Zerodha", listOf("zerodha", "kite", "coin")),
    MF("Mutual Fund", listOf("mf", "mutual", "sip", "fund", "cams", "nsdl", "bse star")),
    STOCKS("Stocks", listOf("nse", "bse", "share", "equity", "stock", "demat", "ipo")),
    FD("Fixed Deposit", listOf("fd", "fixed deposit", "deposit")),
    OTHER("Other", emptyList()),
}

fun classifyInvestmentPlatform(tx: Transaction): InvestmentPlatform {
    val text = "${tx.merchant} ${tx.description}".lowercase()
    return InvestmentPlatform.values().firstOrNull { platform ->
        platform.keywords.any { kw -> text.contains(kw) }
    } ?: InvestmentPlatform.OTHER
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val analyticsUseCase: GetAnalyticsUseCase,
    detectSubscriptionsUseCase: DetectSubscriptionsUseCase,
    private val transactionRepo: TransactionRepository,
    private val lendRepository: LendRepository,
    private val pdfExporter: PdfExporter,
    private val csvExporter: CsvExporter,
    private val userSubscriptionRepo: com.fini.domain.repository.UserSubscriptionRepository,
) : ViewModel() {

    private val _dateFilter = MutableStateFlow(DateFilter.THIS_MONTH)
    val dateFilter: StateFlow<DateFilter> = _dateFilter

    fun setDateFilter(f: DateFilter) { _dateFilter.value = f }

    // Reactive analytics summary — rebuilds on filter change
    val analytics: StateFlow<AnalyticsSummary> = _dateFilter
        .flatMapLatest { filter ->
            val (start, end) = filter.range()
            analyticsUseCase.observeForRange(start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSummary.Empty)

    // All transactions in the selected range
    val filteredTransactions: StateFlow<List<Transaction>> = _dateFilter
        .flatMapLatest { filter ->
            val (start, end) = filter.range()
            transactionRepo.observeByDateRange(start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Income tab: CREDIT transactions
    val incomeTransactions: StateFlow<List<Transaction>> = filteredTransactions
        .map { it.filter { tx -> tx.type == TransactionType.CREDIT } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Expenses tab: DEBIT transactions
    val expenseTransactions: StateFlow<List<Transaction>> = filteredTransactions
        .map { it.filter { tx -> tx.type == TransactionType.DEBIT } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Top merchants by spend (expenses tab)
    val topMerchants: StateFlow<List<Pair<String, Double>>> = expenseTransactions
        .map { txns ->
            txns.groupBy { it.merchant }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
                .entries
                .sortedByDescending { it.value }
                .take(8)
                .map { it.key to it.value }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Investments tab: investment category debits
    val investmentTransactions: StateFlow<List<Transaction>> = filteredTransactions
        .map { it.filter { tx -> tx.category == "investment" && tx.type == TransactionType.DEBIT } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Investment grouped by platform
    val investmentByPlatform: StateFlow<Map<InvestmentPlatform, Double>> = investmentTransactions
        .map { txns ->
            txns.groupBy { classifyInvestmentPlatform(it) }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // 3-month trend (always fixed — used on Overview tab)
    val last3MonthsSpend: StateFlow<List<Pair<String, Double>>> = transactionRepo
        .observeAll()
        .map { all -> computeLast3Months(all) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subscriptions: StateFlow<List<Subscription>> = detectSubscriptionsUseCase
        .observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // User-managed subscriptions
    val userSubscriptions: StateFlow<List<com.fini.domain.model.UserSubscription>> =
        userSubscriptionRepo.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addUserSubscription(sub: com.fini.domain.model.UserSubscription) =
        viewModelScope.launch { userSubscriptionRepo.add(sub) }
    fun deleteUserSubscription(id: String) =
        viewModelScope.launch { userSubscriptionRepo.delete(id) }

    // Lend tracking
    val activeLends: StateFlow<List<LendRecord>> = lendRepository.observeActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val repaidLends: StateFlow<List<LendRecord>> = lendRepository.observeRepaid()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState

    fun addLend(record: LendRecord) = viewModelScope.launch { lendRepository.insert(record) }
    fun updateLend(record: LendRecord) = viewModelScope.launch { lendRepository.update(record) }
    fun deleteLend(id: String) = viewModelScope.launch { lendRepository.deleteById(id) }
    fun markLendRepaid(id: String, amount: Double) = viewModelScope.launch { lendRepository.markRepaid(id, amount) }
    fun markLendRepaidOnline(id: String, repaidTxnId: String, amount: Double) =
        viewModelScope.launch { lendRepository.markRepaidOnline(id, repaidTxnId, amount) }
    fun linkLendTransaction(lendId: String, txnId: String) =
        viewModelScope.launch { lendRepository.linkTransaction(lendId, txnId) }

    private fun computeLast3Months(all: List<Transaction>): List<Pair<String, Double>> {
        val monthNames = arrayOf("Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec")
        return (2 downTo 0).map { offset ->
            val ref = Calendar.getInstance()
            ref.add(Calendar.MONTH, -offset)
            val label = monthNames[ref.get(Calendar.MONTH)]
            ref.set(Calendar.DAY_OF_MONTH, 1)
            ref.set(Calendar.HOUR_OF_DAY, 0); ref.set(Calendar.MINUTE, 0)
            ref.set(Calendar.SECOND, 0); ref.set(Calendar.MILLISECOND, 0)
            val startMs = ref.timeInMillis
            ref.add(Calendar.MONTH, 1)
            val endMs = ref.timeInMillis
            val total = all
                .filter { it.date in startMs until endMs && it.type == TransactionType.DEBIT }
                .sumOf { it.amount }
            label to total
        }
    }

    fun exportPdf(context: Context) {
        viewModelScope.launch {
            _exportState.value = ExportState.Exporting
            try {
                val uri = pdfExporter.export(context, analytics.value, subscriptions.value)
                _exportState.value = ExportState.Done(uri)
            } catch (e: Exception) {
                _exportState.value = ExportState.Error(e.message ?: "Export failed")
            }
        }
    }

    fun shareReport(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Report"))
    }

    fun resetExportState() { _exportState.value = ExportState.Idle }

    fun exportCsv(context: Context) {
        viewModelScope.launch {
            try {
                val all = transactionRepo.observeAll().first()
                val uri = csvExporter.export(context, all)
                csvExporter.share(context, uri)
            } catch (e: Exception) {
                // non-critical
            }
        }
    }
}
