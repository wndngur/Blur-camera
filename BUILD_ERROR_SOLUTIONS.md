# 빌드 오류 해결 가이드

현재 프로젝트에서 발생할 수 있는 빌드 오류와 해결 방법을 정리했습니다.

---

## 🔴 오류 1: google-services.json 파일 없음 (가장 흔한 오류)

### 오류 메시지
```
File google-services.json is missing. The Google Services Plugin cannot function without it.
```

또는

```
Could not find google-services.json
```

### 원인
Firebase 연동에 필요한 `google-services.json` 파일이 `app/` 폴더에 없음

### ✅ 해결 방법

#### 옵션 A: Firebase Console에서 다운로드

1. [Firebase Console](https://console.firebase.google.com/) 접속
2. 프로젝트 선택
3. 프로젝트 설정 (⚙️) 클릭
4. "일반" 탭에서 "내 앱" 섹션 찾기
5. Android 앱의 **"google-services.json 다운로드"** 클릭
6. 다운로드한 파일을 `app/` 폴더에 배치

```bash
# Windows
copy "%USERPROFILE%\Downloads\google-services.json" "C:\Users\LG\AndroidStudioProjects\blurcamera\app\"

# 확인
ls app/google-services.json
```

#### 옵션 B: 임시로 플러그인 비활성화 (테스트용)

Firebase 없이 일단 빌드만 하고 싶다면:

**app/build.gradle.kts** 수정:
```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    // 아래 줄 주석 처리
    // id("com.google.gms.google-services")
}
```

⚠️ 이 방법은 Firebase 기능을 사용할 수 없으므로 **임시 방편**입니다.

---

## 🔴 오류 2: Gradle Sync 실패

### 오류 메시지
```
Could not resolve all dependencies
```

또는

```
Plugin [id: 'com.google.gms.google-services', version: '4.4.0'] was not found
```

### ✅ 해결 방법

#### 방법 1: Gradle 캐시 삭제

```bash
# 프로젝트 루트에서
./gradlew clean

# 또는 Android Studio에서
# Build > Clean Project
```

#### 방법 2: Gradle Wrapper 재다운로드

```bash
# .gradle 폴더 삭제 후 재빌드
rm -rf ~/.gradle/caches/

# Gradle Sync 다시 실행
./gradlew --refresh-dependencies
```

#### 방법 3: build.gradle.kts 확인

**루트 build.gradle.kts**에 플러그인이 있는지 확인:

```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    // 이 줄이 있어야 함!
    id("com.google.gms.google-services") version "4.4.0" apply false
}
```

---

## 🔴 오류 3: compileSdk 버전 오류

### 오류 메시지
```
Failed to resolve: compileSdk
```

또는

```
Installed Build Tools revision X.X.X is corrupted
```

### ✅ 해결 방법

**app/build.gradle.kts** 수정:

기존 (오류):
```kotlin
compileSdk {
    version = release(36)  // ❌ 잘못된 형식
}
```

수정 후:
```kotlin
compileSdk = 34  // ✅ 올바른 형식
```

전체 수정:
```kotlin
android {
    namespace = "com.example.blurcamera"
    compileSdk = 34  // Android 14

    defaultConfig {
        applicationId = "com.example.blurcamera"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
}
```

---

## 🔴 오류 4: libs.plugins를 찾을 수 없음

### 오류 메시지
```
Unresolved reference: libs
```

### ✅ 해결 방법

`gradle/libs.versions.toml` 파일 생성 필요:

```bash
mkdir -p gradle
```

**gradle/libs.versions.toml** 생성:
```toml
[versions]
agp = "8.2.0"
kotlin = "1.9.20"

[libraries]
androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version = "1.12.0" }
androidx-appcompat = { group = "androidx.appcompat", name = "appcompat", version = "1.6.1" }
material = { group = "com.google.android.material", name = "material", version = "1.11.0" }
junit = { group = "junit", name = "junit", version = "4.13.2" }
androidx-junit = { group = "androidx.test.ext", name = "junit", version = "1.1.5" }
androidx-espresso-core = { group = "androidx.test.espresso", name = "espresso-core", version = "3.5.1" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
```

---

## 🔴 오류 5: ViewBinding 오류

### 오류 메시지
```
Unresolved reference: databinding
```

또는

```
ActivityMainBinding cannot be resolved
```

### ✅ 해결 방법

현재 코드는 ViewBinding을 사용하지 않고 `findViewById`를 사용하므로 문제없음.

만약 ViewBinding을 사용하려면:

**MainActivity.kt**:
```kotlin
// 기존 (findViewById 사용 - 현재 방식)
findViewById<View>(R.id.btnCapture).setOnClickListener { }

// ViewBinding 사용 (선택 사항)
// private lateinit var binding: ActivityMainBinding
// binding = ActivityMainBinding.inflate(layoutInflater)
```

---

## 🔴 오류 6: Manifest 오류

### 오류 메시지
```
Attribute application@theme value=(@style/Theme.BlurCamera) from AndroidManifest.xml is not found
```

### ✅ 해결 방법

테마 파일 확인:

```bash
ls app/src/main/res/values/themes.xml
```

**app/src/main/res/values/themes.xml** 확인:
```xml
<resources>
    <style name="Theme.BlurCamera" parent="Theme.Material3.DayNight.NoActionBar">
        <!-- 색상 설정 -->
    </style>
</resources>
```

없으면 생성 필요.

---

## 🔴 오류 7: Kotlin 버전 충돌

### 오류 메시지
```
The Kotlin Gradle plugin was loaded multiple times
```

### ✅ 해결 방법

**settings.gradle.kts** 확인:

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
```

---

## 🔴 오류 8: 인터넷 연결 오류

### 오류 메시지
```
Could not download [라이브러리]
```

### ✅ 해결 방법

1. 인터넷 연결 확인
2. VPN 사용 중이면 잠시 해제
3. Gradle을 오프라인 모드에서 온라인 모드로 변경:
   - Android Studio > Settings > Build, Execution, Deployment > Gradle
   - "Offline work" 체크 해제

---

## 🛠️ 종합 해결 순서 (모든 오류 대응)

### 1단계: google-services.json 배치
```bash
# Firebase Console에서 다운로드 후
copy "%USERPROFILE%\Downloads\google-services.json" "C:\Users\LG\AndroidStudioProjects\blurcamera\app\"
```

### 2단계: Gradle 파일 검증

**루트 build.gradle.kts**:
```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    id("com.google.gms.google-services") version "4.4.0" apply false
}
```

**app/build.gradle.kts**:
```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.example.blurcamera"
    compileSdk = 34  // ⚠️ 숫자로!

    defaultConfig {
        applicationId = "com.example.blurcamera"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        viewBinding = true
    }
}
```

### 3단계: Clean + Rebuild

```bash
# Android Studio에서
# 1. Build > Clean Project
# 2. Build > Rebuild Project

# 또는 명령줄
./gradlew clean build
```

### 4단계: Gradle Sync

Android Studio에서:
- File > Sync Project with Gradle Files
- 또는 상단 알림의 "Sync Now" 클릭

### 5단계: 인터넷 연결 확인

```bash
# Google Maven Repository 접근 테스트
ping maven.google.com
```

---

## 🚨 여전히 오류 발생 시

### 로그 확인

```bash
# Gradle 빌드 로그 자세히 보기
./gradlew build --stacktrace --info
```

### 캐시 완전 삭제

```bash
# Windows
rmdir /s /q .gradle
rmdir /s /q build
rmdir /s /q app\build

# 그 후
./gradlew clean build
```

### Android Studio 재시작

1. File > Invalidate Caches / Restart
2. "Invalidate and Restart" 선택

---

## ✅ 빌드 성공 확인

빌드가 성공하면 다음과 같은 메시지가 나타납니다:

```
BUILD SUCCESSFUL in 30s
45 actionable tasks: 45 executed
```

또는 Android Studio 하단:
```
Build: completed successfully in 30 sec
```

---

## 📞 추가 도움

빌드 오류가 계속되면 다음 정보를 함께 알려주세요:

1. **정확한 오류 메시지** (빨간 텍스트 전체)
2. **Android Studio 버전**
3. **JDK 버전** (`java -version`)
4. **Gradle 버전** (`./gradlew --version`)

---

## 💡 자주 발생하는 오류 우선순위

1. 🥇 **google-services.json 파일 없음** ← 90%
2. 🥈 **compileSdk 문법 오류**
3. 🥉 **Gradle 캐시 문제**
4. **인터넷 연결 문제**
5. **libs.versions.toml 없음**

대부분의 경우 **1번과 2번**만 해결하면 빌드 성공합니다!
