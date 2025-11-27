package com.example.blurcamera.camera

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.blurcamera.ml.DetectedFace
import com.example.blurcamera.ml.FaceDetector
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * CameraX를 사용한 카메라 관리 클래스
 * Apache 2.0 라이선스 - 상업적 이용 가능
 *
 * 주요 기능:
 * - 실시간 카메라 프리뷰
 * - 이미지 분석 (얼굴 인식용)
 * - 사진 촬영
 */
class CameraManager(private val context: Context) {

    companion object {
        private const val TAG = "CameraManager"
    }

    // 카메라 실행용 백그라운드 스레드
    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    private var camera: Camera? = null
    private var preview: Preview? = null
    private var imageCapture: ImageCapture? = null
    private var imageAnalyzer: ImageAnalysis? = null

    // 얼굴 탐지 관련
    private var faceDetector: FaceDetector? = null  // 얼굴 탐지기 인스턴스
    private var onFacesDetected: ((List<DetectedFace>) -> Unit)? = null  // 얼굴 탐지 콜백
    private val isProcessing = AtomicBoolean(false)  // 프레임 처리 중 여부 (프레임 스킵용)

    /**
     * 카메라를 시작하고 프리뷰를 표시합니다
     *
     * @param previewView 카메라 프리뷰를 표시할 뷰
     * @param lifecycleOwner 라이프사이클 오너 (액티비티 또는 프래그먼트)
     * @param faceDetectionCallback 얼굴 탐지 결과를 받을 콜백
     */
    suspend fun startCamera(
        previewView: PreviewView,
        lifecycleOwner: LifecycleOwner,
        faceDetectionCallback: ((List<DetectedFace>) -> Unit)? = null
    ) = withContext(Dispatchers.Main) {
        // 얼굴 탐지 콜백 저장
        this@CameraManager.onFacesDetected = faceDetectionCallback

        // FaceDetector 초기화 (아직 없으면)
        if (faceDetector == null) {
            faceDetector = FaceDetector()
            Log.d(TAG, "✅ FaceDetector 초기화 완료")
        }

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val cameraProvider = cameraProviderFuture.get()

        // 프리뷰 설정
        preview = Preview.Builder()
            .build()
            .also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

        // 이미지 캡처 설정 (고해상도)
        imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)  // 최고 품질
            .setTargetRotation(previewView.display.rotation)
            .build()

        // 이미지 분석 설정 (실시간 얼굴 탐지용)
        imageAnalyzer = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)  // 최신 프레임만 처리
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
            .build()
            .also { analysis ->
                analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    // 프레임 스킵: 이전 프레임이 아직 처리 중이면 건너뜀 (성능 최적화)
                    if (!isProcessing.get()) {
                        isProcessing.set(true)  // 처리 시작 플래그

                        // MediaImage를 ML Kit InputImage로 변환
                        val mediaImage = imageProxy.image
                        if (mediaImage != null) {
                            val inputImage = InputImage.fromMediaImage(
                                mediaImage,
                                imageProxy.imageInfo.rotationDegrees
                            )

                            // Coroutine으로 얼굴 탐지 수행 (비동기)
                            CoroutineScope(Dispatchers.Default).launch {
                                try {
                                    // FaceDetector로 얼굴 탐지
                                    val faces = faceDetector?.detectFacesFromImage(inputImage) ?: emptyList()

                                    // 디버그: 탐지 결과 로그
                                    if (faces.isNotEmpty()) {
                                        Log.d(TAG, "🔍 CameraManager: ${faces.size}개 얼굴 탐지, 콜백으로 전달")
                                    }

                                    // 메인 스레드에서 콜백 호출 (UI 업데이트용)
                                    withContext(Dispatchers.Main) {
                                        onFacesDetected?.invoke(faces)
                                    }
                                } catch (e: Exception) {
                                    Log.e(TAG, "❌ 얼굴 탐지 중 오류: ${e.message}", e)
                                } finally {
                                    // 처리 완료 후 플래그 해제
                                    isProcessing.set(false)
                                }
                            }
                        } else {
                            isProcessing.set(false)
                        }
                    }

                    // 처리 완료 후 이미지 프록시 닫기 (메모리 누수 방지)
                    // 중요: 반드시 close() 호출해야 다음 프레임이 옴
                    imageProxy.close()
                }
            }

        // 후면 카메라 선택
        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

        try {
            // 기존 바인딩 해제
            cameraProvider.unbindAll()

            // 카메라 라이프사이클 바인딩
            camera = cameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview,
                imageCapture,
                imageAnalyzer
            )

            Log.d(TAG, "✅ 카메라 시작 성공 - Preview, ImageCapture, ImageAnalysis 모두 연결됨")
            Log.d(TAG, "🎥 실시간 얼굴 탐지 파이프라인 가동 중...")

        } catch (e: Exception) {
            Log.e(TAG, "카메라 바인딩 실패: ${e.message}", e)
            throw e
        }
    }

    /**
     * 사진을 촬영하고 Bitmap으로 반환합니다
     *
     * 동작 방식:
     * 1. ImageCapture UseCase를 사용하여 고해상도 이미지 캡처
     * 2. 임시 파일로 저장 (캐시 디렉토리 사용)
     * 3. Bitmap으로 변환하여 반환
     * 4. 임시 파일 삭제
     *
     * @return 촬영된 이미지 Bitmap
     * @throws IllegalStateException 카메라가 초기화되지 않은 경우
     */
    suspend fun takePicture(): Bitmap = withContext(Dispatchers.IO) {
        val capture = imageCapture ?: throw IllegalStateException("카메라가 초기화되지 않았습니다")

        // 임시 파일 경로 생성 (캐시 디렉토리에 저장 - 자동 삭제됨)
        val tempFile = context.cacheDir.resolve("temp_capture_${System.currentTimeMillis()}.jpg")

        // OutputFileOptions 설정
        val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()

        try {
            // 사진 촬영 (코루틴으로 동기 변환)
            kotlinx.coroutines.suspendCancellableCoroutine<ImageCapture.OutputFileResults> { continuation ->
                capture.takePicture(
                    outputOptions,
                    cameraExecutor,
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                            Log.d(TAG, "사진 촬영 성공: ${tempFile.absolutePath}")
                            continuation.resume(outputFileResults, null)
                        }

                        override fun onError(exception: ImageCaptureException) {
                            Log.e(TAG, "사진 촬영 실패: ${exception.message}", exception)
                            continuation.cancel(exception)
                        }
                    }
                )
            }

            // 파일을 Bitmap으로 변환
            val bitmap = android.graphics.BitmapFactory.decodeFile(tempFile.absolutePath)
                ?: throw IllegalStateException("이미지 파일을 Bitmap으로 변환 실패")

            // 임시 파일 삭제 (메모리 정리)
            tempFile.delete()

            Log.d(TAG, "Bitmap 변환 완료: ${bitmap.width}x${bitmap.height}")

            bitmap

        } catch (e: Exception) {
            // 에러 발생 시 임시 파일 정리
            if (tempFile.exists()) {
                tempFile.delete()
            }
            throw e
        }
    }

    /**
     * 플래시 토글
     */
    fun toggleFlash() {
        camera?.let {
            val currentMode = it.cameraInfo.torchState.value
            it.cameraControl.enableTorch(currentMode != TorchState.ON)
        }
    }

    /**
     * 리소스 해제
     * 앱 종료 시 또는 카메라 사용이 끝났을 때 호출해야 메모리 누수를 방지할 수 있습니다
     */
    fun release() {
        // FaceDetector 리소스 해제
        faceDetector?.release()
        faceDetector = null

        // 카메라 실행 스레드 종료
        cameraExecutor.shutdown()
    }
}
