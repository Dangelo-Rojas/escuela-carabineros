plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "cl.duoc.escuelacarabineros"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "cl.duoc.escuelacarabineros"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Firma del APK de release (Parcial 4). El .jks vive en la raíz del repositorio.
    signingConfigs {
        create("release") {
            storeFile = rootProject.file("keystore/esfocar-release.jks")
            storePassword = "esfocar2026"
            keyAlias = "esfocar"
            keyPassword = "esfocar2026"
        }
    }

    buildTypes {
        // Reporte de cobertura de las pruebas unitarias (JaCoCo):
        // gradlew createDebugUnitTestCoverageReport -> app/build/reports/coverage/test/debug/index.html
        debug {
            enableUnitTestCoverage = true
        }
        release {
            // R8 desactivado: Gson lee los DTO de Retrofit por reflexión
            optimization {
                enable = false
            }
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // Íconos Material, ViewModel en Compose y navegación entre pantallas
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    // Persistencia local con Room (SQLite)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    // Retrofit + Gson + OkHttp: microservicios Spring Boot y API externa (Open-Meteo)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}