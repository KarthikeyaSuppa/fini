package com.fini.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.fini.domain.repository.LendRepository
import com.fini.domain.usecase.GetAnalyticsUseCase
import com.fini.domain.usecase.ProcessSmsUseCase
import com.fini.notification.FiniNotificationManager
import kotlinx.coroutines.flow.first
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SmsProcessingWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted params: WorkerParameters,
    private val processSmsUseCase: ProcessSmsUseCase,
    private val analyticsUseCase: GetAnalyticsUseCase,
    private val lendRepository: LendRepository,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val result = processSmsUseCase.execute()
            if (result.ambiguousCount > 0) {
                FiniNotificationManager.notifyClarificationNeeded(
                    appContext,
                    result.transactions.filter { !it.isVerified }
                )
            }
            // Notify for large historical imports (>100 SMS scanned)
            if (result.smsScanned > 100) {
                FiniNotificationManager.notifyLargeImport(appContext, result.smsScanned)
            }
            // Check budget overruns after new transactions arrive
            val analytics = analyticsUseCase.observeCurrentMonth().first()
            if (analytics.budgetStatuses.isNotEmpty()) {
                FiniNotificationManager.notifyBudgetAlerts(appContext, analytics.budgetStatuses)
            }
            // Check for lends that have passed their reminder date
            val now = System.currentTimeMillis()
            val overdueLends = lendRepository.observeActive().first()
                .filter { !it.isRepaid && it.reminderDate != null && it.reminderDate <= now }
            if (overdueLends.isNotEmpty()) {
                FiniNotificationManager.notifyLendDue(appContext, overdueLends)
            }
            Result.success()
        } catch (e: SecurityException) {
            // READ_SMS permission revoked — don't retry
            Result.failure()
        } catch (e: Exception) {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "fini_sms_processing"
    }
}
