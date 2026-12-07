plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "by.jadjer.etcu.features.ota"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 37
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Фейк OTA-репозитория для тестов фичи.
    testFixtures {
        enable = true
    }
}

// Обновление прошивки: экран, ViewModel, GitHub-репозиторий и DTO.
dependencies {
    api(project(":core:model"))

    implementation(project(":core:data"))
    implementation(project(":core:ui"))
    implementation(project(":core:resources"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.serialization.json)

    debugImplementation(libs.androidx.compose.ui.tooling)

    // Compose-плагин подключён ко всему модулю, поэтому runtime нужен и в фикстурах.
    testFixturesImplementation(platform(libs.androidx.compose.bom))
    testFixturesImplementation(libs.androidx.compose.runtime)
    testFixturesImplementation(project(":core:resources"))

    testImplementation(testFixtures(project(":core:model")))
    testImplementation(testFixtures(project(":feature:ota")))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
