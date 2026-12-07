plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "by.jadjer.etcu.features.notifications"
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
}

// Системные уведомления о предупреждениях телеметрии.
dependencies {
    api(project(":core:model"))
    implementation(project(":core:resources"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
}
