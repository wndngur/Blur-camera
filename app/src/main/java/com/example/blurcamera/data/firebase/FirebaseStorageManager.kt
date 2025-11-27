package com.example.blurcamera.data.firebase

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import java.util.*

/**
 * Firebase Storage 관리 클래스
 * 이미지 업로드/다운로드 처리
 *
 * Firebase Storage는 상업적 이용 가능 (Apache 2.0 라이선스)
 */
class FirebaseStorageManager {

    companion object {
        private const val TAG = "FirebaseStorageManager"

        // Storage 경로
        private const val PATH_ORIGINAL_IMAGES = "images/original"
        private const val PATH_PROCESSED_IMAGES = "images/processed"
        private const val PATH_FACE_THUMBNAILS = "faces/thumbnails"

        // 이미지 압축 품질
        private const val JPEG_QUALITY = 90
    }

    // Firebase Storage 인스턴스
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
    private val storageRef: StorageReference = storage.reference

    /**
     * 원본 이미지를 Firebase Storage에 업로드합니다
     *
     * @param bitmap 업로드할 이미지
     * @param userId 사용자 ID (폴더 구분용)
     * @return 업로드된 이미지의 다운로드 URL
     */
    suspend fun uploadOriginalImage(bitmap: Bitmap, userId: String): String {
        val imageId = UUID.randomUUID().toString()
        val fileName = "$userId/$imageId.jpg"
        val ref = storageRef.child("$PATH_ORIGINAL_IMAGES/$fileName")

        return uploadBitmap(ref, bitmap)
    }

    /**
     * 처리된 이미지를 Firebase Storage에 업로드합니다
     *
     * @param bitmap 업로드할 이미지
     * @param userId 사용자 ID
     * @param originalImageId 원본 이미지 ID (연결용)
     * @return 업로드된 이미지의 다운로드 URL
     */
    suspend fun uploadProcessedImage(
        bitmap: Bitmap,
        userId: String,
        originalImageId: String
    ): String {
        val fileName = "$userId/${originalImageId}_processed.jpg"
        val ref = storageRef.child("$PATH_PROCESSED_IMAGES/$fileName")

        return uploadBitmap(ref, bitmap)
    }

    /**
     * 얼굴 썸네일을 Firebase Storage에 업로드합니다
     *
     * @param bitmap 얼굴 썸네일 이미지
     * @param userId 사용자 ID
     * @return 업로드된 이미지의 다운로드 URL
     */
    suspend fun uploadFaceThumbnail(bitmap: Bitmap, userId: String): String {
        val faceId = UUID.randomUUID().toString()
        val fileName = "$userId/$faceId.jpg"
        val ref = storageRef.child("$PATH_FACE_THUMBNAILS/$fileName")

        return uploadBitmap(ref, bitmap, quality = 80)  // 썸네일은 품질 낮춰서 저장
    }

    /**
     * Bitmap을 Firebase Storage에 업로드하는 내부 함수
     *
     * @param ref Storage 참조
     * @param bitmap 업로드할 Bitmap
     * @param quality JPEG 압축 품질 (0-100)
     * @return 다운로드 URL
     */
    private suspend fun uploadBitmap(
        ref: StorageReference,
        bitmap: Bitmap,
        quality: Int = JPEG_QUALITY
    ): String {
        try {
            // Bitmap을 JPEG 바이트 배열로 변환
            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            val data = baos.toByteArray()

            Log.d(TAG, "이미지 업로드 시작: ${ref.path} (${data.size / 1024}KB)")

            // Firebase Storage에 업로드 (suspend 함수로 변환)
            val uploadTask = ref.putBytes(data).await()

            // 다운로드 URL 가져오기
            val downloadUrl = ref.downloadUrl.await()

            Log.d(TAG, "이미지 업로드 완료: $downloadUrl")

            return downloadUrl.toString()

        } catch (e: Exception) {
            Log.e(TAG, "이미지 업로드 실패: ${e.message}", e)
            throw e
        }
    }

    /**
     * Storage에서 이미지 삭제
     *
     * @param imageUrl 삭제할 이미지의 다운로드 URL
     */
    suspend fun deleteImage(imageUrl: String) {
        try {
            val ref = storage.getReferenceFromUrl(imageUrl)
            ref.delete().await()

            Log.d(TAG, "이미지 삭제 완료: $imageUrl")

        } catch (e: Exception) {
            Log.e(TAG, "이미지 삭제 실패: ${e.message}", e)
            throw e
        }
    }
}
