package com.example.blurcamera.ml

import android.graphics.Rect
import android.util.Log
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 얼굴 비교 클래스
 * 간단한 기하학적 특징 기반 얼굴 비교 (MVP용 경량 구현)
 *
 * 주의: 실제 프로덕션에서는 FaceNet 또는 ArcFace 같은 딥러닝 모델 사용 권장
 * 현재 구현은 빠른 프로토타이핑을 위한 기본 버전
 */
class FaceComparator {

    companion object {
        private const val TAG = "FaceComparator"

        // 유사도 임계값 (0.0 ~ 1.0)
        const val SIMILARITY_THRESHOLD = 0.65f
    }

    /**
     * 얼굴의 기하학적 특징을 추출합니다
     *
     * @param face 탐지된 얼굴
     * @return 특징 벡터 (크기, 비율, 각도 등)
     */
    fun extractFeatures(face: DetectedFace): FloatArray {
        val box = face.boundingBox

        // 기하학적 특징 추출
        return floatArrayOf(
            // 1-2: 얼굴 크기 정규화 (너비, 높이)
            box.width().toFloat() / 1000f,
            box.height().toFloat() / 1000f,

            // 3: 종횡비 (얼굴 모양)
            box.width().toFloat() / box.height().toFloat(),

            // 4-5: 머리 회전 각도 정규화
            normalizeAngle(face.headEulerAngleY),
            normalizeAngle(face.headEulerAngleZ),

            // 6: 중심점 X 좌표 정규화
            (box.centerX().toFloat() / 1000f),

            // 7: 중심점 Y 좌표 정규화
            (box.centerY().toFloat() / 1000f)
        )
    }

    /**
     * 각도를 -1.0 ~ 1.0 범위로 정규화
     */
    private fun normalizeAngle(angle: Float): Float {
        return angle / 180f
    }

    /**
     * 두 얼굴의 유사도를 계산합니다 (코사인 유사도)
     *
     * @param features1 첫 번째 얼굴 특징 벡터
     * @param features2 두 번째 얼굴 특징 벡터
     * @return 유사도 (0.0 ~ 1.0, 높을수록 유사)
     */
    fun calculateSimilarity(features1: FloatArray, features2: FloatArray): Float {
        if (features1.size != features2.size) {
            Log.e(TAG, "특징 벡터 크기가 다릅니다: ${features1.size} vs ${features2.size}")
            return 0f
        }

        // 코사인 유사도 계산
        var dotProduct = 0f
        var norm1 = 0f
        var norm2 = 0f

        for (i in features1.indices) {
            dotProduct += features1[i] * features2[i]
            norm1 += features1[i].pow(2)
            norm2 += features2[i].pow(2)
        }

        norm1 = sqrt(norm1)
        norm2 = sqrt(norm2)

        // 0으로 나누기 방지
        if (norm1 == 0f || norm2 == 0f) {
            return 0f
        }

        // 코사인 유사도 (-1 ~ 1을 0 ~ 1로 변환)
        val cosineSimilarity = dotProduct / (norm1 * norm2)
        return (cosineSimilarity + 1f) / 2f
    }

    /**
     * 얼굴이 등록된 주인공인지 판단합니다
     *
     * @param targetFace 확인할 얼굴
     * @param registeredFeatures 등록된 주인공의 특징 벡터 목록
     * @return true: 주인공, false: 다른 사람
     */
    fun isRegisteredFace(
        targetFace: DetectedFace,
        registeredFeatures: List<FloatArray>
    ): Boolean {
        if (registeredFeatures.isEmpty()) {
            Log.w(TAG, "등록된 얼굴이 없습니다")
            return false
        }

        val targetFeatures = extractFeatures(targetFace)

        // 등록된 얼굴들과 비교하여 하나라도 유사하면 주인공으로 판단
        val maxSimilarity = registeredFeatures.maxOf { registered ->
            calculateSimilarity(targetFeatures, registered)
        }

        Log.d(TAG, "최대 유사도: $maxSimilarity (임계값: $SIMILARITY_THRESHOLD)")

        return maxSimilarity >= SIMILARITY_THRESHOLD
    }

    /**
     * 여러 얼굴 중 주인공과 다른 사람을 분류합니다
     *
     * @param faces 탐지된 얼굴 목록
     * @param registeredFeatures 등록된 주인공 특징 벡터 목록
     * @return Pair(주인공 얼굴 목록, 다른 사람 얼굴 목록)
     */
    fun classifyFaces(
        faces: List<DetectedFace>,
        registeredFeatures: List<FloatArray>
    ): Pair<List<DetectedFace>, List<DetectedFace>> {
        val mainSubjects = mutableListOf<DetectedFace>()  // 주인공들
        val others = mutableListOf<DetectedFace>()  // 다른 사람들

        faces.forEach { face ->
            if (isRegisteredFace(face, registeredFeatures)) {
                mainSubjects.add(face)
            } else {
                others.add(face)
            }
        }

        Log.d(TAG, "분류 결과 - 주인공: ${mainSubjects.size}, 기타: ${others.size}")

        return Pair(mainSubjects, others)
    }
}
