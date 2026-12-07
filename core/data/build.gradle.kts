plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "by.jadjer.etcu.core.data"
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
        // AppLogger читает BuildConfig.DEBUG своего модуля.
        buildConfig = true
    }
}

// BLE, демо-режим, сеть и локальные настройки.
dependencies {
    api(project(":core:model"))
    implementation(project(":core:resources"))
    // Запись истории телеметрии живёт в фиче, но собирается внутри BLE-менеджера.
    implementation(project(":feature:history"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinTest)
}
