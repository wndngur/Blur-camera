plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    // Firebase 사용을 위한 Google Services 플러그인
    id("com.google.gms.google-services")
}

android {
    namespace = "com.example.blurcamera"
    compileSdk = 36  // Android 15 (androidx.core 1.17.0 요구사항)

    defaultConfig {
        applicationId = "com.example.blurcamera"
        minSdk = 24  // Android 7.0 (ML Kit 최소 요구사항)
        targetSdk = 34  // 런타임 동작은 Android 14 기준 유지
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    // ViewBinding 활성화 (UI 코드 간소화)
    buildFeatures {
        viewBinding = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
}

dependencies {
    // AndroidX 기본 라이브러리
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")
    implementation("androidx.activity:activity-ktx:1.8.1")

    // Firebase BOM (Bill of Materials) - 버전 자동 관리
    implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
    implementation("com.google.firebase:firebase-auth-ktx")  // 사용자 인증
    implementation("com.google.firebase:firebase-storage-ktx")  // 이미지 저장소
    implementation("com.google.firebase:firebase-firestore-ktx")  // 데이터베이스
    implementation("com.google.firebase:firebase-functions-ktx")  // Cloud Functions 호출

    // CameraX - 카메라 기능 (Apache 2.0 라이선스)
    val cameraxVersion = "1.3.1"
    implementation("androidx.camera:camera-core:$cameraxVersion")
    implementation("androidx.camera:camera-camera2:$cameraxVersion")
    implementation("androidx.camera:camera-lifecycle:$cameraxVersion")
    implementation("androidx.camera:camera-view:$cameraxVersion")

    // Google ML Kit - 얼굴 인식 (Apache 2.0 라이선스)
    implementation("com.google.mlkit:face-detection:16.1.6")
    implementation("com.google.android.gms:play-services-mlkit-face-detection:17.1.0")

    // Image Processing
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    // Coroutines - 비동기 처리
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")

    // Glide - 이미지 로딩 라이브러리 (Apache 2.0)
    implementation("com.github.bumptech.glide:glide:4.16.0")

    // 테스트 라이브러리
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}

// Google Services 플러그인 적용 (dependencies 블록 뒤에 위치해야 함)
apply(plugin = "com.google.gms.google-services")