plugins {
    alias(libs.plugins.android.application)
}

// 16.2 圖書管理「從」系統：獨立的 App，透過 ContentProvider 存取 :app 的資料庫
android {
    namespace = "com.example.hw5.client"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.hw5.client"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}

configurations.configureEach {
    resolutionStrategy.force("androidx.customview:customview:1.1.0")
    resolutionStrategy.force("androidx.drawerlayout:drawerlayout:1.1.1")
}
