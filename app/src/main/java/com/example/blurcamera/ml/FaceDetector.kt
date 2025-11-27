package com.example.blurcamera.ml

import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.tasks.await

/**
 * Google ML Kit를 사용한 얼굴 인식 클래스
 * Apache 2.0 라이선스 - 상업적 이용 가능
 *
 * 주요 기능:
 * - 실시간 얼굴 탐지
 * - 얼굴 바운딩 박스 추출
 * - 얼굴 특징점 추출 (눈, 코, 입)
 */
class FaceDetector {

    companion object {
        private const val TAG = "FaceDetector"
    }

    /**
     * ML Kit 얼굴 탐지기 옵션 설정
     *
     * 문제 해결을 위한 최적화된 설정:
     *
     * 1. PERFORMANCE_MODE_ACCURATE (변경)
     *    - 기존: FAST → 빠르지만 정확도 낮음
     *    - 변경: ACCURATE → 느리지만 정확도 높음
     *    - 이유: 얼굴을 더 잘 찾기 위해 정확도 우선
     *
     * 2. setMinFaceSize(0.1f) (변경)
     *    - 기존: 0.15f (15%) → 작은 얼굴 못 찾음
     *    - 변경: 0.1f (10%) → 더 작은 얼굴도 탐지
     *    - 이유: 멀리 있는 사람도 감지하기 위해
     *
     * 3. setLandmarkMode(LANDMARK_MODE_ALL) (추가)
     *    - 눈, 코, 입 등 랜드마크 추출
     *    - 이유: 얼굴 특징점으로 더 정확한 탐지
     *
     * 4. enableTracking() (유지)
     *    - 프레임 간 얼굴 ID 유지
     *    - 이유: 동일 인물 추적
     */
    private val options = FaceDetectorOptions.Builder()
        // 성능 모드: ACCURATE로 변경 (정확도 우선)
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)

        // 랜드마크 모드: 모든 랜드마크 감지 (눈, 코, 입)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)

        // 윤곽선 모드: 필요 없음 (성능 최적화)
        .setContourMode(FaceDetectorOptions.CONTOUR_MODE_NONE)

        // 분류 모드: 필요 없음 (표정 분류 안 함)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_NONE)

        // 최소 얼굴 크기: 10%로 낮춤 (더 작은 얼굴도 탐지)
        .setMinFaceSize(0.1f)

        // 추적 활성화: 프레임 간 얼굴 ID 유지
        .enableTracking()

        .build()

    // ML Kit 얼굴 탐지기 인스턴스
    private val detector = FaceDetection.getClient(options)

    /**
     * 비트맵 이미지에서 얼굴을 탐지합니다
     *
     * 디버깅 정보 추가:
     * - 이미지 크기 로깅
     * - 처리 시간 측정
     * - 실패 원인 상세 분석
     *
     * @param bitmap 입력 이미지
     * @return 탐지된 얼굴 목록
     */
    suspend fun detectFaces(bitmap: Bitmap): List<DetectedFace> {
        // 디버깅: 처리 시작 시간
        val startTime = System.currentTimeMillis()

        return try {
            // 디버깅: 입력 이미지 정보 로깅
            Log.d(TAG, "=== 얼굴 탐지 시작 ===")
            Log.d(TAG, "이미지 크기: ${bitmap.width}x${bitmap.height}")
            Log.d(TAG, "이미지 포맷: ${bitmap.config}")

            // 비트맵을 ML Kit InputImage로 변환
            val inputImage = InputImage.fromBitmap(bitmap, 0)

            // 얼굴 탐지 수행 (비동기 -> 동기 변환)
            Log.d(TAG, "ML Kit 처리 시작...")
            val faces = detector.process(inputImage).await()

            // 디버깅: 처리 시간 계산
            val processingTime = System.currentTimeMillis() - startTime
            Log.d(TAG, "✅ ML Kit 처리 완료: ${processingTime}ms")
            Log.d(TAG, "총 ${faces.size}개의 얼굴 탐지됨")

            // 얼굴이 탐지된 경우 상세 정보 로깅
            if (faces.isNotEmpty()) {
                faces.forEachIndexed { index, face ->
                    Log.d(TAG, "--- 얼굴 $index ---")
                    Log.d(TAG, "  위치: ${face.boundingBox}")
                    Log.d(TAG, "  크기: ${face.boundingBox.width()}x${face.boundingBox.height()}")
                    Log.d(TAG, "  회전Y: ${face.headEulerAngleY}°")
                    Log.d(TAG, "  회전Z: ${face.headEulerAngleZ}°")
                    Log.d(TAG, "  ID: ${face.trackingId}")

                    // 랜드마크 정보 (눈, 코, 입)
                    face.allLandmarks.forEach { landmark ->
                        Log.d(TAG, "  랜드마크: ${landmark.landmarkType} at ${landmark.position}")
                    }
                }
            } else {
                // 얼굴이 탐지되지 않은 경우 원인 분석
                Log.w(TAG, "⚠️ 얼굴이 탐지되지 않았습니다!")
                Log.w(TAG, "가능한 원인:")
                Log.w(TAG, "  1. 이미지가 너무 작음 (최소 ${bitmap.width * 0.1f}x${bitmap.height * 0.1f} 픽셀 필요)")
                Log.w(TAG, "  2. 조명이 너무 어두움")
                Log.w(TAG, "  3. 얼굴이 가려짐 또는 측면")
                Log.w(TAG, "  4. ML Kit 모델이 다운로드되지 않음 (인터넷 확인)")
            }

            // ML Kit Face 객체를 우리 앱의 DetectedFace로 변환
            faces.map { face ->
                DetectedFace(
                    boundingBox = face.boundingBox,
                    trackingId = face.trackingId ?: -1,
                    headEulerAngleY = face.headEulerAngleY,  // 좌우 회전 각도
                    headEulerAngleZ = face.headEulerAngleZ   // 기울기 각도
                )
            }

        } catch (e: Exception) {
            // 디버깅: 오류 상세 분석
            Log.e(TAG, "❌ 얼굴 탐지 중 오류 발생!", e)
            Log.e(TAG, "오류 타입: ${e.javaClass.simpleName}")
            Log.e(TAG, "오류 메시지: ${e.message}")

            // 오류 원인별 안내
            when {
                e.message?.contains("MlKitException") == true -> {
                    Log.e(TAG, "→ ML Kit 초기화 실패")
                    Log.e(TAG, "→ 해결: Google Play Services 업데이트 필요")
                }
                e.message?.contains("network") == true -> {
                    Log.e(TAG, "→ 네트워크 오류")
                    Log.e(TAG, "→ 해결: 인터넷 연결 후 앱 재시작 (모델 다운로드)")
                }
                e.message?.contains("OutOfMemory") == true -> {
                    Log.e(TAG, "→ 메모리 부족")
                    Log.e(TAG, "→ 해결: 이미지 크기 줄이기")
                }
                else -> {
                    Log.e(TAG, "→ 알 수 없는 오류")
                    Log.e(TAG, "→ 스택 트레이스:")
                    e.printStackTrace()
                }
            }

            emptyList()
        }
    }

    /**
     * InputImage에서 직접 얼굴을 탐지합니다 (CameraX 프리뷰용)
     *
     * @param inputImage ML Kit InputImage
     * @return 탐지된 얼굴 목록
     */
    suspend fun detectFacesFromImage(inputImage: InputImage): List<DetectedFace> {
        return try {
            val faces = detector.process(inputImage).await()

            faces.map { face ->
                DetectedFace(
                    boundingBox = face.boundingBox,
                    trackingId = face.trackingId ?: -1,
                    headEulerAngleY = face.headEulerAngleY,
                    headEulerAngleZ = face.headEulerAngleZ
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "얼굴 탐지 실패: ${e.message}", e)
            emptyList()
        }
    }

    /**
     * 리소스 해제
     */
    fun release() {
        detector.close()
    }
}

/**
 * 탐지된 얼굴 정보를 담는 데이터 클래스
 *
 * @property boundingBox 얼굴 영역 사각형
 * @property trackingId 프레임 간 추적 ID
 * @property headEulerAngleY 좌우 회전 각도 (-180 ~ 180)
 * @property headEulerAngleZ 기울기 각도 (-180 ~ 180)
 */
data class DetectedFace(
    val boundingBox: Rect,
    val trackingId: Int,
    val headEulerAngleY: Float,
    val headEulerAngleZ: Float
)
