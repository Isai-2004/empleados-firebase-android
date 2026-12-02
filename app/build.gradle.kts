// Archivo Gradle del módulo app
plugins {
    alias(libs.plugins.android.application)
    // Aplica el plugin de Google Services (procesa google-services.json)
    alias(libs.plugins.google.services)
    // Crashlytics (Tarea 3.2)
    alias(libs.plugins.firebase.crashlytics)
}

android {
    namespace = "com.ejemplo.empleados"
    compileSdk = 36

    defaultConfig {
        // IMPORTANTE: debe coincidir EXACTAMENTE con el nombre de paquete
        // registrado en la consola de Firebase (p. ej. com.sunombre.empleados).
        applicationId = "com.ejemplo.empleados"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    // Firebase con BoM
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.database)
    implementation(libs.firebase.auth)          // Inicio de sesión con correo y contraseña
    implementation(libs.firebase.messaging)     // Cloud Messaging (FCM)
    implementation(libs.firebase.crashlytics)   // Registro de fallos
    implementation(libs.firebase.analytics)     // Recomendado por Crashlytics (breadcrumbs)

    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.core)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.lifecycle.livedata)
    implementation(libs.material)
}
