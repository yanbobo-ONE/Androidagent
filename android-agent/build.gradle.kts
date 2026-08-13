import java.security.KeyStore
import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

fun signingCertificateSha256(
    keyStoreFile: File?,
    storePassword: String?,
    keyAlias: String?,
): String {
    requireNotNull(keyStoreFile) { "Debug signing keystore is not configured" }
    require(keyStoreFile.isFile) { "Debug signing keystore does not exist" }
    require(!storePassword.isNullOrBlank()) { "Debug signing store password is not configured" }
    require(!keyAlias.isNullOrBlank()) { "Debug signing key alias is not configured" }

    val keyStore = KeyStore.getInstance(KeyStore.getDefaultType())
    keyStoreFile.inputStream().use { input ->
        keyStore.load(input, storePassword.toCharArray())
    }
    val certificate = requireNotNull(keyStore.getCertificate(keyAlias)) {
        "Debug signing certificate is not available"
    }
    return MessageDigest.getInstance("SHA-256")
        .digest(certificate.encoded)
        .joinToString("") { byte ->
            (byte.toInt() and 0xFF).toString(16).padStart(2, '0').uppercase()
        }
}

val signingCertificatePattern = Regex("[0-9A-F]{64}")
val releaseAllowedCertificateSha256 = providers
    .gradleProperty("FAKE_TICKET_ALLOWED_RELEASE_CERT_SHA256")
    .orNull
    ?.trim()
    ?.uppercase()

android {
    namespace = "com.yanbo.androidagent"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.yanbo.androidagent"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val debugSigningConfig = signingConfigs.getByName("debug")
    val debugAllowedCertificateSha256 = signingCertificateSha256(
        keyStoreFile = debugSigningConfig.storeFile,
        storePassword = debugSigningConfig.storePassword,
        keyAlias = debugSigningConfig.keyAlias,
    )

    buildTypes {
        debug {
            isMinifyEnabled = false
            buildConfigField(
                "String",
                "ALLOWED_FAKE_TICKET_SIGNING_CERT_SHA256",
                "\"$debugAllowedCertificateSha256\"",
            )
        }
        release {
            isMinifyEnabled = false
            buildConfigField(
                "String",
                "ALLOWED_FAKE_TICKET_SIGNING_CERT_SHA256",
                "\"${releaseAllowedCertificateSha256.orEmpty()}\"",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

tasks.configureEach {
    if (name == "preReleaseBuild") {
        doFirst {
            require(
                releaseAllowedCertificateSha256?.matches(signingCertificatePattern) == true
            ) {
                "FAKE_TICKET_ALLOWED_RELEASE_CERT_SHA256 must be an explicit 64-character SHA-256 value"
            }
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation("com.google.mlkit:text-recognition-chinese:16.0.1")

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.test:runner:1.6.2")
    testImplementation("androidx.test:rules:1.6.1")
    testImplementation("org.json:json:20231013")

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
    debugImplementation(libs.androidx.tracing)
}
