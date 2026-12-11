plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Chave Ãºnica do app. Fica fora do repositÃ³rio; a build recebe por variÃ¡veis de ambiente.
val keystorePath: String? = System.getenv("ANDROID_KEYSTORE_FILE")
val keystorePassword: String? = System.getenv("ANDROID_KEYSTORE_PASSWORD")

android {
    namespace = "com.playerdemusica.app"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.playerdemusica.app"
        minSdk = 31
        targetSdk = 37
        // Cresce a cada build, para o Android aceitar a atualizaÃ§Ã£o.
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toInt() ?: 1
        versionName = "0.6.0"
    }

    if (keystorePath != null) {
        val fixed = signingConfigs.create("fixed") {
            storeFile = file(keystorePath)
            storePassword = keystorePassword
            keyAlias = "playerdemusica"
            keyPassword = keystorePassword
        }
        // Vale para todo o projeto: debug, release e qualquer tipo criado depois.
        buildTypes.configureEach {
            signingConfig = fixed
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.animation)
    implementation(libs.compose.foundation)
    implementation(libs.haze)
    implementation(libs.haze.blur)
    implementation(libs.palette)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.room.runtime)
    ksp(libs.room.compiler)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.datastore.preferences)
    implementation(libs.taglib)
    implementation(libs.coroutines.guava)
    testImplementation(libs.junit)
    // O org.json do Android Ã© sÃ³ um esboÃ§o nos testes de JVM.
    testImplementation(libs.json)
}
