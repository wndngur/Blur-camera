# 상세 설정 가이드

## 1. Firebase 프로젝트 초기 설정

### 1.1 Firebase 프로젝트 생성

1. [Firebase Console](https://console.firebase.google.com/) 접속
2. "프로젝트 추가" 클릭
3. 프로젝트 이름 입력: `BlurCamera` (또는 원하는 이름)
4. Google Analytics 활성화 (선택 사항)
5. 프로젝트 생성 완료

### 1.2 Android 앱 등록

1. Firebase 프로젝트 대시보드에서 "Android 앱 추가" 클릭
2. 패키지 이름 입력: `com.example.blurcamera`
3. 앱 닉네임: `BlurCamera`
4. SHA-1 인증서 지문 입력 (선택, 나중에 추가 가능)
   ```bash
   # Debug 키스토어 SHA-1 확인
   keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
   ```
5. `google-services.json` 다운로드
6. 파일을 `app/` 폴더에 복사

### 1.3 Firebase Services 설정

#### Authentication
1. Authentication 메뉴 클릭
2. "시작하기" 클릭
3. "익명" 로그인 활성화
4. (선택) 추가 로그인 방법 설정 (Google, 이메일 등)

#### Cloud Storage
1. Storage 메뉴 클릭
2. "시작하기" 클릭
3. 보안 규칙 선택:
   ```
   rules_version = '2';
   service firebase.storage {
     match /b/{bucket}/o {
       match /{allPaths=**} {
         // 개발 단계: 인증된 사용자만 읽기/쓰기 가능
         allow read, write: if request.auth != null;
       }
     }
   }
   ```
4. Storage 위치 선택 (가까운 지역 선택, 예: asia-northeast3)

#### Cloud Firestore
1. Firestore Database 메뉴 클릭
2. "데이터베이스 만들기" 클릭
3. 보안 규칙 선택:
   ```
   rules_version = '2';
   service cloud.firestore {
     match /databases/{database}/documents {
       // 개발 단계: 인증된 사용자만 접근
       match /{document=**} {
         allow read, write: if request.auth != null;
       }
     }
   }
   ```
4. Firestore 위치 선택

#### Cloud Functions
1. Functions 메뉴 클릭
2. "시작하기" 클릭
3. **Blaze 요금제로 업그레이드** (무료 할당량 있음)
   - Cloud Functions는 Blaze 요금제에서만 사용 가능
   - 무료 할당량:
     - 호출: 200만 회/월
     - GB-초: 40만 GB-초/월
     - CPU-초: 20만 CPU-초/월

## 2. Cloud Functions 배포

### 2.1 Firebase CLI 설치

```bash
# Node.js 설치 필요 (https://nodejs.org/)

# Firebase CLI 설치
npm install -g firebase-tools

# 버전 확인
firebase --version
```

### 2.2 Firebase 프로젝트 초기화

```bash
cd C:\Users\LG\AndroidStudioProjects\blurcamera

# Firebase 로그인
firebase login

# Firebase 프로젝트 초기화 (이미 functions 폴더가 있으므로 스킵 가능)
# firebase init functions
```

### 2.3 Python 환경 설정

```bash
cd functions

# Python 가상환경 생성
python -m venv venv

# 가상환경 활성화
# Windows:
venv\Scripts\activate
# Mac/Linux:
# source venv/bin/activate

# 의존성 설치
pip install -r requirements.txt
```

### 2.4 Functions 배포

```bash
# functions 폴더에서
firebase deploy --only functions

# 특정 함수만 배포
firebase deploy --only functions:processImageRemovePeople
```

배포 완료 후 함수 URL이 표시됩니다:
```
✔  functions[processImageRemovePeople(us-central1)] Deployed
Function URL: https://us-central1-your-project.cloudfunctions.net/processImageRemovePeople
```

## 3. AI 모델 설정 (고급)

### 3.1 SAM (Segment Anything Model)

```bash
cd functions

# PyTorch 설치 (GPU 사용 권장)
pip install torch torchvision

# Segment Anything 설치
pip install git+https://github.com/facebookresearch/segment-anything.git

# SAM 체크포인트 다운로드
wget https://dl.fbaipublicfiles.com/segment_anything/sam_vit_b_01ec64.pth
# 또는 가벼운 모바일 버전
wget https://dl.fbaipublicfiles.com/segment_anything/sam_vit_h_4b8939.pth
```

### 3.2 InsightFace (얼굴 인식)

```bash
pip install insightface onnxruntime

# GPU 버전 (CUDA 필요)
# pip install onnxruntime-gpu
```

### 3.3 LaMa (인페인팅)

```bash
# LaMa 저장소 클론
git clone https://github.com/advimman/lama.git

cd lama

# 의존성 설치
pip install -r requirements.txt

# 사전 학습 모델 다운로드
curl -L $(yadisk-direct https://disk.yandex.ru/d/ouP6l8VJ0HpMZg) -o big-lama.zip
unzip big-lama.zip
```

## 4. Android 앱 빌드 설정

### 4.1 Gradle Sync

1. Android Studio에서 프로젝트 열기
2. 상단 알림에서 "Sync Now" 클릭
3. 의존성 다운로드 완료 대기

### 4.2 Firebase 설정 확인

`app/google-services.json` 파일이 있는지 확인:
```
app/
  google-services.json  ← 이 파일이 있어야 함
  build.gradle.kts
  src/
```

### 4.3 빌드 및 실행

```bash
# 명령줄에서 빌드
./gradlew assembleDebug

# APK 생성 위치
# app/build/outputs/apk/debug/app-debug.apk
```

또는 Android Studio에서:
1. 상단 메뉴: Build > Make Project
2. Run > Run 'app'

## 5. 권한 설정

앱 실행 시 다음 권한이 자동으로 요청됩니다:
- 카메라 (필수)
- 저장소 접근 (사진 저장용)

권한이 거부되면 앱이 정상 작동하지 않습니다.

## 6. 테스트

### 6.1 로컬 테스트

1. 앱 실행
2. 카메라 권한 허용
3. "주인공 등록" 버튼 클릭
4. 얼굴을 화면에 맞추고 등록
5. 다른 사람이 나오는 장면 촬영
6. AI 처리 대기 (5-10초)
7. 결과 확인

### 6.2 Firebase Console에서 확인

- **Storage**: 업로드된 이미지 확인
- **Functions**: 함수 실행 로그 확인
- **Firestore**: 메타데이터 확인

## 7. 트러블슈팅

### 문제: google-services.json 파일 없음
**해결**: Firebase Console에서 다시 다운로드 후 `app/` 폴더에 배치

### 문제: Gradle Sync 실패
**해결**:
```bash
# 캐시 삭제
./gradlew clean

# Gradle Wrapper 업데이트
./gradlew wrapper --gradle-version 8.2
```

### 문제: ML Kit 모델 다운로드 실패
**해결**:
- 인터넷 연결 확인
- Google Play Services 업데이트
- AndroidManifest.xml에 메타데이터 확인

### 문제: Cloud Functions 배포 실패
**해결**:
```bash
# Firebase 프로젝트 확인
firebase use --add

# 로그 확인
firebase functions:log
```

### 문제: 얼굴 탐지가 안됨
**해결**:
- 조명 확인 (너무 어두우면 탐지 어려움)
- 카메라 초점 확인
- 얼굴이 화면의 15% 이상 차지해야 함

## 8. 비용 관리

### Firebase 무료 할당량
- **Storage**: 5GB
- **Firestore**: 1GB 저장소, 50K 읽기/일
- **Functions**: 200만 호출/월

### 비용 절감 팁
1. 이미지 해상도 제한 (최대 1080p)
2. 압축 품질 조정 (JPEG 85-90%)
3. 불필요한 이미지 자동 삭제
4. 배치 처리 사용
5. Cloud Functions 타임아웃 설정 (최대 60초)

### 예상 비용 (월간 100명 사용자, 각 30장)
- Storage: ~$0.50
- Functions 실행: ~$2.00
- Firestore: ~$0.10
- **총계**: ~$2.60/월

## 9. 프로덕션 배포 체크리스트

- [ ] ProGuard/R8 활성화
- [ ] 서명된 APK 생성
- [ ] Firebase 보안 규칙 강화
- [ ] API 키 난독화
- [ ] 크래시 리포팅 설정 (Crashlytics)
- [ ] 성능 모니터링 설정
- [ ] 개인정보 처리방침 작성
- [ ] Google Play Store 등록

## 10. 추가 리소스

- [Firebase 문서](https://firebase.google.com/docs)
- [CameraX 가이드](https://developer.android.com/training/camerax)
- [ML Kit 문서](https://developers.google.com/ml-kit)
- [SAM GitHub](https://github.com/facebookresearch/segment-anything)
- [LaMa GitHub](https://github.com/advimman/lama)
