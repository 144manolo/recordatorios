plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val numeroCompilacion = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

android {
    namespace = "com.manolo.recordatorios"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.manolo.recordatorios"
        minSdk = 26
        targetSdk = 35
        versionCode = numeroCompilacion
        versionName = "0.1.$numeroCompilacion"
    }

    // Firma fija: así cada versión nueva se instala encima de la anterior sin perder datos.
    signingConfigs {
        create("fija") {
            storeFile = rootProject.file("firma/recordatorios.keystore")
            storePassword = "recordatorios"
            keyAlias = "recordatorios"
            keyPassword = "recordatorios"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("fija")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    // Lectura de texto en fotos, sin internet (modelo incluido en la app)
    implementation("com.google.mlkit:text-recognition:16.0.1")
}
