plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.hw5"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.hw5"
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
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.google.code.gson:gson:2.10.1")
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}

configurations.configureEach {
    resolutionStrategy.force("androidx.customview:customview:1.1.0")
    resolutionStrategy.force("androidx.drawerlayout:drawerlayout:1.1.1")
}
