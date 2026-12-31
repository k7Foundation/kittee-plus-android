import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Ключ подписи релизных APK не хранится в репозитории: в CI он приходит из
// GitHub Secrets (KITTEE_RELEASE_*), локально — из keystore.properties в корне
// проекта (файл в .gitignore) или переменных окружения KITTEE_KEYSTORE_*.
val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}

fun signingValue(envName: String, propName: String): String? =
    System.getenv(envName)?.takeIf { it.isNotBlank() }
        ?: keystoreProps.getProperty(propName)?.takeIf { it.isNotBlank() }

val releaseStoreFilePath = signingValue("KITTEE_KEYSTORE_FILE", "storeFile")
val releaseStorePassword = signingValue("KITTEE_KEYSTORE_PASSWORD", "storePassword")
val releaseKeyAlias = signingValue("KITTEE_KEY_ALIAS", "keyAlias")
val releaseKeyPassword = signingValue("KITTEE_KEY_PASSWORD", "keyPassword")
val releaseStoreFile = releaseStoreFilePath?.let { rootProject.file(it) }
val hasReleaseSigning = releaseStoreFile?.isFile == true &&
    releaseStorePassword != null && releaseKeyAlias != null && releaseKeyPassword != null

android {
    namespace = "ru.kittee.plus"
    compileSdk {
        version = release(37)
    }

    val releaseTag = (project.findProperty("kitteeReleaseTag") as String?)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: "dev"

    defaultConfig {
        applicationId = "ru.kittee.plus"
        minSdk = 31
        targetSdk = 37
        versionCode = providers.gradleProperty("kitteeVersionCode").orNull?.toInt() ?: 1
        versionName = if (releaseTag == "dev") "1.0" else releaseTag.removePrefix("v")

        buildConfigField("String", "RELEASE_TAG", "\"${releaseTag.replace("\\", "\\\\").replace("\"", "\\\"")}\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    androidResources {
        // Noto 3D Emoji и вариативные шрифты подключаются из assets через Font.Builder.
        noCompress += "ttf"
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
