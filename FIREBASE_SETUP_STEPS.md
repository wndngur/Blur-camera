# Firebase google-services.json 다운로드 상세 가이드

## 🔥 방법 1: Firebase Console에서 직접 다운로드

### 1단계: Firebase Console 접속
```
https://console.firebase.google.com/
```

### 2단계: 프로젝트 선택
- 이미 만든 프로젝트 클릭 (BlurCamera 등)
- 없으면 새로 생성

### 3단계: 프로젝트 설정 열기
1. 왼쪽 상단 ⚙️ (톱니바퀴) 아이콘 클릭
2. **"프로젝트 설정"** 선택

### 4단계: Android 앱 찾기
"일반" 탭에서 아래로 스크롤하여 **"내 앱"** 섹션 찾기

**경우 1: Android 앱이 이미 있는 경우**
- Android 앱 카드에서 **"google-services.json 다운로드"** 버튼 클릭
- 파일 다운로드 완료

**경우 2: Android 앱이 없는 경우**
1. **"앱 추가"** 버튼 클릭
2. **Android 아이콘** (로봇) 선택
3. 아래 정보 입력:

   ```
   Android 패키지 이름: com.example.blurcamera
   앱 닉네임: BlurCamera (선택사항)
   디버그 서명 인증서 SHA-1: (비워두고 나중에 추가 가능)
   ```

4. **"앱 등록"** 클릭
5. **"google-services.json 다운로드"** 버튼 클릭

### 5단계: 파일 배치

다운로드한 파일을 프로젝트에 복사:

**Windows 명령 프롬프트:**
```cmd
copy "%USERPROFILE%\Downloads\google-services.json" "C:\Users\LG\AndroidStudioProjects\blurcamera\app\"
```

**PowerShell:**
```powershell
Copy-Item "$env:USERPROFILE\Downloads\google-services.json" "C:\Users\LG\AndroidStudioProjects\blurcamera\app\"
```

**파일 탐색기:**
1. 다운로드 폴더 열기: `C:\Users\LG\Downloads\`
2. `google-services.json` 파일 찾기
3. 복사 (Ctrl+C)
4. 프로젝트 app 폴더로 이동: `C:\Users\LG\AndroidStudioProjects\blurcamera\app\`
5. 붙여넣기 (Ctrl+V)

### 6단계: 파일 위치 확인

올바른 위치:
```
blurcamera/
├── app/
│   ├── google-services.json  ← 여기!
│   ├── build.gradle.kts
│   └── src/
└── build.gradle.kts
```

### 7단계: 확인

```bash
# Git Bash 또는 명령 프롬프트에서
ls app/google-services.json
```

파일이 보이면 성공! ✅

---

## 🔥 방법 2: 임시 테스트용 파일 생성 (개발용만)

⚠️ **주의**: 이 방법은 빌드 테스트용입니다. 실제 Firebase 기능은 작동하지 않습니다!

실제 Firebase 기능을 사용하려면 **방법 1**을 사용하세요.

임시 파일:
```json
{
  "project_info": {
    "project_number": "123456789012",
    "firebase_url": "https://blurcamera-test.firebaseio.com",
    "project_id": "blurcamera-test",
    "storage_bucket": "blurcamera-test.appspot.com"
  },
  "client": [
    {
      "client_info": {
        "mobilesdk_app_id": "1:123456789012:android:abcdef1234567890",
        "android_client_info": {
          "package_name": "com.example.blurcamera"
        }
      },
      "oauth_client": [],
      "api_key": [
        {
          "current_key": "AIzaSyDummy-Key-For-Testing-Only"
        }
      ],
      "services": {
        "appinvite_service": {
          "other_platform_oauth_client": []
        }
      }
    }
  ],
  "configuration_version": "1"
}
```

---

## ✅ 다음 단계

파일 배치 완료 후:
1. Android Studio Gradle Sync
2. 프로젝트 빌드
3. 앱 실행
