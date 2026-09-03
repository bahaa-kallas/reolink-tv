plugins {
    id("reolink.jvm.library")
    `java-test-fixtures`
}

dependencies {
    testImplementation(libs.kotest.runner.junit5)
    testImplementation(libs.kotest.assertions.core)
}
