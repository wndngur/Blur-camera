# 아키텍처 문서

## 시스템 아키텍처

```
┌─────────────────────────────────────────────────────────┐
│                    Android 앱                            │
├─────────────────────────────────────────────────────────┤
│                                                          │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │ MainActivity │  │ CameraManager│  │ FaceDetector │  │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘  │
│         │                 │                 │           │
│         └─────────────────┴─────────────────┘           │
│                           │                             │
│  ┌────────────────────────┴────────────────────────┐   │
│  │          Firebase SDK (Android)                  │   │
│  │  ┌──────────┐ ┌──────────┐ ┌────────────────┐  │   │
│  │  │ Auth     │ │ Storage  │ │ Functions      │  │   │
│  │  └──────────┘ └──────────┘ └────────────────┘  │   │
│  └──────────────────────┬───────────────────────────┘   │
└─────────────────────────┼───────────────────────────────┘
                          │ HTTPS
                          ▼
┌─────────────────────────────────────────────────────────┐
│                  Firebase Backend                        │
├─────────────────────────────────────────────────────────┤
│                                                          │
│  ┌──────────────────────────────────────────────────┐  │
│  │         Cloud Functions (Python)                  │  │
│  │  ┌──────────────────────────────────────────┐    │  │
│  │  │  processImageRemovePeople()              │    │  │
│  │  │    ├─ 이미지 다운로드                     │    │  │
│  │  │    ├─ SAM 세그멘테이션                    │    │  │
│  │  │    ├─ InsightFace 얼굴 인식              │    │  │
│  │  │    ├─ 마스크 생성                        │    │  │
│  │  │    ├─ LaMa 인페인팅                      │    │  │
│  │  │    └─ 결과 업로드                        │    │  │
│  │  └──────────────────────────────────────────┘    │  │
│  └──────────────────────────────────────────────────┘  │
│                                                          │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │ Storage      │  │ Firestore    │  │ Auth         │  │
│  │ (이미지 저장) │  │ (메타데이터)  │  │ (사용자 인증) │  │
│  └──────────────┘  └──────────────┘  └──────────────┘  │
└─────────────────────────────────────────────────────────┘
```

## 데이터 흐름

### 1. 주인공 등록 플로우

```
사용자 → [주인공 등록] 버튼 클릭
  ↓
MainActivity.registerMainSubject()
  ↓
현재 카메라 프레임 캡처
  ↓
FaceDetector.detectFaces(bitmap)
  ↓
얼굴 특징 추출 (FaceComparator.extractFeatures)
  ↓
로컬 저장 (registeredFaces 리스트)
  ↓
UI 업데이트 ("등록된 주인공: 1명")
```

### 2. 실시간 얼굴 탐지 플로우

```
CameraX 프리뷰 프레임
  ↓
ImageAnalysis (30fps)
  ↓
FaceDetector.detectFacesFromImage()
  ↓
FaceComparator.classifyFaces(faces, registeredFeatures)
  ├─ 주인공 얼굴 분류
  └─ 다른 사람 얼굴 분류
  ↓
FaceOverlayView.updateFaces(mainSubjects, otherPeople)
  ↓
Canvas에 오버레이 그리기
  ├─ 주인공: 초록색 테두리
  └─ 다른 사람: 빨간색 테두리 + 반투명 마스크
```

### 3. 사진 촬영 및 AI 처리 플로우

```
사용자 → [촬영] 버튼 클릭
  ↓
MainActivity.captureAndProcess()
  ↓
showLoading(true)  // 로딩 표시
  ↓
CameraManager.takePicture()  // 고해상도 촬영
  ↓
FirebaseStorageManager.uploadOriginalImage(bitmap, userId)
  ↓
Firebase Storage에 이미지 업로드
  ↓
imageUrl 받기
  ↓
AIProcessingService.processImage(imageUrl, faceEmbeddings)
  ↓
Cloud Functions 호출 (HTTPS Callable)
  ↓
┌────────────────────────────────────────────┐
│     Cloud Functions 처리 (Python)          │
├────────────────────────────────────────────┤
│ 1. Storage에서 이미지 다운로드              │
│ 2. SAM으로 모든 사람 세그멘테이션           │
│ 3. InsightFace로 각 사람의 얼굴 인식       │
│ 4. 주인공 임베딩과 비교 (코사인 유사도)     │
│ 5. 제거 대상 마스크 생성                   │
│ 6. LaMa로 인페인팅 수행                    │
│ 7. 결과 이미지 Storage에 업로드            │
│ 8. processedImageUrl 반환                  │
└────────────────────────────────────────────┘
  ↓
ProcessingResult 반환
  ↓
showLoading(false)  // 로딩 숨김
  ↓
결과 화면으로 이동 (Before/After 비교)
```

## 코드 구조

### Android 앱 패키지 구조

```
com.example.blurcamera/
├── MainActivity.kt                    # 메인 화면
├── camera/
│   └── CameraManager.kt              # CameraX 래퍼
├── ml/
│   ├── FaceDetector.kt               # ML Kit 얼굴 탐지
│   └── FaceComparator.kt             # 얼굴 비교 로직
├── data/
│   ├── models/
│   │   ├── ProcessingResult.kt      # 처리 결과 데이터 클래스
│   │   └── RegisteredFace.kt        # 등록된 얼굴 데이터 클래스
│   └── firebase/
│       ├── FirebaseStorageManager.kt # Storage 업로드/다운로드
│       └── AIProcessingService.kt    # Cloud Functions 호출
└── ui/
    └── views/
        └── FaceOverlayView.kt        # 얼굴 오버레이 커스텀 뷰
```

### 클래스 다이어그램

```
┌──────────────────┐
│  MainActivity    │
├──────────────────┤
│ - cameraManager  │───┐
│ - faceDetector   │───┼─┐
│ - faceComparator │───┼─┼─┐
│ - storageManager │───┼─┼─┼─┐
│ - aiService      │───┼─┼─┼─┼─┐
├──────────────────┤   │ │ │ │ │
│ + onCreate()     │   │ │ │ │ │
│ + startCamera()  │   │ │ │ │ │
│ + onFaceDetected()│  │ │ │ │ │
│ + capturePhoto() │   │ │ │ │ │
└──────────────────┘   │ │ │ │ │
                       │ │ │ │ │
       ┌───────────────┘ │ │ │ │
       │                 │ │ │ │
┌──────▼──────────┐      │ │ │ │
│ CameraManager   │      │ │ │ │
├─────────────────┤      │ │ │ │
│ + startCamera() │      │ │ │ │
│ + takePicture() │      │ │ │ │
│ + toggleFlash() │      │ │ │ │
└─────────────────┘      │ │ │ │
                         │ │ │ │
         ┌───────────────┘ │ │ │
         │                 │ │ │
┌────────▼────────┐        │ │ │
│  FaceDetector   │        │ │ │
├─────────────────┤        │ │ │
│ + detectFaces() │        │ │ │
└─────────────────┘        │ │ │
                           │ │ │
           ┌───────────────┘ │ │
           │                 │ │
┌──────────▼─────────┐       │ │
│  FaceComparator    │       │ │
├────────────────────┤       │ │
│ + classifyFaces()  │       │ │
│ + calculateSimilar()│      │ │
└────────────────────┘       │ │
                             │ │
             ┌───────────────┘ │
             │                 │
┌────────────▼───────────┐     │
│ FirebaseStorageManager │     │
├────────────────────────┤     │
│ + uploadOriginal()     │     │
│ + uploadProcessed()    │     │
└────────────────────────┘     │
                               │
               ┌───────────────┘
               │
┌──────────────▼──────────┐
│  AIProcessingService    │
├─────────────────────────┤
│ + processImage()        │
│ + checkStatus()         │
└─────────────────────────┘
```

## 기술 선택 이유

### CameraX
- **장점**: 간단한 API, 라이프사이클 자동 관리, 다양한 디바이스 호환성
- **대안**: Camera2 API (더 복잡하지만 세밀한 제어 가능)

### ML Kit
- **장점**: 경량, 빠른 속도, 무료, 온디바이스 처리
- **대안**: FaceNet (더 정확하지만 무겁고 느림)
- **한계**: 단순한 기하학적 비교만 가능, 복잡한 얼굴 인식은 서버에서 처리

### Firebase
- **장점**: 빠른 개발, 관리형 서비스, 스케일링 자동, 무료 할당량
- **대안**: AWS, GCP (더 유연하지만 설정 복잡)

### SAM (Segment Anything Model)
- **장점**: 최신 세그멘테이션 모델, 높은 정확도, Apache 2.0 라이선스
- **대안**: Mask R-CNN, DeepLab (SAM보다 성능 낮음)

### LaMa (Large Mask Inpainting)
- **장점**: 대형 영역 인페인팅에 강함, 빠른 속도
- **대안**: Stable Diffusion Inpainting (더 고품질이지만 느림)

## 성능 최적화

### 온디바이스 최적화
1. **얼굴 탐지 프레임 스킵**: 30fps → 15fps로 감소
2. **이미지 다운샘플링**: 실시간 처리는 640x480으로
3. **백그라운드 스레드**: 카메라 실행기 분리

### 서버 최적화
1. **모델 캐싱**: 첫 호출 시 모델 로드 후 메모리 유지
2. **배치 처리**: 여러 이미지 동시 처리
3. **해상도 제한**: 최대 1080p로 제한
4. **타임아웃 설정**: 60초 내 처리 완료

### 네트워크 최적화
1. **이미지 압축**: JPEG 90% 품질
2. **델타 업로드**: 변경된 부분만 전송 (추후)
3. **CDN 사용**: Firebase Storage의 자동 CDN

## 보안 고려사항

### 클라이언트 보안
- 얼굴 데이터 로컬 저장 (SharedPreferences 암호화)
- API 키 난독화 (ProGuard/R8)
- HTTPS 통신 강제

### 서버 보안
- Firebase Authentication 필수
- Storage 규칙: 인증된 사용자만 접근
- Functions 호출: 인증 토큰 검증
- 입력 데이터 검증 (이미지 크기, 형식 등)

### 개인정보 보호
- 얼굴 원본 이미지는 서버 전송 최소화
- 임베딩 벡터만 전송 (역변환 불가능)
- 처리 후 서버에서 이미지 자동 삭제 (7일 후)
- GDPR 준수: 사용자 데이터 삭제 기능

## 확장 가능성

### 수평 확장
- Cloud Functions 자동 스케일링
- Firebase Storage 무제한 용량

### 기능 확장
1. **동영상 모드**: Frame-by-frame 처리
2. **AR 프리뷰**: 실시간 인페인팅 미리보기
3. **배치 처리**: 여러 사진 동시 처리
4. **클라우드 갤러리**: 자동 백업 및 동기화
5. **AI 업그레이드**: Stable Diffusion 통합

## 테스트 전략

### 단위 테스트
- `FaceComparatorTest`: 유사도 계산 검증
- `FirebaseStorageManagerTest`: 업로드/다운로드 테스트

### 통합 테스트
- 카메라 → 탐지 → 오버레이 플로우
- 촬영 → 업로드 → 처리 → 다운로드 플로우

### UI 테스트
- Espresso: 버튼 클릭, 권한 요청 등

### 성능 테스트
- 메모리 사용량 모니터링
- 프레임 드롭 측정
- 배터리 소모 측정

## 모니터링

### Firebase Analytics
- 사용자 행동 추적
- 기능 사용 빈도
- 전환율 측정

### Firebase Crashlytics
- 크래시 리포팅
- ANR(Application Not Responding) 추적

### Firebase Performance Monitoring
- 앱 시작 시간
- 화면 렌더링 시간
- 네트워크 요청 지연

### Cloud Functions 로그
- 처리 시간 측정
- 에러 로그
- 비용 추적
