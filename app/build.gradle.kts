plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.xiuxian.npcglass"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.xiuxian.npcglass"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
}

dependencies {
    // 使用官方 BOM 统一管理所有 Compose 库版本
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    
    // 强制指定与 BOM 匹配的 material-ripple 版本，解决内部依赖冲突
    implementation("androidx.compose.material:material-ripple:1.6.8")
    
    implementation("androidx.activity:activity-compose:1.9.0")
}
