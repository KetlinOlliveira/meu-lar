plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.ketlinolliveira.meular"
    // O Compose do BOM 2026.12 exige compilar contra a API 37.1 ou mais nova.
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.ketlinolliveira.meular"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    // Para testar com o Firebase Emulator no lugar do projeto de verdade (só no debug):
    // ./gradlew installDebug -Pmeular.emulador=true (e npm run emulador, dentro de firebase/)
    val emulador = providers.gradleProperty("meular.emulador").orNull == "true"
    // O app não vai para a Play Store: quem quiser instalar a versão de release no próprio celular
    // (para medir desempenho, por exemplo) assina com a chave de debug da máquina.
    // ./gradlew installRelease -Pmeular.releaseComChaveDebug=true
    val releaseComChaveDebug = providers.gradleProperty("meular.releaseComChaveDebug").orNull == "true"

    buildTypes {
        debug {
            buildConfigField("boolean", "USAR_EMULADOR", emulador.toString())
        }
        release {
            buildConfigField("boolean", "USAR_EMULADOR", "false")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (releaseComChaveDebug) signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    // Firebase pelo BoM: as versões dos módulos vêm todas dele.
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.serialization.json)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
