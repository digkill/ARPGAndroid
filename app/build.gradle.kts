plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    // KorGE3D плагин может требовать другую конфигурацию
    // Пока добавляем зависимости напрямую
}

android {
    namespace = "org.mediarise.arpg"
    compileSdk = 34

    defaultConfig {
        applicationId = "org.mediarise.arpg"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
        
    // NDK нужен для OpenGL/C++ движка (пока используем его, так как KorGE3D не настроен)
    ndk {
        abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
    }
        
        // externalNativeBuild {
        //     cmake {
        //         cppFlags += "-std=c++17"
        //         arguments += listOf("-DANDROID_STL=c++_shared")
        //     }
        // }
    }
    
    // CMake нужен для OpenGL/C++ движка (пока используем его)
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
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
        kotlinCompilerExtensionVersion = "1.5.4"
    }
    
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // Core Android
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")
    implementation("androidx.activity:activity-compose:1.8.2")
    
    // Compose
    implementation(platform("androidx.compose:compose-bom:2023.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    
    // Navigation
    implementation("androidx.navigation:navigation-compose:2.7.5")
    
    // ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.6.2")
    
    // KorGE3D - Kotlin Multiplatform 3D Game Engine
    // ВАЖНО: KorGE может использовать другой groupId или требовать специальную настройку проекта
    // Проверьте актуальную информацию на: https://github.com/korlibs/korge
    // 
    // Возможные варианты:
    // 1. KorGE может требовать Kotlin Multiplatform структуру проекта
    // 2. Может быть нужен другой groupId (например, com.soywiz.korge вместо com.soywiz.korlibs.korge)
    // 3. Может быть нужен специальный плагин или репозиторий
    //
    // ВРЕМЕННО ЗАКОММЕНТИРОВАНО - нужно найти правильный способ добавления зависимостей
    // val korgeVersion = "3.0.0"
    // implementation("com.soywiz.korlibs.korge:korge:$korgeVersion")
    // implementation("com.soywiz.korlibs.korge:korge-android:$korgeVersion")
    // implementation("com.soywiz.korlibs.korge:korge-3d:$korgeVersion")
    
    // TODO: Найти правильный способ добавления KorGE3D зависимостей
    // Возможно, нужно:
    // 1. Использовать другой groupId
    // 2. Добавить специальный репозиторий
    // 3. Использовать Kotlin Multiplatform структуру проекта
    // 4. Использовать другой 3D движок (например, Filament, Three.js для Android, или вернуться к OpenGL)
    
    // JSON parsing for glTF/GLB models (все еще нужен для парсинга)
    implementation("com.google.code.gson:gson:2.10.1")
    
    // ExoPlayer for video playback
    implementation("androidx.media3:media3-exoplayer:1.2.0")
    implementation("androidx.media3:media3-ui:1.2.0")
    implementation("androidx.media3:media3-common:1.2.0")
    
    // Note: For full GLB/glTF support, consider:
    // 1. Google Filament (https://github.com/google/filament) - full 3D engine with GLB support
    // 2. Convert FBX to GLB using Blender or other tools
    // 3. Use Assimp library via JNI for FBX support
    
    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    
    // Testing
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2023.10.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
