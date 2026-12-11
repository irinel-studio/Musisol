buildscript {
    dependencies {
        // O AGP 9 traz Kotlin embutido; isto fixa a versão usada.
        classpath(libs.kotlin.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose.compiler) apply false
}
