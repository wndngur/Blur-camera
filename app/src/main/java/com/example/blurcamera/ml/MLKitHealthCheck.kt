package com.example.blurcamera.ml

import android.content.Context
import android.util.Log
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability

/**
 * ML Kit 상태 확인 유틸리티
 *
 * 문제: ML Kit이 작동하지 않는 원인을 진단합니다
 *
 * 확인 항목:
 * 1. Google Play Services 설치 여부
 * 2. Google Play Services 업데이트 필요 여부
 * 3. 기기 호환성
 *
 * 사용 방법:
 * ```
 * val healthCheck = MLKitHealthCheck(context)
 * val isReady = healthCheck.checkMLKitAvailability()
 * if (!isReady) {
 *     // 오류 처리
 * }
 * ```
 */
class MLKitHealthCheck(private val context: Context) {

    companion object {
        private const val TAG = "MLKitHealthCheck"
    }

    /**
     * ML Kit 사용 가능 여부를 확인합니다
     *
     * @return true: 사용 가능, false: 사용 불가
     */
    fun checkMLKitAvailability(): Boolean {
        Log.d(TAG, "=== ML Kit 상태 확인 시작 ===")

        // 1. Google Play Services 확인
        val googleApiAvailability = GoogleApiAvailability.getInstance()
        val resultCode = googleApiAvailability.isGooglePlayServicesAvailable(context)

        when (resultCode) {
            ConnectionResult.SUCCESS -> {
                Log.d(TAG, "✅ Google Play Services: 정상")
                return checkMLKitModel()
            }

            ConnectionResult.SERVICE_MISSING -> {
                Log.e(TAG, "❌ Google Play Services: 설치되지 않음")
                Log.e(TAG, "→ 해결: Google Play Store에서 설치 필요")
                return false
            }

            ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED -> {
                Log.e(TAG, "❌ Google Play Services: 업데이트 필요")
                Log.e(TAG, "→ 해결: Google Play Services 업데이트")
                return false
            }

            ConnectionResult.SERVICE_DISABLED -> {
                Log.e(TAG, "❌ Google Play Services: 비활성화됨")
                Log.e(TAG, "→ 해결: 설정 > 앱에서 활성화")
                return false
            }

            else -> {
                Log.e(TAG, "❌ Google Play Services: 오류 (코드: $resultCode)")
                Log.e(TAG, "→ 해결: Google Play Services 재설치")
                return false
            }
        }
    }

    /**
     * ML Kit 모델 다운로드 상태 확인
     *
     * 주의: 실제로는 모델 다운로드 상태를 직접 확인하기 어려움
     * 대신 첫 탐지 시도로 확인합니다
     */
    private fun checkMLKitModel(): Boolean {
        Log.d(TAG, "ℹ️ ML Kit 모델 상태:")
        Log.d(TAG, "  - 모델은 첫 실행 시 자동 다운로드됩니다")
        Log.d(TAG, "  - 인터넷 연결이 필요합니다")
        Log.d(TAG, "  - 다운로드 완료까지 얼굴 탐지가 실패할 수 있습니다")

        return true
    }

    /**
     * 디버깅 정보 전체 출력
     */
    fun printDebugInfo() {
        Log.d(TAG, "=== ML Kit 디버깅 정보 ===")

        // Google Play Services 버전
        try {
            val packageInfo = context.packageManager.getPackageInfo(
                GoogleApiAvailability.GOOGLE_PLAY_SERVICES_PACKAGE,
                0
            )
            Log.d(TAG, "Google Play Services 버전: ${packageInfo.versionName}")
        } catch (e: Exception) {
            Log.e(TAG, "Google Play Services 버전 확인 실패: ${e.message}")
        }

        // 기기 정보
        Log.d(TAG, "기기 제조사: ${android.os.Build.MANUFACTURER}")
        Log.d(TAG, "기기 모델: ${android.os.Build.MODEL}")
        Log.d(TAG, "Android 버전: ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})")

        // 메모리 정보
        val runtime = Runtime.getRuntime()
        val usedMemory = (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024
        val maxMemory = runtime.maxMemory() / 1024 / 1024
        Log.d(TAG, "메모리 사용량: ${usedMemory}MB / ${maxMemory}MB")
    }

    /**
     * 사용자 친화적 오류 메시지 생성
     */
    fun getUserFriendlyMessage(): String {
        val resultCode = GoogleApiAvailability.getInstance()
            .isGooglePlayServicesAvailable(context)

        return when (resultCode) {
            ConnectionResult.SUCCESS -> "정상"

            ConnectionResult.SERVICE_MISSING ->
                "Google Play Services가 설치되지 않았습니다.\nPlay Store에서 설치해주세요."

            ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED ->
                "Google Play Services 업데이트가 필요합니다.\nPlay Store에서 업데이트해주세요."

            ConnectionResult.SERVICE_DISABLED ->
                "Google Play Services가 비활성화되었습니다.\n설정에서 활성화해주세요."

            else ->
                "Google Play Services 오류 (코드: $resultCode)\n앱을 재설치해주세요."
        }
    }
}
