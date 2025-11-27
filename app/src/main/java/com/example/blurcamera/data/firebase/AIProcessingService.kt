package com.example.blurcamera.data.firebase

import android.util.Log
import com.example.blurcamera.data.models.ProcessingResult
import com.example.blurcamera.data.models.ProcessingStatus
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.ktx.functions
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.tasks.await

/**
 * Firebase Cloud Functions를 통한 AI 처리 서비스
 *
 * 서버에서 다음 작업 수행:
 * 1. 고품질 인물 세그멘테이션 (SAM 모델)
 * 2. 얼굴 인식 및 필터링
 * 3. 배경 인페인팅 (LaMa 모델)
 */
class AIProcessingService {

    companion object {
        private const val TAG = "AIProcessingService"

        // Cloud Functions 이름
        private const val FUNC_PROCESS_IMAGE = "processImageRemovePeople"
    }

    // Firebase Functions 인스턴스
    private val functions: FirebaseFunctions = Firebase.functions

    /**
     * 이미지 처리를 요청합니다
     *
     * @param originalImageUrl 원본 이미지 Storage URL
     * @param registeredFaceEmbeddings 등록된 주인공 얼굴 임베딩 목록
     * @return 처리 결과
     */
    suspend fun processImage(
        originalImageUrl: String,
        registeredFaceEmbeddings: List<FloatArray>
    ): ProcessingResult {
        try {
            Log.d(TAG, "AI 처리 요청 시작: $originalImageUrl")

            // Cloud Functions에 전달할 데이터
            val data = hashMapOf(
                "imageUrl" to originalImageUrl,
                "faceEmbeddings" to registeredFaceEmbeddings.map { it.toList() },
                "timestamp" to System.currentTimeMillis()
            )

            // Cloud Functions 호출 (비동기 -> 동기 변환)
            val result = functions
                .getHttpsCallable(FUNC_PROCESS_IMAGE)
                .call(data)
                .await()

            // 결과 파싱
            val resultData = result.data as? Map<*, *>
                ?: throw Exception("잘못된 응답 형식")

            val processedImageUrl = resultData["processedImageUrl"] as? String
                ?: throw Exception("처리된 이미지 URL 없음")

            val processingTimeMs = (resultData["processingTimeMs"] as? Number)?.toLong() ?: 0L

            Log.d(TAG, "AI 처리 완료: $processedImageUrl (${processingTimeMs}ms)")

            return ProcessingResult(
                originalImageUrl = originalImageUrl,
                processedImageUrl = processedImageUrl,
                timestamp = System.currentTimeMillis(),
                status = ProcessingStatus.COMPLETED,
                processingTimeMs = processingTimeMs
            )

        } catch (e: Exception) {
            Log.e(TAG, "AI 처리 실패: ${e.message}", e)

            return ProcessingResult(
                originalImageUrl = originalImageUrl,
                processedImageUrl = "",
                timestamp = System.currentTimeMillis(),
                status = ProcessingStatus.FAILED,
                errorMessage = e.message
            )
        }
    }

    /**
     * 처리 상태를 확인합니다 (폴링 방식)
     *
     * @param jobId 처리 작업 ID
     * @return 처리 결과
     */
    suspend fun checkProcessingStatus(jobId: String): ProcessingResult {
        try {
            val data = hashMapOf("jobId" to jobId)

            val result = functions
                .getHttpsCallable("checkProcessingStatus")
                .call(data)
                .await()

            val resultData = result.data as? Map<*, *>
                ?: throw Exception("잘못된 응답 형식")

            val status = when (resultData["status"] as? String) {
                "pending" -> ProcessingStatus.PENDING
                "processing" -> ProcessingStatus.PROCESSING
                "completed" -> ProcessingStatus.COMPLETED
                "failed" -> ProcessingStatus.FAILED
                else -> ProcessingStatus.PENDING
            }

            return ProcessingResult(
                originalImageUrl = resultData["originalImageUrl"] as? String ?: "",
                processedImageUrl = resultData["processedImageUrl"] as? String ?: "",
                timestamp = System.currentTimeMillis(),
                status = status,
                processingTimeMs = (resultData["processingTimeMs"] as? Number)?.toLong() ?: 0L
            )

        } catch (e: Exception) {
            Log.e(TAG, "상태 확인 실패: ${e.message}", e)
            throw e
        }
    }
}
