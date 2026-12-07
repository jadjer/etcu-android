plugins {
    alias(libs.plugins.android.library)
}

android {
    // Namespace не совпадает с пакетом кода: модуль содержит только ресурсы,
    // поэтому R-класс общий для всех UI-модулей и приложения.
    namespace = "by.jadjer.etcu.core.resources"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 37
    }
}
