package app.zelton.core.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import app.zelton.core.io.ExportStore
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class CacheCleanupWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val exportStore: ExportStore
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val cutoff = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
        exportStore.exportsDir.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoff) file.delete()
        }
        return Result.success()
    }
}
