import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
    id("com.google.gms.google-services")
    id("kotlin-parcelize")
    alias(libs.plugins.kotlin.serialization)
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(FileInputStream(localPropertiesFile))
}

/** Valor de build: `-PCLAVE=…` o variable de entorno (CI) y, si no, local.properties. Nunca datos de sesión. */
fun buildProperty(key: String): String? =
    providers.gradleProperty(key).orNull?.takeIf { it.isNotBlank() }
        ?: providers.environmentVariable(key).orNull?.takeIf { it.isNotBlank() }
        ?: localProperties.getProperty(key)?.takeIf { it.isNotBlank() }

fun localProperty(key: String, default: String): String = buildProperty(key) ?: default

// Firma de release con la llave de subida de Google Play (README → "Release"). Sin las cuatro claves el AAB sale sin firmar.
val releaseSigning = listOf("RELEASE_STORE_FILE", "RELEASE_STORE_PASSWORD", "RELEASE_KEY_ALIAS", "RELEASE_KEY_PASSWORD")
    .associateWith(::buildProperty)
val hasReleaseSigning = releaseSigning.values.all { it != null }
val prodBaseUrl = buildProperty("BASE_URL_PROD")

fun String.asBuildConfigString() = "\"${replace("\\", "\\\\").replace("\"", "\\\"")}\""

android {
    namespace = "jsapps.qr.lector"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "jsapps.qr.lector"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField(
            "String", "MAP_STYLE_URL",
            localProperty("MAP_STYLE_URL", "https://tiles.openfreemap.org/styles/liberty").asBuildConfigString()
        )

        // Funciones heredadas (QR, versión, pasajeros) que se conectarán en versiones futuras.
        buildConfigField("String", "LEGACY_BASE_URL", localProperty("apiUrl", "https://default.url/").asBuildConfigString())
        buildConfigField(
            "String", "STORE_URL",
            localProperty("storeUrl", "https://play.google.com/store/apps/details?id=jsapps.qr.lector").asBuildConfigString()
        )
        buildConfigField("String", "APP_VERSION", localProperty("appVersion", "1.0").asBuildConfigString())
    }

    flavorDimensions += "env"
    productFlavors {
        create("dev") {
            dimension = "env"
            versionNameSuffix = "-dev"
            buildConfigField("String", "BASE_URL", localProperty("BASE_URL_DEV", "http://10.0.2.2:8020/").asBuildConfigString())
            buildConfigField("boolean", "ALLOW_SERVER_URL_OVERRIDE", "true")
        }
        create("prod") {
            dimension = "env"
            // Sin BASE_URL_PROD compila (para pruebas y lint), pero el release de prod no: ver checkProdReleaseConfig.
            buildConfigField("String", "BASE_URL", (prodBaseUrl ?: "https://servidor.invalid/").asBuildConfigString())
            buildConfigField("boolean", "ALLOW_SERVER_URL_OVERRIDE", "false")
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseSigning.getValue("RELEASE_STORE_FILE")!!)
                storePassword = releaseSigning.getValue("RELEASE_STORE_PASSWORD")
                keyAlias = releaseSigning.getValue("RELEASE_KEY_ALIAS")
                keyPassword = releaseSigning.getValue("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // R8 (ofuscación y reducción) y recursos sin uso fuera: §10 "Ofuscación R8/ProGuard en release".
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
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
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
    }
    sourceSets {
        // Esquemas exportados de Room: los usa MigrationTestHelper para probar cada migración.
        getByName("androidTest").assets.srcDir("$projectDir/schemas")
        // Las pruebas de migración en la JVM (Robolectric) leen los esquemas del classpath.
        getByName("test").resources.srcDir("$projectDir/schemas")
    }
}

/**
 * El release de producción no se arma con una URL de relleno ni sin HTTPS (§10: solo HTTPS en producción). Sin llave de
 * firma solo avisa: el AAB sirve para revisar, no para subir a Play.
 */
val checkProdReleaseConfig by tasks.registering {
    val url = prodBaseUrl
    val signed = hasReleaseSigning
    doLast {
        require(url != null && url.startsWith("https://") && !url.contains(".invalid")) {
            "BASE_URL_PROD debe ser la URL https del servidor de producción (local.properties, -PBASE_URL_PROD o variable de entorno)."
        }
        if (!signed) logger.warn("Release de prod SIN firmar: faltan RELEASE_STORE_FILE / RELEASE_STORE_PASSWORD / RELEASE_KEY_ALIAS / RELEASE_KEY_PASSWORD.")
    }
}
tasks.matching { it.name == "preProdReleaseBuild" }.configureEach { dependsOn(checkProdReleaseConfig) }

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.generateKotlin", "true")
}
configurations.all {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin") {
            useVersion("2.2.0")
        }
    }
}

dependencies {

    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.hilt.common)
    implementation(libs.androidx.hilt.work)
    implementation(libs.play.services.location)
    val cameraxVersion = "1.4.2"
    implementation("androidx.camera:camera-camera2:$cameraxVersion")
    implementation("androidx.camera:camera-lifecycle:$cameraxVersion")
    implementation("androidx.camera:camera-view:$cameraxVersion")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("org.maplibre.gl:android-sdk:11.5.0")
    // ML Kit Barcode Scanning
    implementation("com.google.mlkit:barcode-scanning:17.3.0")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.datastore)
    implementation(platform("com.google.firebase:firebase-bom:33.13.0"))
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-messaging")
    implementation("com.google.guava:guava:33.3.1-android")
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    //hilt
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    ksp(libs.hilt.compiler)
    ksp(libs.androidx.hilt.compiler)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    // Canal opcional de comandos (§5 de la API). org.json ya viene en Android.
    implementation(libs.socketio.client) {
        exclude(group = "org.json", module = "json")
    }
    //test
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.room.testing)
    testImplementation(libs.androidx.work.testing)
    // Pruebas de UI de Compose en la JVM con Robolectric (semántica / accesibilidad sin emulador).
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.room.testing)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
