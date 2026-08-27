plugins {
    id("reolink.android.application")
    id("reolink.compose")
}

android {
    namespace = "com.reolinktv.app"
    defaultConfig {
        applicationId = "com.reolinktv.app"
        versionCode = 8
        versionName = "0.3.4"
    }
    buildFeatures {
        buildConfig = true
    }
    buildTypes {
        release {
            isMinifyEnabled = false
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
