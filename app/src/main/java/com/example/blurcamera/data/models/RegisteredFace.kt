package com.example.blurcamera.data.models

/**
 * 등록된 주인공 얼굴 정보를 저장하는 데이터 클래스
 *
 * @property faceId 얼굴 고유 ID
 * @property embedding 얼굴 특징 벡터 (FaceNet 512차원 또는 ML Kit 특징)
 * @property thumbnailUrl 썸네일 이미지 URL (선택적)
 * @property registeredAt 등록 시간
 * @property name 주인공 이름 (선택적)
 */
data class RegisteredFace(
    val faceId: String = "",
    val embedding: FloatArray = FloatArray(0),
    val thumbnailUrl: String? = null,
    val registeredAt: Long = System.currentTimeMillis(),
    val name: String = "주인공"
) {
    /**
     * FloatArray는 equals 비교가 참조 비교로 동작하므로
     * contentEquals를 사용하여 내용 비교
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as RegisteredFace

        if (faceId != other.faceId) return false
        if (!embedding.contentEquals(other.embedding)) return false
        if (thumbnailUrl != other.thumbnailUrl) return false
        if (registeredAt != other.registeredAt) return false
        if (name != other.name) return false

        return true
    }

    override fun hashCode(): Int {
        var result = faceId.hashCode()
        result = 31 * result + embedding.contentHashCode()
        result = 31 * result + (thumbnailUrl?.hashCode() ?: 0)
        result = 31 * result + registeredAt.hashCode()
        result = 31 * result + name.hashCode()
        return result
    }
}
