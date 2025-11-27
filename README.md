# BlurCamera - AI 기반 선택적 인물 제거 카메라

관광지나 공공장소에서 원하는 사람만 남기고 다른 사람들을 자동으로 제거한 사진을 촬영할 수 있는 AI 카메라 앱입니다.

## 📱 주요 기능

### 1. 실시간 라이브 뷰
- 카메라에 비치는 사람들을 실시간으로 인식
- 주인공(등록된 사람)은 초록색 테두리로 표시
- 다른 사람들은 빨간색 테두리로 표시 (제거 대상)

### 2. 주인공 등록
- 얼굴을 등록하여 사진에 남길 사람 지정
- 다중 주인공 지원 (여러 명 등록 가능)

### 3. AI 자동 처리
- 촬영 후 서버에서 AI가 자동으로 처리
- 주인공 외 인물 자동 제거
- 제거된 영역을 자연스러운 배경으로 복원 (인페인팅)

### 4. Before/After 비교
- 원본과 처리된 사진 비교 기능
- 슬라이더로 쉽게 비교 가능

## 🏗️ 기술 스택

### Android 앱
- **언어**: Kotlin
- **최소 SDK**: 24 (Android 7.0)
- **타겟 SDK**: 34 (Android 14)
- **카메라**: CameraX (Apache 2.0)
- **얼굴 인식**: Google ML Kit (Apache 2.0)
- **UI**: Material Design 3

### 백엔드
- **플랫폼**: Firebase (Apache 2.0)
  - Firebase Authentication (사용자 인증)
  - Firebase Storage (이미지 저장)
  - Firebase Firestore (메타데이터)
  - Cloud Functions (AI 처리)

### AI 모델 (Cloud Functions)
- **언어**: Python
- **세그멘테이션**: Segment Anything Model (SAM) - Apache 2.0
- **얼굴 인식**: InsightFace - MIT License
- **인페인팅**: LaMa (Large Mask Inpainting) - Apache 2.0

## 🚀 시작하기

### 1. Firebase 프로젝트 설정

1. [Firebase Console](https://console.firebase.google.com/)에서 새 프로젝트 생성
2. Android 앱 추가
   - 패키지 이름: `com.example.blurcamera`
3. `google-services.json` 파일 다운로드
4. `app/` 폴더에 `google-services.json` 배치

### 2. Firebase Services 활성화

Firebase Console에서 다음 서비스를 활성화하세요:

- **Authentication**
  - 익명 로그인 활성화
- **Storage**
  - 기본 버킷 생성
  - 규칙 설정 (개발 모드):
    ```
    rules_version = '2';
    service firebase.storage {
      match /b/{bucket}/o {
        match /{allPaths=**} {
          allow read, write: if request.auth != null;
        }
      }
    }
    ```
- **Firestore**
  - 데이터베이스 생성 (테스트 모드)
- **Functions**
  - Blaze 요금제 업그레이드 필요 (무료 할당량 초과 시 과금)

### 3. Cloud Functions 배포

```bash
cd functions

# Python 가상환경 생성
python -m venv venv
source venv/bin/activate  # Windows: venv\Scripts\activate

# 의존성 설치
pip install -r requirements.txt

# Firebase CLI 설치 (없는 경우)
npm install -g firebase-tools

# Firebase 로그인
firebase login

# Functions 배포
firebase deploy --only functions
```

### 4. Android 앱 빌드

1. Android Studio에서 프로젝트 열기
2. Gradle Sync 실행
3. 빌드 및 실행

```bash
# 또는 명령줄에서
./gradlew assembleDebug
```

## 📁 프로젝트 구조

```
blurcamera/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/blurcamera/
│   │   │   ├── MainActivity.kt              # 메인 액티비티
│   │   │   ├── camera/
│   │   │   │   └── CameraManager.kt         # CameraX 관리
│   │   │   ├── ml/
│   │   │   │   ├── FaceDetector.kt          # ML Kit 얼굴 탐지
│   │   │   │   └── FaceComparator.kt        # 얼굴 비교
│   │   │   ├── data/
│   │   │   │   ├── models/                  # 데이터 모델
│   │   │   │   └── firebase/                # Firebase 서비스
│   │   │   │       ├── FirebaseStorageManager.kt
│   │   │   │       └── AIProcessingService.kt
│   │   │   └── ui/
│   │   │       └── views/
│   │   │           └── FaceOverlayView.kt   # 얼굴 오버레이 뷰
│   │   └── res/
│   │       └── layout/
│   │           └── activity_main.xml        # 메인 레이아웃
│   └── build.gradle.kts                     # 앱 빌드 설정
├── functions/
│   ├── main.py                              # Cloud Functions 코드
│   └── requirements.txt                     # Python 의존성
├── OPENSOURCE_LICENSES.md                   # 오픈소스 라이선스 정보
└── README.md                                # 이 파일
```

## 🔧 개발 로드맵

### MVP (현재)
- [x] 기본 카메라 기능
- [x] ML Kit 얼굴 탐지
- [x] 실시간 오버레이
- [x] Firebase 연동
- [x] 기본 AI 처리 파이프라인

### Phase 2 (예정)
- [ ] 실제 사진 촬영 기능 완성
- [ ] SAM 모델 통합
- [ ] LaMa 인페인팅 통합
- [ ] 결과 비교 화면
- [ ] 갤러리 기능

### Phase 3 (향후)
- [ ] 다중 주인공 지원 고도화
- [ ] 동영상 모드
- [ ] AR 프리뷰
- [ ] 배치 처리
- [ ] 클라우드 갤러리

## 📄 라이선스

이 프로젝트는 다음 오픈소스 라이브러리를 사용합니다 (모두 상업적 이용 가능):

- **Google ML Kit** - Apache 2.0
- **CameraX** - Apache 2.0
- **Firebase SDK** - Apache 2.0
- **Glide** - BSD, MIT, Apache 2.0
- **Kotlin Coroutines** - Apache 2.0
- **Segment Anything Model** - Apache 2.0
- **InsightFace** - MIT
- **LaMa** - Apache 2.0

자세한 라이선스 정보는 [OPENSOURCE_LICENSES.md](OPENSOURCE_LICENSES.md)를 참조하세요.

## 🤝 기여

이슈 및 풀 리퀘스트를 환영합니다!

## 📧 문의

프로젝트 관련 문의사항이 있으시면 이슈를 등록해주세요.

---

**주의사항:**
- Cloud Functions 사용 시 Firebase Blaze 요금제가 필요합니다
- AI 모델 처리는 GPU 인스턴스에서 실행되어 비용이 발생할 수 있습니다
- 개인정보 보호를 위해 얼굴 데이터는 로컬에만 저장하고 서버 전송을 최소화하세요
