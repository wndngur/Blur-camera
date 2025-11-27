# google-services.json 인식 문제 해결

## 🔴 문제: google-services.json이 인식되지 않음

파일은 존재하지만 Gradle이 인식하지 못하는 경우

---

## ✅ 해결 방법

### 1단계: app/build.gradle.kts 수정

**파일 끝에 다음 코드 추가** (dependencies 블록 바로 뒤):

```kotlin
// Google Services 플러그인 적용 (dependencies 블록 뒤에 위치해야 함)
apply(plugin = "com.google.gms.google-services")
```

**전체 구조**:
```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("com.google.gms.google-services")  // ← 선언만
}

android {
    // ... 설정
}

dependencies {
    // ... 의존성
}

// ← 여기에 실제 적용!
apply(plugin = "com.google.gms.google-services")
```

---

### 2단계: Gradle 캐시 삭제 및 재빌드

```bash
# 프로젝트 폴더에서
./gradlew clean

# 또는
gradlew.bat clean
```

---

### 3단계: Gradle Sync

**Android Studio에서**:
1. File → Sync Project with Gradle Files
2. 또는 상단 알림 "Sync Now" 클릭

---

### 4단계: 빌드

```bash
./gradlew build

# 또는 Android Studio에서
# Build → Make Project (Ctrl+F9)
```

---

## 🔍 다른 원인일 경우

### 원인 1: 파일 위치 잘못됨

**확인**:
```bash
ls app/google-services.json
```

**올바른 위치**:
```
blurcamera/
├── app/
│   ├── google-services.json  ← 여기!
│   └── build.gradle.kts
└── build.gradle.kts
```

**잘못된 위치**:
```
blurcamera/
├── google-services.json  ← ❌ 여기 아님!
└── app/
```

---

### 원인 2: 파일 형식 오류

**확인**:
```bash
cat app/google-services.json | head -5
```

**올바른 형식**:
```json
{
  "project_info": {
    "project_number": "...",
    "project_id": "...",
```

JSON 문법 오류가 있으면 인식 안 됨.

---

### 원인 3: 플러그인 버전 문제

**루트 build.gradle.kts 확인**:
```kotlin
plugins {
    id("com.google.gms.google-services") version "4.4.0" apply false
}
```

버전을 명시해야 함!

---

### 원인 4: 패키지명 불일치

**google-services.json 내용**:
```json
{
  "client": [{
    "client_info": {
      "android_client_info": {
        "package_name": "com.example.blurcamera"  ← 이 값
      }
    }
  }]
}
```

**app/build.gradle.kts 내용**:
```kotlin
android {
    namespace = "com.example.blurcamera"  ← 이 값과 일치해야 함
    defaultConfig {
        applicationId = "com.example.blurcamera"  ← 이 값과도 일치
    }
}
```

---

## 🧹 완전 초기화 (최후의 수단)

모든 캐시 삭제:

```bash
# Windows
rmdir /s /q .gradle
rmdir /s /q build
rmdir /s /q app\build

# Mac/Linux
rm -rf .gradle build app/build

# 그 후
./gradlew clean build
```

---

## ✅ 성공 확인

빌드 성공 시:
```
> Task :app:processDebugGoogleServices
Parsing json file: C:\...\app\google-services.json  ← 이 메시지가 보이면 성공!
```

---

## 🚨 여전히 안 되면

**오류 메시지 전체**를 복사해서 알려주세요:

```
Build Output 또는 Gradle Console에서
빨간색 에러 메시지 전체 복사
```
