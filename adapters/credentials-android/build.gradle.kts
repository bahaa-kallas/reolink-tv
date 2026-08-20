plugins {
    id("reolink.android.library")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.reolinktv.adapter.credentials"
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)
}
