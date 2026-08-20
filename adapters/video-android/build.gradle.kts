plugins {
    id("reolink.android.library")
}

android {
    namespace = "com.reolinktv.adapter.video"
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.rtsp)
    implementation(libs.androidx.media3.ui)
    implementation(libs.kotlinx.coroutines.android)
}
