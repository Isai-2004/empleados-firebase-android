// Archivo Gradle de nivel de proyecto
plugins {
    alias(libs.plugins.android.application) apply false
    // Plugin de Google Services: lee app/google-services.json
    alias(libs.plugins.google.services) apply false
    // Plugin de Crashlytics
    alias(libs.plugins.firebase.crashlytics) apply false
}
