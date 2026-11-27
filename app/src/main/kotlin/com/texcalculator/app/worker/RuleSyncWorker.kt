package com.texcalculator.app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.texcalculator.app.data.repository.TaxRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class RuleSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val taxRepository: TaxRepository
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        taxRepository.ensureBundledRulesSeeded()
        taxRepository.syncRemoteRules()
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "tex_rule_sync_worker"
    }
}
