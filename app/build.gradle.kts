import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

// Esta parte aplica Firebase solo si está el archivo google-services.json (no va a GitHub).
// Sin el archivo la app compila igual, pero avisa en pantalla que falta configurar Firebase.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

// Esta parte lee local.properties (no va a GitHub) para saber a qué BFF conectarse
val locales = Properties().apply {
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}
// Con "adb reverse tcp:8080 tcp:8080", el localhost del celular (o del emulador) llega al BFF del PC por el cable
val apiDebug = locales.getProperty("api.debug", "http://localhost:8080/api/")
val apiRelease = locales.getProperty("api.release", "https://emprendulce.cl/api/")

android {
    namespace = "cl.emprendulce.app"
    // Las librerías actuales (Compose, Coil, OkHttp) piden compilar con Android 37.2
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "cl.emprendulce.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_URL", "\"$apiDebug\"")
        }
        release {
            // La versión final siempre va por HTTPS y con el código reducido y ofuscado
            require(apiRelease.startsWith("https://")) { "api.release tiene que empezar con https://" }
            buildConfigField("String", "API_URL", "\"$apiRelease\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Las pruebas de pantallas (Robolectric) necesitan los recursos de la app (fuentes, íconos)
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // Android y Compose
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.splash)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.navigation)
    implementation(libs.androidx.datastore)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    // Firebase Auth (la misma cuenta que en la web)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.messaging)   // avisos al celular (Firebase Cloud Messaging, gratis)
    implementation(libs.coroutines.play)

    // Conexión con el BFF
    implementation(libs.okhttp)
    implementation(libs.retrofit)
    implementation(libs.retrofit.serialization)
    implementation(libs.serialization.json)

    // Imágenes y avatares SVG
    implementation(libs.coil.compose)
    implementation(libs.coil.svg)
    implementation(libs.coil.red)    // Coil 3 necesita este módulo para bajar fotos por internet (sin él no carga ninguna)

    // Pruebas: unitarias y capturas de cada pantalla (Robolectric + Roborazzi, sin emulador)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    debugImplementation(libs.compose.ui.test.manifest)
}
