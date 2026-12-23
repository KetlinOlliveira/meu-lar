// O AGP 9 já traz o Kotlin embutido. Declarar o plugin de Compose aqui
// alinha o Kotlin de todo o projeto à versão do catálogo (libs.versions.toml).
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.google.services) apply false
}
