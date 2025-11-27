package com.example.blurcamera.data.models

/**
 * AI 처리 결과를 나타내는 데이터 클래스
 *
 * @property originalImageUrl 원본 이미지 Firebase Storage URL
 * @property processedImageUrl 처리된 이미지 Firebase Storage URL
 * @property timestamp 처리 완료 시간
 * @property status 처리 상태 (pending, processing, completed, failed)
 * @property processingTimeMs 처리 소요 시간 (밀리초)
 */
data class ProcessingResult(
    val originalImageUrl: String = "",
    val processedImageUrl: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val status: ProcessingStatus = ProcessingStatus.PENDING,
    val processingTimeMs: Long = 0,
    val errorMessage: String? = null
)

/**
 * 처리 상태를 나타내는 Enum
 */
enum class ProcessingStatus {
    PENDING,      // 대기 중
    PROCESSING,   // 처리 중
    COMPLETED,    // 완료
    FAILED        // 실패
}
