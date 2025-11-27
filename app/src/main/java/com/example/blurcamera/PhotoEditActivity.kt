package com.example.blurcamera

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.blurcamera.ml.DetectedFace
import com.example.blurcamera.ml.FaceDetector
import com.example.blurcamera.ui.views.EditableFaceOverlayView
import kotlinx.coroutines.launch

/**
 * 사진 편집 화면
 *
 * 기능:
 * 1. 촬영/선택한 사진에서 모든 얼굴 감지
 * 2. 정면을 보는 사람을 자동으로 주인공 지정
 * 3. 터치로 주인공 선택/해제
 * 4. 주인공 외 인물 AI 제거 처리
 */
class PhotoEditActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "PhotoEditActivity"
        const val EXTRA_IMAGE_URI = "image_uri"
        const val EXTRA_IMAGE_PATH = "image_path"
    }

    // UI 컴포넌트
    private lateinit var imageView: ImageView
    private lateinit var overlayView: EditableFaceOverlayView
    private lateinit var btnConfirm: Button
    private lateinit var btnCancel: Button

    // 데이터
    private var originalBitmap: Bitmap? = null
    private var detectedFaces: List<DetectedFace> = emptyList()
    private val mainSubjectIndices = mutableSetOf<Int>()  // 주인공으로 선택된 얼굴 인덱스

    // ML Kit
    private lateinit var faceDetector: FaceDetector

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_photo_edit)

        Log.d(TAG, "=== 사진 편집 화면 시작 ===")

        // UI 초기화
        imageView = findViewById(R.id.ivPhoto)
        overlayView = findViewById(R.id.editOverlayView)
        btnConfirm = findViewById(R.id.btnConfirm)
        btnCancel = findViewById(R.id.btnCancel)

        // FaceDetector 초기화
        faceDetector = FaceDetector()

        // 이미지 로드
        loadImage()

        // 버튼 리스너
        btnConfirm.setOnClickListener {
            processImage()
        }

        btnCancel.setOnClickListener {
            finish()
        }

        // 오버레이 터치 리스너
        overlayView.setOnFaceTouchListener { faceIndex ->
            toggleMainSubject(faceIndex)
        }
    }

    /**
     * Intent로 전달받은 이미지를 로드합니다
     */
    private fun loadImage() {
        val imageUri = intent.getStringExtra(EXTRA_IMAGE_URI)
        val imagePath = intent.getStringExtra(EXTRA_IMAGE_PATH)

        try {
            originalBitmap = when {
                // URI로 전달받은 경우
                imageUri != null -> {
                    val uri = Uri.parse(imageUri)
                    contentResolver.openInputStream(uri)?.use { inputStream ->
                        BitmapFactory.decodeStream(inputStream)
                    }
                }
                // 파일 경로로 전달받은 경우
                imagePath != null -> {
                    BitmapFactory.decodeFile(imagePath)
                }
                else -> null
            }

            if (originalBitmap != null) {
                Log.d(TAG, "이미지 로드 성공: ${originalBitmap!!.width}x${originalBitmap!!.height}")
                imageView.setImageBitmap(originalBitmap)

                // 얼굴 감지 시작
                detectFaces()
            } else {
                Log.e(TAG, "이미지 로드 실패")
                Toast.makeText(this, "이미지를 불러올 수 없습니다", Toast.LENGTH_SHORT).show()
                finish()
            }

        } catch (e: Exception) {
            Log.e(TAG, "이미지 로드 중 오류: ${e.message}", e)
            Toast.makeText(this, "이미지 로드 실패: ${e.message}", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    /**
     * 이미지에서 모든 얼굴을 감지합니다
     */
    private fun detectFaces() {
        val bitmap = originalBitmap ?: return

        // 로딩 메시지 표시
        Toast.makeText(this, "🔍 얼굴 감지 중...", Toast.LENGTH_SHORT).show()

        lifecycleScope.launch {
            try {
                Log.d(TAG, "얼굴 감지 시작...")

                // ML Kit으로 얼굴 탐지
                detectedFaces = faceDetector.detectFaces(bitmap)

                Log.d(TAG, "총 ${detectedFaces.size}개의 얼굴 감지됨")

                // 얼굴 감지 결과에 따른 토스트 표시
                when (detectedFaces.size) {
                    0 -> {
                        // 얼굴 없음
                        Toast.makeText(
                            this@PhotoEditActivity,
                            "❌ 사진에서 얼굴을 찾을 수 없습니다\n\n가능한 원인:\n" +
                                    "• 얼굴이 너무 작음\n" +
                                    "• 얼굴이 가려짐\n" +
                                    "• 조명이 너무 어두움\n" +
                                    "• 얼굴이 측면으로 돌아감",
                            Toast.LENGTH_LONG
                        ).show()
                        Log.w(TAG, "⚠️ 얼굴 감지 실패 - 0개")

                        // 확인 버튼 비활성화
                        btnConfirm.isEnabled = false
                        btnConfirm.text = "얼굴 없음"
                        return@launch
                    }
                    1 -> {
                        // 1명 감지
                        Toast.makeText(
                            this@PhotoEditActivity,
                            "✅ 얼굴 1명 감지 완료!",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    else -> {
                        // 여러 명 감지
                        Toast.makeText(
                            this@PhotoEditActivity,
                            "✅ 얼굴 ${detectedFaces.size}명 감지 완료!\n터치로 주인공 선택/해제 가능",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                // 오버레이에 이미지 크기 설정
                overlayView.setImageSize(bitmap.width, bitmap.height)

                // 정면을 보는 사람 자동 선택
                autoSelectFrontFacingPeople()

                // 오버레이 업데이트
                updateOverlay()

            } catch (e: Exception) {
                Log.e(TAG, "❌ 얼굴 감지 중 오류 발생: ${e.message}", e)

                // 상세 오류 메시지
                val errorMessage = when {
                    e.message?.contains("OutOfMemory") == true ->
                        "메모리 부족: 이미지가 너무 큽니다"
                    e.message?.contains("timeout") == true ->
                        "시간 초과: 이미지 처리에 너무 오래 걸립니다"
                    else ->
                        "얼굴 감지 실패: ${e.message}"
                }

                Toast.makeText(
                    this@PhotoEditActivity,
                    "❌ $errorMessage",
                    Toast.LENGTH_LONG
                ).show()

                // 확인 버튼 비활성화
                btnConfirm.isEnabled = false
                btnConfirm.text = "오류 발생"
            }
        }
    }

    /**
     * 정면을 보는 사람을 자동으로 주인공으로 선택합니다
     *
     * 판단 기준:
     * - headEulerAngleY (좌우 회전): -20도 ~ +20도 이내 (정면)
     * - headEulerAngleZ (기울기): -15도 ~ +15도 이내 (수평)
     */
    private fun autoSelectFrontFacingPeople() {
        var frontFacingCount = 0

        detectedFaces.forEachIndexed { index, face ->
            val angleY = face.headEulerAngleY
            val angleZ = face.headEulerAngleZ

            // 정면을 보고 있는지 판단
            val isFrontFacing = angleY in -20f..20f && angleZ in -15f..15f

            if (isFrontFacing) {
                mainSubjectIndices.add(index)
                frontFacingCount++
                Log.d(TAG, "얼굴 $index 자동 선택 (정면): angleY=$angleY, angleZ=$angleZ")
            } else {
                Log.d(TAG, "얼굴 $index 제거 대상 (측면/기울임): angleY=$angleY, angleZ=$angleZ")
            }
        }

        if (mainSubjectIndices.isEmpty()) {
            // 정면을 보는 사람이 없으면 가장 큰 얼굴 선택
            val largestFaceIndex = detectedFaces.indices.maxByOrNull { index ->
                val box = detectedFaces[index].boundingBox
                box.width() * box.height()
            }

            if (largestFaceIndex != null) {
                mainSubjectIndices.add(largestFaceIndex)
                Log.d(TAG, "정면 얼굴 없음 - 가장 큰 얼굴 $largestFaceIndex 선택")

                // 토스트: 정면 얼굴 없음 알림
                Toast.makeText(
                    this,
                    "ℹ️ 정면 얼굴이 없어 가장 큰 얼굴을 주인공으로 선택했습니다",
                    Toast.LENGTH_LONG
                ).show()
            }
        } else {
            // 토스트: 자동 선택 결과
            if (frontFacingCount == detectedFaces.size) {
                Toast.makeText(
                    this,
                    "✅ 모든 얼굴이 정면입니다 (${frontFacingCount}명)\n주인공으로 자동 선택됨",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "✅ 정면 얼굴 ${frontFacingCount}명 자동 선택\n" +
                            "측면 얼굴 ${detectedFaces.size - frontFacingCount}명은 제거 대상",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        Log.d(TAG, "자동 선택 완료: 주인공 ${mainSubjectIndices.size}명")
    }

    /**
     * 주인공 선택/해제를 토글합니다
     *
     * @param faceIndex 터치한 얼굴의 인덱스
     */
    private fun toggleMainSubject(faceIndex: Int) {
        if (mainSubjectIndices.contains(faceIndex)) {
            // 주인공 해제 → 제거 대상으로 변경
            mainSubjectIndices.remove(faceIndex)
            Log.d(TAG, "얼굴 $faceIndex 주인공 해제 (제거 대상으로 변경)")
            Toast.makeText(this, "제거 대상으로 변경됨", Toast.LENGTH_SHORT).show()
        } else {
            // 제거 대상 → 주인공으로 변경
            mainSubjectIndices.add(faceIndex)
            Log.d(TAG, "얼굴 $faceIndex 주인공 지정")
            Toast.makeText(this, "주인공으로 지정됨", Toast.LENGTH_SHORT).show()
        }

        // 오버레이 업데이트
        updateOverlay()
    }

    /**
     * 오버레이를 업데이트합니다
     */
    private fun updateOverlay() {
        val mainSubjects = mutableListOf<DetectedFace>()
        val others = mutableListOf<DetectedFace>()

        detectedFaces.forEachIndexed { index, face ->
            if (mainSubjectIndices.contains(index)) {
                mainSubjects.add(face)
            } else {
                others.add(face)
            }
        }

        overlayView.updateFaces(mainSubjects, others)

        Log.d(TAG, "오버레이 업데이트: 주인공=${mainSubjects.size}, 제거대상=${others.size}")
    }

    /**
     * AI 처리를 시작합니다
     *
     * 현재 구현: 로컬 처리 (주인공만 표시)
     * TODO: Firebase Cloud Functions로 실제 인페인팅 처리
     */
    private fun processImage() {
        if (mainSubjectIndices.isEmpty()) {
            Toast.makeText(this, "최소 1명의 주인공을 선택해주세요", Toast.LENGTH_SHORT).show()
            return
        }

        Log.d(TAG, "이미지 처리 시작...")
        Log.d(TAG, "주인공: ${mainSubjectIndices.size}명")
        Log.d(TAG, "제거 대상: ${detectedFaces.size - mainSubjectIndices.size}명")

        // TODO: 실제 AI 처리
        // 1. 제거 대상 얼굴의 마스크 생성
        // 2. Firebase Storage에 업로드
        // 3. Cloud Functions 호출
        // 4. 처리된 이미지 다운로드

        // 임시: 성공 메시지
        Toast.makeText(
            this,
            "주인공 ${mainSubjectIndices.size}명 선택 완료!\n(AI 처리는 Firebase 연동 시 구현)",
            Toast.LENGTH_LONG
        ).show()

        // 결과 화면으로 이동 또는 메인으로 복귀
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        faceDetector.release()
        originalBitmap?.recycle()
    }
}
