package com.example.blurcamera.ui.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import com.example.blurcamera.ml.DetectedFace

/**
 * 탐지된 얼굴 위에 오버레이를 그리는 커스텀 뷰
 *
 * 기능:
 * - 주인공: 초록색 테두리
 * - 다른 사람: 빨간색 테두리 + 반투명 마스크
 */
class FaceOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // 탐지된 얼굴 목록
    private var mainSubjects: List<DetectedFace> = emptyList()  // 주인공들
    private var otherPeople: List<DetectedFace> = emptyList()  // 다른 사람들

    // 카메라 프리뷰 크기 (좌표 변환에 사용)
    // ML Kit에서 반환하는 좌표는 원본 이미지 기준이므로, 화면 크기로 변환 필요
    private var imageWidth: Int = 1920  // 기본값 (실제 카메라 해상도)
    private var imageHeight: Int = 1080

    // 페인트 객체들
    private val mainSubjectPaint = Paint().apply {
        color = Color.GREEN
        style = Paint.Style.STROKE
        strokeWidth = 8f
        isAntiAlias = true
    }

    private val otherPersonPaint = Paint().apply {
        color = Color.RED
        style = Paint.Style.STROKE
        strokeWidth = 8f
        isAntiAlias = true
    }

    private val maskPaint = Paint().apply {
        color = Color.argb(80, 255, 0, 0)  // 반투명 빨강
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = 40f
        isAntiAlias = true
        setShadowLayer(4f, 2f, 2f, Color.BLACK)
    }

    /**
     * 카메라 이미지 크기를 설정합니다
     *
     * 좌표 변환을 정확하게 하려면 카메라 원본 이미지 크기를 알아야 합니다.
     * CameraManager에서 카메라 시작 시 이 함수를 호출해야 합니다.
     *
     * @param width 카메라 이미지 너비
     * @param height 카메라 이미지 높이
     */
    fun setImageSize(width: Int, height: Int) {
        this.imageWidth = width
        this.imageHeight = height
    }

    /**
     * 얼굴 목록을 업데이트하고 다시 그립니다
     *
     * @param mainSubjects 주인공 얼굴 목록
     * @param otherPeople 다른 사람 얼굴 목록
     */
    fun updateFaces(mainSubjects: List<DetectedFace>, otherPeople: List<DetectedFace>) {
        this.mainSubjects = mainSubjects
        this.otherPeople = otherPeople

        // 뷰 다시 그리기 요청
        invalidate()
    }

    /**
     * 모든 오버레이를 지웁니다
     */
    fun clearOverlay() {
        mainSubjects = emptyList()
        otherPeople = emptyList()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // 디버그: 그려지는 얼굴 수 로그
        if (mainSubjects.isNotEmpty() || otherPeople.isNotEmpty()) {
            android.util.Log.d("FaceOverlayView",
                "🎨 그리기: 주인공=${mainSubjects.size}, 다른사람=${otherPeople.size}, 뷰크기=${width}x${height}")
        }

        // 주인공 얼굴 그리기 (초록색 테두리)
        mainSubjects.forEach { face ->
            val rect = scaleBoundingBox(face.boundingBox)

            android.util.Log.d("FaceOverlayView", "  ✅ 주인공 그리기: $rect")

            // 초록색 테두리 (굵게)
            canvas.drawRect(rect, mainSubjectPaint)

            // "주인공" 라벨 (배경 추가로 가독성 향상)
            canvas.drawText(
                "✓ 주인공",
                rect.left,
                rect.top - 10f,
                textPaint
            )
        }

        // 다른 사람 얼굴 그리기 (빨간색 테두리 + 반투명 마스크)
        otherPeople.forEach { face ->
            val rect = scaleBoundingBox(face.boundingBox)

            android.util.Log.d("FaceOverlayView", "  ❌ 다른사람 그리기: $rect")

            // 반투명 빨간 마스크
            canvas.drawRect(rect, maskPaint)

            // 빨간색 테두리
            canvas.drawRect(rect, otherPersonPaint)

            // "제거 대상" 라벨
            canvas.drawText(
                "✗ 제거 대상",
                rect.left,
                rect.top - 10f,
                textPaint
            )
        }
    }

    /**
     * 얼굴 바운딩 박스를 뷰 좌표계로 변환합니다
     *
     * ML Kit은 원본 이미지 좌표를 반환하지만, 화면에 그릴 때는 뷰 크기에 맞춰야 합니다.
     *
     * 변환 과정:
     * 1. 원본 이미지 크기 (imageWidth x imageHeight)
     * 2. 뷰 크기 (width x height)
     * 3. 비율 계산: scaleX = viewWidth / imageWidth
     * 4. 좌표 변환: viewX = imageX * scaleX
     *
     * 주의: 카메라가 회전되거나 미러링된 경우 추가 변환 필요
     */
    private fun scaleBoundingBox(rect: Rect): RectF {
        // 뷰가 아직 그려지지 않았으면 원본 좌표 그대로 반환
        if (width == 0 || height == 0) {
            return RectF(
                rect.left.toFloat(),
                rect.top.toFloat(),
                rect.right.toFloat(),
                rect.bottom.toFloat()
            )
        }

        // 스케일 계산
        // 뷰 크기와 이미지 크기의 비율
        val scaleX = width.toFloat() / imageWidth.toFloat()
        val scaleY = height.toFloat() / imageHeight.toFloat()

        // 좌표 변환
        // ML Kit 좌표 (이미지 기준) → 화면 좌표 (뷰 기준)
        return RectF(
            rect.left.toFloat() * scaleX,
            rect.top.toFloat() * scaleY,
            rect.right.toFloat() * scaleX,
            rect.bottom.toFloat() * scaleY
        )
    }
}
