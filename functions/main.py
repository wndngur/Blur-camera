"""
Firebase Cloud Functions - AI 이미지 처리
Python 기반 (Cloud Functions 2nd generation)

사용 오픈소스:
1. Segment Anything Model (SAM) - Apache 2.0
2. LaMa (Large Mask Inpainting) - Apache 2.0
3. InsightFace - MIT License

설치 필요 패키지:
pip install firebase-functions firebase-admin
pip install torch torchvision
pip install segment-anything
pip install opencv-python pillow numpy
pip install insightface onnxruntime
"""

from firebase_functions import https_fn
from firebase_admin import initialize_app, storage
import logging
import numpy as np
from typing import List, Dict, Any
import cv2
from PIL import Image
import io

# Firebase 초기화
initialize_app()

# 로깅 설정
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)


class ImageProcessor:
    """
    이미지 처리 파이프라인 클래스

    처리 단계:
    1. 이미지 다운로드
    2. 인물 세그멘테이션 (SAM)
    3. 얼굴 인식 및 필터링
    4. 마스크 생성
    5. 인페인팅 (LaMa)
    6. 결과 업로드
    """

    def __init__(self):
        # 모델 초기화는 첫 호출 시 수행 (Cold Start 최적화)
        self.sam_model = None
        self.face_model = None
        self.inpainting_model = None

    def load_models(self):
        """
        AI 모델들을 메모리에 로드합니다
        첫 호출 시에만 실행되며, 이후 재사용됨 (Cold Start 방지)
        """
        if self.sam_model is None:
            logger.info("SAM 모델 로딩 중...")
            # TODO: SAM 모델 로드
            # from segment_anything import sam_model_registry, SamPredictor
            # self.sam_model = sam_model_registry["vit_b"](checkpoint="sam_vit_b.pth")
            pass

        if self.face_model is None:
            logger.info("얼굴 인식 모델 로딩 중...")
            # TODO: InsightFace 모델 로드
            # import insightface
            # self.face_model = insightface.app.FaceAnalysis()
            # self.face_model.prepare(ctx_id=0)
            pass

        if self.inpainting_model is None:
            logger.info("인페인팅 모델 로딩 중...")
            # TODO: LaMa 모델 로드
            pass

    def download_image_from_storage(self, image_url: str) -> np.ndarray:
        """
        Firebase Storage에서 이미지 다운로드

        Args:
            image_url: Storage 다운로드 URL

        Returns:
            이미지 numpy array (OpenCV 형식)
        """
        try:
            # Storage에서 이미지 다운로드
            bucket = storage.bucket()

            # URL에서 경로 추출
            # gs://bucket-name/path/to/image.jpg
            blob_name = image_url.split(f"{bucket.name}/")[-1]
            blob = bucket.blob(blob_name)

            # 이미지 바이트로 다운로드
            image_bytes = blob.download_as_bytes()

            # Numpy array로 변환
            image = Image.open(io.BytesIO(image_bytes))
            image_np = np.array(image)

            # RGB -> BGR (OpenCV 형식)
            if len(image_np.shape) == 3 and image_np.shape[2] == 3:
                image_np = cv2.cvtColor(image_np, cv2.COLOR_RGB2BGR)

            logger.info(f"이미지 다운로드 완료: {image_np.shape}")
            return image_np

        except Exception as e:
            logger.error(f"이미지 다운로드 실패: {e}")
            raise

    def segment_people(self, image: np.ndarray) -> List[np.ndarray]:
        """
        이미지에서 모든 사람을 세그멘테이션합니다

        Args:
            image: 입력 이미지

        Returns:
            각 사람의 마스크 목록
        """
        # TODO: SAM 또는 Detectron2를 사용한 인물 세그멘테이션
        # 임시로 빈 리스트 반환
        logger.info("인물 세그멘테이션 수행 중...")

        # 실제 구현 예시:
        # masks = []
        # predictor = SamPredictor(self.sam_model)
        # predictor.set_image(image)
        # masks, _, _ = predictor.predict(...)

        return []

    def recognize_faces(
        self,
        image: np.ndarray,
        face_embeddings: List[List[float]]
    ) -> List[int]:
        """
        이미지에서 얼굴을 인식하고 등록된 얼굴과 비교합니다

        Args:
            image: 입력 이미지
            face_embeddings: 등록된 얼굴 임베딩 목록

        Returns:
            각 사람이 주인공인지 여부 (0: 제거 대상, 1: 유지)
        """
        # TODO: InsightFace를 사용한 얼굴 인식
        logger.info("얼굴 인식 수행 중...")

        # 실제 구현 예시:
        # faces = self.face_model.get(image)
        # for face in faces:
        #     embedding = face.embedding
        #     similarity = cosine_similarity(embedding, registered_embedding)
        #     if similarity > 0.7:
        #         # 주인공

        return []

    def create_mask(
        self,
        image_shape: tuple,
        person_masks: List[np.ndarray],
        keep_indices: List[int]
    ) -> np.ndarray:
        """
        제거할 사람들의 통합 마스크를 생성합니다

        Args:
            image_shape: 이미지 크기
            person_masks: 각 사람의 마스크
            keep_indices: 유지할 사람 인덱스

        Returns:
            제거 영역 마스크 (0: 유지, 255: 제거)
        """
        mask = np.zeros(image_shape[:2], dtype=np.uint8)

        for idx, person_mask in enumerate(person_masks):
            if idx not in keep_indices:
                # 제거 대상인 사람을 마스크에 추가
                mask = cv2.bitwise_or(mask, person_mask)

        return mask

    def inpaint_image(self, image: np.ndarray, mask: np.ndarray) -> np.ndarray:
        """
        마스크 영역을 배경으로 채웁니다 (인페인팅)

        Args:
            image: 원본 이미지
            mask: 제거 영역 마스크

        Returns:
            인페인팅된 이미지
        """
        # TODO: LaMa 모델을 사용한 고품질 인페인팅
        # 임시로 OpenCV 기본 인페인팅 사용
        logger.info("인페인팅 수행 중...")

        result = cv2.inpaint(
            image,
            mask,
            inpaintRadius=3,
            flags=cv2.INPAINT_TELEA
        )

        return result

    def upload_result(self, image: np.ndarray, user_id: str) -> str:
        """
        처리된 이미지를 Storage에 업로드합니다

        Args:
            image: 처리된 이미지
            user_id: 사용자 ID

        Returns:
            업로드된 이미지의 다운로드 URL
        """
        try:
            # Numpy array -> JPEG 바이트
            is_success, buffer = cv2.imencode(".jpg", image, [cv2.IMWRITE_JPEG_QUALITY, 95])
            if not is_success:
                raise Exception("이미지 인코딩 실패")

            image_bytes = buffer.tobytes()

            # Storage에 업로드
            bucket = storage.bucket()
            blob_name = f"images/processed/{user_id}/{np.random.randint(1e9)}.jpg"
            blob = bucket.blob(blob_name)

            blob.upload_from_string(image_bytes, content_type="image/jpeg")

            # Public URL 생성 (또는 signed URL)
            blob.make_public()
            download_url = blob.public_url

            logger.info(f"이미지 업로드 완료: {download_url}")
            return download_url

        except Exception as e:
            logger.error(f"이미지 업로드 실패: {e}")
            raise


# 전역 프로세서 인스턴스 (재사용)
processor = ImageProcessor()


@https_fn.on_call()
def processImageRemovePeople(req: https_fn.CallableRequest) -> Dict[str, Any]:
    """
    사람 제거 이미지 처리 Cloud Function

    요청 데이터:
    - imageUrl: 원본 이미지 Storage URL
    - faceEmbeddings: 등록된 얼굴 임베딩 목록
    - timestamp: 요청 시간

    응답 데이터:
    - processedImageUrl: 처리된 이미지 URL
    - processingTimeMs: 처리 시간
    - status: 처리 상태
    """
    import time
    start_time = time.time()

    try:
        # 요청 데이터 파싱
        image_url = req.data.get("imageUrl")
        face_embeddings = req.data.get("faceEmbeddings", [])

        if not image_url:
            raise ValueError("imageUrl이 필요합니다")

        logger.info(f"처리 시작: {image_url}")

        # 모델 로드 (첫 호출 시에만)
        processor.load_models()

        # 1. 이미지 다운로드
        image = processor.download_image_from_storage(image_url)

        # 2. 인물 세그멘테이션
        person_masks = processor.segment_people(image)

        # 3. 얼굴 인식 및 필터링
        keep_indices = processor.recognize_faces(image, face_embeddings)

        # 4. 제거 마스크 생성
        removal_mask = processor.create_mask(image.shape, person_masks, keep_indices)

        # 5. 인페인팅
        result_image = processor.inpaint_image(image, removal_mask)

        # 6. 결과 업로드
        user_id = req.auth.uid if req.auth else "anonymous"
        processed_url = processor.upload_result(result_image, user_id)

        # 처리 시간 계산
        processing_time_ms = int((time.time() - start_time) * 1000)

        logger.info(f"처리 완료: {processing_time_ms}ms")

        return {
            "processedImageUrl": processed_url,
            "processingTimeMs": processing_time_ms,
            "status": "completed"
        }

    except Exception as e:
        logger.error(f"처리 실패: {e}")
        return {
            "error": str(e),
            "status": "failed"
        }
