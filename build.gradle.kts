import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.Lint
import com.android.build.api.dsl.LibraryExtension

// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

/**
 * Единые правила Android Lint для всех модулей.
 *
 * Держим их в корне, а не в каждом `build.gradle.kts`: иначе `:app` и библиотеки
 * начинают расходиться в строгости, и о находках узнают только на релизе.
 */
fun Lint.applySharedLintConfig() {
    abortOnError = true
    checkReleaseBuilds = true
    // Зависимости проверяются в своих модулях — иначе одни и те же находки
    // дублируются в отчёте каждого потребителя.
    checkDependencies = false
    warningsAsErrors = false

    // Отключения ниже — осознанные; каждая пара «идентификатор — почему».
    disable += setOf(
        // Версии зависимостей ведутся вручную в gradle/libs.versions.toml и обновляются
        // отдельным коммитом вместе с проверкой сборки, поэтому «доступна новая версия»
        // в каждом прогоне — шум, а не находка.
        "GradleDependency",
        "AndroidGradlePluginVersion",
        "NewerVersionAvailable",
        // minSdk = 37: проверки «можно заменить на API из support-библиотеки» и «лишняя
        // проверка версии SDK» не имеют смысла, когда поддерживается единственная версия.
        "ObsoleteSdkInt",
    )
}

subprojects {
    plugins.withId("com.android.library") {
        extensions.configure<LibraryExtension>("android") {
            lint { applySharedLintConfig() }
        }
    }

    plugins.withId("com.android.application") {
        extensions.configure<ApplicationExtension>("android") {
            lint { applySharedLintConfig() }
        }
    }
}
