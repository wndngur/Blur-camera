package com.example.blurcamera.ui.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.util.Log
import android.view.MotionEvent
import android.view.View
import com.example.blurcamera.ml.DetectedFace

/**
 * 터치 가능한 얼굴 오버레이 뷰
 *
 * FaceOverlayView와 달리 터치 이벤트를 처리하여
 * 사용자가 얼굴을 탭해서 주인공을 선택/해제할 수 있습니다.
 */
class EditableFaceOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    companion object {
        private const val TAG = "EditableFaceOverlayView"
    }

    // 탐지된 얼굴 목록
    private var mainSubjects: List<DetectedFace> = emptyList()  // 주인공들
    private var otherPeople: List<DetectedFace> = emptyList()  // 제거 대상들

    // 화면에 그려진 얼굴 영역 (터치 판정용)
    private val faceRegions = mutableListOf<Pair<RectF, Int>>()  // (영역, 인덱스)

    // 카메라 이미지 크기 (좌표 변환용)
    private var imageWidth: Int = 1920
    private var imageHeight: Int = 1080

    // 터치 콜백
    private var onFaceTouchListener: ((Int) -> Unit)? = null

    // 페인트 설정
    private val mainSubjectPaint = Paint().apply {
        color = Color.GREEN
        style = Paint.Style.STROKE
        strokeWidth = 12f  // 더 굵게 (강조)
        isAntiAlias = true
    }

    private val mainSubjectFillPaint = Paint().apply {
        color = Color.argb(40, 0, 255, 0)  // 반투명 초록
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val otherPersonPaint = Paint().apply {
        color = Color.RED
        style = Paint.Style.STROKE
        strokeWidth = 12f
        isAntiAlias = true
    }

    private val maskPaint = Paint().apply {
        color = Color.argb(100, 255, 0, 0)  // 반투명 빨강 (제거 대상)
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = 50f  // 크게
        isAntiAlias = true
        typeface = Typeface.DEFAULT_BOLD
        setShadowLayer(6f, 2f, 2f, Color.BLACK)  // 진한 그림자
    }

    /**
     * 카메라 이미지 크기를 설정합니다
     */
    fun setImageSize(width: Int, height: Int) {
        this.imageWidth = width
        this.imageHeight = height
        Log.d(TAG, "이미지 크기 설정: ${width}x${height}")
    }

    /**
     * 얼굴 목록을 업데이트하고 다시 그립니다
     */
    fun updateFaces(mainSubjects: List<DetectedFace>, otherPeople: List<DetectedFace>) {
        this.mainSubjects = mainSubjects
        this.otherPeople = otherPeople

        // 터치 판정용 영역 저장
        updateFaceRegions()

        // 뷰 다시 그리기
        invalidate()
    }

    /**
     * 터치 판정용 얼굴 영역을 업데이트합니다
     */
    private fun updateFaceRegions() {
        faceRegions.clear()

        // 주인공 영역 추가
        mainSubjects.forEachIndexed { index, face ->
            val rect = scaleBoundingBox(face.boundingBox)
            faceRegions.add(Pair(rect, index))
        }

        // 다른 사람 영역 추가 (인덱스는 주인공 수 이후부터)
        otherPeople.forEachIndexed { index, face ->
            val rect = scaleBoundingBox(face.boundingBox)
            faceRegions.add(Pair(rect, mainSubjects.size + index))
        }
    }

    /**
     * 터치 리스너 설정
     */
    fun setOnFaceTouchListener(listener: (Int) -> Unit) {
        this.onFaceTouchListener = listener
    }

    /**
     * 터치 이벤트 처리
     */
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            val x = event.x
            val y = event.y

            Log.d(TAG, "터치 감지: ($x, $y)")

            // 터치한 위치에 얼굴이 있는지 확인
            var touchedFaceIndex = -1

            // 주인공 영역 확인
            mainSubjects.forEachIndexed { index, face ->
                val rect = scaleBoundingBox(face.boundingBox)
                if (rect.contains(x, y)) {
                    touchedFaceIndex = index
                    Log.d(TAG, "주인공 얼굴 $index 터치됨")
                    return@forEachIndexed
                }
            }

            // 주인공이 아니면 다른 사람 영역 확인
            if (touchedFaceIndex == -1) {
                otherPeople.forEachIndexed { index, face ->
                    val rect = scaleBoundingBox(face.boundingBox)
                    if (rect.contains(x, y)) {
                        touchedFaceIndex = mainSubjects.size + index
                        Log.d(TAG, "제거 대상 얼굴 ${mainSubjects.size + index} 터치됨")
                        return@forEachIndexed
                    }
                }
            }

            // 얼굴을 터치한 경우 콜백 호출
            if (touchedFaceIndex != -1) {
                onFaceTouchListener?.invoke(touchedFaceIndex)
                return true
            }
        }

        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // 주인공 얼굴 그리기 (초록색 테두리 + 반투명 초록 배경)
        mainSubjects.forEach { face ->
            val rect = scaleBoundingBox(face.boundingBox)

            // 반투명 초록 배경 (선택됨 표시)
            canvas.drawRect(rect, mainSubjectFillPaint)

            // 초록색 굵은 테두리
            canvas.drawRect(rect, mainSubjectPaint)

            // "✓ 주인공" 라벨
            canvas.drawText(
                "✓ 주인공",
                rect.left,
                rect.top - 15f,
                textPaint
            )
        }

        // 제거 대상 얼굴 그리기 (빨간색 테두리 + 반투명 빨강 마스크)
        otherPeople.forEach { face ->
            val rect = scaleBoundingBox(face.boundingBox)

            // 반투명 빨간 마스크
            canvas.drawRect(rect, maskPaint)

            // 빨간색 테두리
            canvas.drawRect(rect, otherPersonPaint)

            // "✗ 제거" 라벨
            canvas.drawText(
                "✗ 제거",
                rect.left,
                rect.top - 15f,
                textPaint
            )
        }

        // 안내 메시지 (얼굴이 있을 때만)
        if (mainSubjects.isNotEmpty() || otherPeople.isNotEmpty()) {
            val guidePaint = Paint().apply {
                color = Color.WHITE
                textSize = 40f
                isAntiAlias = true
                typeface = Typeface.DEFAULT_BOLD
                setShadowLayer(6f, 2f, 2f, Color.BLACK)
            }

            canvas.drawText(
                "얼굴을 터치하여 주인공 선택/해제",
                20f,
                height - 30f,
                guidePaint
            )
        }
    }

    /**
     * 얼굴 바운딩 박스를 뷰 좌표계로 변환합니다
     */
    private fun scaleBoundingBox(rect: Rect): RectF {
        if (width == 0 || height == 0) {
            return RectF(
                rect.left.toFloat(),
                rect.top.toFloat(),
                rect.right.toFloat(),
                rect.bottom.toFloat()
            )
        }

        // 스케일 계산
        val scaleX = width.toFloat() / imageWidth.toFloat()
        val scaleY = height.toFloat() / imageHeight.toFloat()

        // 좌표 변환
        return RectF(
            rect.left.toFloat() * scaleX,
            rect.top.toFloat() * scaleY,
            rect.right.toFloat() * scaleX,
            rect.bottom.toFloat() * scaleY
        )
    }
}
