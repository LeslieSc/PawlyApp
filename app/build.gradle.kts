
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// API KEY DE GOOGLE MAPS
val localProperties = Properties().apply {
    val propertiesFile = rootProject.file("local.properties")

    if (propertiesFile.exists()) {
        propertiesFile.inputStream().use {
            load(it)
        }
    }
}

val mapsApiKey =
    localProperties.getProperty("MAPS_API_KEY") ?: ""

val pawlyGraphQlUrl = localProperties.getProperty("PAWLY_GRAPHQL_URL").orEmpty().trim()
fun buildConfigString(value: String): String = "\""
    .plus(value.replace("\\", "\\\\").replace("\"", "\\\""))
    .plus("\"")

android {
    namespace = "com.example.pawlyapp"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.pawlyapp"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"

        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
        buildConfigField("String", "PAWLY_GRAPHQL_URL", buildConfigString(pawlyGraphQlUrl))
    }

    buildTypes {
        debug {
            if (providers.gradleProperty("pawlyHealthQa").orNull == "true") {
                applicationIdSuffix = ".healthqa"
            }
            buildConfigField("String", "PAWLY_GRAPHQL_URL", buildConfigString(
                pawlyGraphQlUrl.ifBlank { "http://10.0.2.2:4000/" }
            ))
        }
        release {
            isMinifyEnabled = false

            proguardFiles(
                getDefaultProguardFile(
                    "proguard-android-optimize.txt"
                ),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {

    // DESUGARING
    coreLibraryDesugaring(
        "com.android.tools:desugar_jdk_libs:2.1.5"
    )
    implementation("org.osmdroid:osmdroid-android:6.1.20")
    // JETPACK COMPOSE
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.zxing.core)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)

    // ANDROIDX
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // LOTTIE - CAMBIOS DE TUS COMPANEROS
    implementation(libs.lottie.compose)

    // RETROFIT Y GSON
    testImplementation(libs.junit)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.google.code.gson:gson:2.10.1")

    // COIL
    implementation("io.coil-kt:coil-compose:2.7.0")

    // GOOGLE MAPS - TRACKER F04
    implementation("com.google.maps.android:maps-compose:8.6.0")


// Biometricos
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.security:security-crypto:1.1.0")
}
