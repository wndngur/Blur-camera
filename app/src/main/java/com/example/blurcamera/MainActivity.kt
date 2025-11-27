package com.example.blurcamera

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.blurcamera.camera.CameraManager
import com.example.blurcamera.data.firebase.AIProcessingService
import com.example.blurcamera.data.firebase.FirebaseStorageManager
import com.example.blurcamera.data.models.RegisteredFace
import com.example.blurcamera.ml.DetectedFace
import com.example.blurcamera.ml.FaceComparator
import com.example.blurcamera.ml.MLKitHealthCheck
import kotlinx.coroutines.launch
import java.io.File

/**
 * 메인 액티비티
 *
 * 앱의 핵심 기능을 통합:
 * 1. 카메라 프리뷰
 * 2. 실시간 얼굴 탐지 및 표시
 * 3. 주인공 등록
 * 4. 사진 촬영 및 AI 처리
 */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "MainActivity"

        // 필요한 권한 목록
        private val REQUIRED_PERMISSIONS = arrayOf(
            Manifest.permission.CAMERA
        )
    }

    // UI는 ViewBinding으로 접근하는 것이 더 좋지만, 간단하게 findViewById 사용
    // private lateinit var binding: ActivityMainBinding

    // 카메라 및 AI 모듈
    private lateinit var cameraManager: CameraManager
    // faceDetector는 CameraManager 내부에서 관리
    private lateinit var faceComparator: FaceComparator

    // Firebase 서비스
    private lateinit var storageManager: FirebaseStorageManager
    private lateinit var aiProcessingService: AIProcessingService

    // 등록된 주인공 얼굴 데이터
    private val registeredFaces = mutableListOf<RegisteredFace>()

    // 실시간으로 탐지된 마지막 얼굴 목록 (주인공 등록 시 사용)
    private var lastDetectedFaces: List<DetectedFace> = emptyList()

    // 얼굴 탐지 상태 추적 (토스트 중복 방지)
    private var hasShownFaceDetectionToast = false  // 첫 얼굴 탐지 토스트 표시 여부
    private var lastFaceCount = 0  // 이전 프레임의 얼굴 수
    private var noFaceFrameCount = 0  // 얼굴 없는 프레임 연속 카운트

    // 권한 요청 런처
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        var allGranted = true
        permissions.entries.forEach {
            if (!it.value) allGranted = false
        }

        if (allGranted) {
            startCamera()
        } else {
            Toast.makeText(this, "카메라 권한이 필요합니다", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        Log.d(TAG, "=== BlurCamera 앱 시작 ===")

        // ★ ML Kit 상태 확인 (중요!)
        checkMLKitStatus()

        // 모듈 초기화
        cameraManager = CameraManager(this)
        // faceDetector는 CameraManager 내부에서 생성하므로 여기서는 불필요
        faceComparator = FaceComparator()
        storageManager = FirebaseStorageManager()
        aiProcessingService = AIProcessingService()

        Log.d(TAG, "모든 모듈 초기화 완료")

        // UI 초기화
        setupUI()

        // 권한 확인 및 요청
        if (allPermissionsGranted()) {
            Log.d(TAG, "카메라 권한 확인됨 - 카메라 시작")
            startCamera()
        } else {
            Log.d(TAG, "카메라 권한 없음 - 권한 요청")
            permissionLauncher.launch(REQUIRED_PERMISSIONS)
        }
    }

    /**
     * ML Kit 상태를 확인하고 문제가 있으면 사용자에게 알립니다
     *
     * 확인 항목:
     * 1. Google Play Services 설치 여부
     * 2. Google Play Services 버전
     * 3. ML Kit 모델 다운로드 상태
     *
     * 문제 발생 시: 토스트로 해결 방법 안내
     */
    private fun checkMLKitStatus() {
        val healthCheck = MLKitHealthCheck(this)

        // 디버깅 정보 출력
        healthCheck.printDebugInfo()

        // ML Kit 사용 가능 여부 확인
        val isAvailable = healthCheck.checkMLKitAvailability()

        if (!isAvailable) {
            // 사용 불가능한 경우 사용자에게 알림
            val message = healthCheck.getUserFriendlyMessage()

            Toast.makeText(
                this,
                "⚠️ 얼굴 인식 기능을 사용할 수 없습니다\n\n$message",
                Toast.LENGTH_LONG
            ).show()

            Log.e(TAG, "❌ ML Kit 사용 불가: $message")
        } else {
            // 정상인 경우
            Log.d(TAG, "✅ ML Kit 준비 완료")

            // 안내 토스트 (첫 실행 시)
            Toast.makeText(
                this,
                "ℹ️ 첫 실행 시 얼굴 인식 모델 다운로드가 필요합니다\n(인터넷 연결 필요)",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    /**
     * UI 이벤트 리스너 설정
     */
    private fun setupUI() {
        // 플래시 버튼
        findViewById<View>(R.id.btnFlash).setOnClickListener {
            cameraManager.toggleFlash()
        }

        // 촬영 버튼
        findViewById<View>(R.id.btnCapture).setOnClickListener {
            captureAndProcess()
        }

        // 주인공 등록 버튼
        findViewById<View>(R.id.btnRegisterFace).setOnClickListener {
            registerMainSubject()
        }

        // 갤러리 버튼
        findViewById<View>(R.id.btnGallery).setOnClickListener {
            // TODO: 갤러리에서 사진 선택
            Toast.makeText(this, "갤러리 기능은 추후 구현 예정", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * 카메라를 시작합니다
     */
    private fun startCamera() {
        lifecycleScope.launch {
            try {
                val previewView = findViewById<androidx.camera.view.PreviewView>(R.id.previewView)

                cameraManager.startCamera(
                    previewView = previewView,
                    lifecycleOwner = this@MainActivity,
                    faceDetectionCallback = { faces ->
                        // 실시간 얼굴 탐지 콜백
                        onFacesDetected(faces)
                    }
                )

                Log.d(TAG, "카메라 시작 성공")

            } catch (e: Exception) {
                Log.e(TAG, "카메라 시작 실패: ${e.message}", e)
                Toast.makeText(this@MainActivity, "카메라 시작 실패", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * 얼굴이 탐지되었을 때 호출되는 콜백
     *
     * 이 함수는 CameraManager가 매 프레임마다 호출합니다.
     * 카메라 프리뷰에서 얼굴을 찾으면 이 콜백으로 결과를 전달받습니다.
     *
     * @param faces 탐지된 얼굴 목록
     */
    private fun onFacesDetected(faces: List<DetectedFace>) {
        // 얼굴 탐지 상태 변화 감지 및 토스트 표시
        handleFaceDetectionStatusChange(faces)

        // 디버그: 얼굴 탐지 결과 로그 (매 프레임마다 출력되므로 필요 시 주석 처리)
        if (faces.isNotEmpty()) {
            Log.d(TAG, "✅ 얼굴 ${faces.size}개 탐지됨!")
            faces.forEachIndexed { index, face ->
                Log.d(TAG, "  얼굴 $index: 위치=${face.boundingBox}, 크기=${face.boundingBox.width()}x${face.boundingBox.height()}")
            }
        }

        // 주인공 등록 시 사용하기 위해 마지막 탐지 결과 저장
        lastDetectedFaces = faces

        // 등록된 주인공이 없으면 모든 얼굴에 기본 테두리만 표시
        if (registeredFaces.isEmpty()) {
            if (faces.isNotEmpty()) {
                Log.d(TAG, "주인공 미등록 - 모든 얼굴을 빨간색으로 표시")
            }
            runOnUiThread {
                val overlayView = findViewById<com.example.blurcamera.ui.views.FaceOverlayView>(
                    R.id.faceOverlayView
                )
                // 주인공이 없을 때는 모든 얼굴을 회색 테두리로 표시 (선택 가능한 상태)
                overlayView.updateFaces(emptyList(), faces)
            }
            return
        }

        // 주인공과 다른 사람 분류
        val registeredFeatures = registeredFaces.map { it.embedding }
        val (mainSubjects, otherPeople) = faceComparator.classifyFaces(faces, registeredFeatures)

        Log.d(TAG, "분류 완료 - 주인공: ${mainSubjects.size}, 다른사람: ${otherPeople.size}")

        // UI 스레드에서 오버레이 업데이트
        runOnUiThread {
            val overlayView = findViewById<com.example.blurcamera.ui.views.FaceOverlayView>(
                R.id.faceOverlayView
            )
            overlayView.updateFaces(mainSubjects, otherPeople)
        }
    }

    /**
     * 얼굴 탐지 상태 변화를 감지하고 사용자에게 알립니다
     *
     * 토스트 표시 조건:
     * 1. 처음으로 얼굴이 탐지되었을 때
     * 2. 얼굴 수가 변경되었을 때 (증가/감소)
     * 3. 30프레임 연속으로 얼굴이 없을 때 (약 1초)
     */
    private fun handleFaceDetectionStatusChange(faces: List<DetectedFace>) {
        val currentFaceCount = faces.size

        // 경우 1: 처음으로 얼굴 탐지 성공
        if (!hasShownFaceDetectionToast && currentFaceCount > 0) {
            hasShownFaceDetectionToast = true
            runOnUiThread {
                Toast.makeText(
                    this,
                    "✅ 얼굴 인식 성공! ${currentFaceCount}명 감지됨",
                    Toast.LENGTH_SHORT
                ).show()
            }
            Log.d(TAG, "🎉 첫 얼굴 탐지 성공")
        }

        // 경우 2: 얼굴 수 변화 (증가/감소)
        if (currentFaceCount > 0 && currentFaceCount != lastFaceCount && hasShownFaceDetectionToast) {
            runOnUiThread {
                val message = when {
                    currentFaceCount > lastFaceCount -> "👥 얼굴 ${currentFaceCount}명으로 증가"
                    else -> "👤 얼굴 ${currentFaceCount}명으로 감소"
                }
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
            Log.d(TAG, "얼굴 수 변화: $lastFaceCount → $currentFaceCount")
        }

        // 경우 3: 얼굴 없음 - 연속 30프레임 (약 1초)
        if (currentFaceCount == 0) {
            noFaceFrameCount++

            // 30프레임 연속 얼굴 없음
            if (noFaceFrameCount == 30) {
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "⚠️ 얼굴이 감지되지 않습니다\n카메라를 얼굴에 맞춰주세요",
                        Toast.LENGTH_LONG
                    ).show()
                }
                Log.w(TAG, "⚠️ 얼굴 탐지 실패 - 30프레임 연속")
            }
        } else {
            // 얼굴이 다시 감지되면 카운터 리셋
            if (noFaceFrameCount >= 30) {
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "✅ 얼굴 인식 재개됨",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            noFaceFrameCount = 0
        }

        lastFaceCount = currentFaceCount
    }

    /**
     * 주인공 얼굴을 등록합니다
     *
     * 변경사항: 다이얼로그 제거
     * 이제 바로 얼굴을 등록하고, 사진 촬영 후 편집 화면에서 선택/해제합니다.
     */
    private fun registerMainSubject() {
        // 다이얼로그 제거 - 바로 등록
        lifecycleScope.launch {
            performFaceRegistration()
        }
    }

    /**
     * 얼굴 등록 수행
     *
     * 동작 순서:
     * 1. 마지막으로 탐지된 얼굴 목록 확인
     * 2. 얼굴이 없으면 에러 메시지
     * 3. 여러 얼굴이 있으면 가장 큰 얼굴 선택 (화면에 가장 가까운 사람)
     * 4. 얼굴 특징 추출 (FaceComparator.extractFeatures)
     * 5. RegisteredFace 객체 생성하여 저장
     * 6. UI 업데이트
     */
    private suspend fun performFaceRegistration() {
        try {
            // 현재 탐지된 얼굴 목록 확인
            if (lastDetectedFaces.isEmpty()) {
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "얼굴이 감지되지 않았습니다.\n카메라를 얼굴에 맞춰주세요.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                return
            }

            // 여러 얼굴이 있을 경우 가장 큰 얼굴 선택
            // (카메라에 가장 가까운 사람 = 주인공일 확률이 높음)
            val selectedFace = lastDetectedFaces.maxByOrNull { face ->
                face.boundingBox.width() * face.boundingBox.height()
            } ?: lastDetectedFaces.first()

            Log.d(TAG, "선택된 얼굴 크기: ${selectedFace.boundingBox.width()}x${selectedFace.boundingBox.height()}")

            // 얼굴 특징 추출 (7차원 벡터)
            // 벡터 구성: [너비, 높이, 종횡비, 회전Y, 회전Z, 중심X, 중심Y]
            val faceFeatures = faceComparator.extractFeatures(selectedFace)

            // RegisteredFace 객체 생성
            val newFace = RegisteredFace(
                faceId = "face_${System.currentTimeMillis()}",
                embedding = faceFeatures,
                name = "주인공 ${registeredFaces.size + 1}"
            )

            // 저장
            registeredFaces.add(newFace)

            Log.d(TAG, "주인공 등록 완료: ${newFace.name}, 특징벡터: ${faceFeatures.contentToString()}")

            // UI 업데이트 (메인 스레드에서)
            runOnUiThread {
                val infoText = findViewById<android.widget.TextView>(R.id.tvRegisteredFaceInfo)
                infoText.text = "등록된 주인공: ${registeredFaces.size}명"

                Toast.makeText(this, "주인공 등록 완료!", Toast.LENGTH_SHORT).show()
            }

        } catch (e: Exception) {
            Log.e(TAG, "주인공 등록 실패: ${e.message}", e)

            runOnUiThread {
                Toast.makeText(this, "주인공 등록 실패: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * 사진을 촬영하고 편집 화면으로 이동합니다
     *
     * 변경사항:
     * 1. 주인공 등록 확인 제거 (편집 화면에서 선택)
     * 2. 촬영 후 PhotoEditActivity로 이동
     * 3. 편집 화면에서 자동으로 정면 얼굴 선택
     */
    private fun captureAndProcess() {
        lifecycleScope.launch {
            try {
                // 로딩 표시
                showLoading(true)

                Log.d(TAG, "사진 촬영 시작...")

                // 고해상도 사진 촬영
                val bitmap = cameraManager.takePicture()

                Log.d(TAG, "촬영 완료: ${bitmap.width}x${bitmap.height}")

                // 임시 파일로 저장
                val tempFile = File(cacheDir, "captured_${System.currentTimeMillis()}.jpg")
                tempFile.outputStream().use { outputStream ->
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, outputStream)
                }

                Log.d(TAG, "임시 파일 저장: ${tempFile.absolutePath}")

                // 로딩 숨기기
                showLoading(false)

                // 편집 화면으로 이동
                val intent = Intent(this@MainActivity, PhotoEditActivity::class.java)
                intent.putExtra(PhotoEditActivity.EXTRA_IMAGE_PATH, tempFile.absolutePath)
                startActivity(intent)

                Log.d(TAG, "편집 화면으로 이동")

            } catch (e: Exception) {
                Log.e(TAG, "사진 처리 실패: ${e.message}", e)

                showLoading(false)

                runOnUiThread {
                    Toast.makeText(
                        this@MainActivity,
                        "사진 촬영 실패: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    /**
     * Bitmap을 기기 갤러리에 저장합니다
     *
     * @param bitmap 저장할 이미지
     * @param fileName 파일명
     */
    private fun saveBitmapToGallery(bitmap: android.graphics.Bitmap, fileName: String) {
        try {
            // Android Q (API 29) 이상에서는 MediaStore 사용
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/BlurCamera")
                }

                val uri = contentResolver.insert(
                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values
                )

                uri?.let {
                    contentResolver.openOutputStream(it)?.use { outputStream ->
                        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, outputStream)
                    }
                }
            } else {
                // API 28 이하: 기존 방식
                val imagesDir = android.os.Environment.getExternalStoragePublicDirectory(
                    android.os.Environment.DIRECTORY_PICTURES
                ).toString() + "/BlurCamera"
                val file = java.io.File(imagesDir)
                if (!file.exists()) {
                    file.mkdirs()
                }

                val imageFile = java.io.File(file, fileName)
                java.io.FileOutputStream(imageFile).use { outputStream ->
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, outputStream)
                }

                // 갤러리 스캔 (미디어 DB 업데이트)
                android.media.MediaScannerConnection.scanFile(
                    this,
                    arrayOf(imageFile.absolutePath),
                    arrayOf("image/jpeg"),
                    null
                )
            }

            Log.d(TAG, "이미지 갤러리 저장 성공: $fileName")

        } catch (e: Exception) {
            Log.e(TAG, "이미지 저장 실패: ${e.message}", e)
            throw e
        }
    }

    /**
     * 로딩 인디케이터 표시/숨김
     */
    private fun showLoading(show: Boolean) {
        runOnUiThread {
            val loadingCard = findViewById<View>(R.id.loadingCard)
            loadingCard.visibility = if (show) View.VISIBLE else View.GONE
        }
    }

    /**
     * 모든 권한이 허용되었는지 확인
     */
    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onDestroy() {
        super.onDestroy()

        Log.d(TAG, "앱 종료 - 리소스 해제")

        // 리소스 해제
        // FaceDetector는 CameraManager가 자동으로 해제
        cameraManager.release()
    }
}
