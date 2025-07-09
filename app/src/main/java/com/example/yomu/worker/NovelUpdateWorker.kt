package com.example.yomu.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.yomu.repository.NovelRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@HiltWorker
class NovelUpdateWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val novelRepository: NovelRepository
) : CoroutineWorker(context, workerParams) {

    companion object {
        const val KEY_NOVEL_ID = "novel_id"
        const val KEY_NOVEL_TITLE = "novel_title"
        const val RESULT_SUCCESS = "success"
        const val RESULT_ERROR = "error"
        const val RESULT_ERROR_MESSAGE = "error_message"
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val novelId = inputData.getString(KEY_NOVEL_ID)
            ?: return@withContext Result.failure(
                workDataOf(
                    RESULT_ERROR to true,
                    RESULT_ERROR_MESSAGE to "Novel ID not provided"
                )
            )

        val novelTitle = inputData.getString(KEY_NOVEL_TITLE) ?: "Unknown Novel"

        try {
            val updateResult = novelRepository.refreshNovel(novelId)
            
            if (updateResult.isSuccess) {
                Result.success(
                    workDataOf(
                        RESULT_SUCCESS to true,
                        KEY_NOVEL_TITLE to novelTitle
                    )
                )
            } else {
                val exception = updateResult.exceptionOrNull()
                Result.failure(
                    workDataOf(
                        RESULT_ERROR to true,
                        RESULT_ERROR_MESSAGE to (exception?.message ?: "Unknown error"),
                        KEY_NOVEL_TITLE to novelTitle
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(
                workDataOf(
                    RESULT_ERROR to true,
                    RESULT_ERROR_MESSAGE to e.message,
                    KEY_NOVEL_TITLE to novelTitle
                )
            )
        }
    }
} 