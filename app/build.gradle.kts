plugins {
    id("reolink.android.application")
    id("reolink.compose")
}

android {
    namespace = "com.reolinktv.app"
    defaultConfig {
        applicationId = "com.reolinktv.app"
        // CI injects these at build time (see .github/workflows/ci.yml). The
        // fallbacks below are only for local developer builds and are never
        // used to produce a production release.
        versionCode = (project.findProperty("versionCode") as? String)?.toIntOrNull() ?: 1
        versionName = (project.findProperty("versionName") as? String) ?: "0.0.0"
    }
    buildFeatures {
        buildConfig = true
    }
    signingConfigs {
        create("release") {
            val keystoreFile =
                (project.findProperty("RELEASE_KEYSTORE_FILE") as? String)?.let { file(it) }
            val storePassword = project.findProperty("RELEASE_KEYSTORE_PASSWORD") as? String
            val keyAlias = project.findProperty("RELEASE_KEY_ALIAS") as? String
            val keyPassword = project.findProperty("RELEASE_KEY_PASSWORD") as? String
            if (keystoreFile != null && storePassword != null && keyAlias != null && keyPassword != null) {
                storeFile = keystoreFile
                this.storePassword = storePassword
                this.keyAlias = keyAlias
                this.keyPassword = keyPassword
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release").takeIf { it.storeFile != null }
        }
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":adapters:discovery-reolink"))
    implementation(project(":adapters:persistence-android"))
    implementation(project(":adapters:credentials-android"))
    implementation(project(":adapters:video-android"))
    implementation(project(":adapters:updates-github"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.media3.ui)
    implementation(libs.kotlinx.coroutines.android)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
