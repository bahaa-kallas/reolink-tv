plugins {
    `kotlin-dsl`
}

group = "com.reolinktv.buildlogic"

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("reolinkJvmLibrary") {
            id = "reolink.jvm.library"
            implementationClass = "com.reolinktv.buildlogic.ReolinkJvmLibraryPlugin"
        }
        register("reolinkAndroidLibrary") {
            id = "reolink.android.library"
            implementationClass = "com.reolinktv.buildlogic.ReolinkAndroidLibraryPlugin"
        }
        register("reolinkAndroidApplication") {
            id = "reolink.android.application"
            implementationClass = "com.reolinktv.buildlogic.ReolinkAndroidApplicationPlugin"
        }
        register("reolinkCompose") {
            id = "reolink.compose"
            implementationClass = "com.reolinktv.buildlogic.ReolinkComposePlugin"
        }
    }
}
