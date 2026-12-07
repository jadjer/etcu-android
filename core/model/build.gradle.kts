plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "by.jadjer.etcu.core.model"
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

    // Фейки репозиториев для тестов любого модуля.
    testFixtures {
        enable = true
    }
}

// Чистые модели телеметрии, интерфейсы репозиториев и Result-обёртки.
dependencies {
    // Контракты репозиториев отдают StateFlow, поэтому корутины нужны на уровне API.
    api(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.core.ktx)

    testFixturesImplementation(libs.androidx.lifecycle.runtime.ktx)

    testImplementation(libs.junit)
}
