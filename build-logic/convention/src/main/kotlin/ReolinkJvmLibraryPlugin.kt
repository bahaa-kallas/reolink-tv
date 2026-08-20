package com.reolinktv.buildlogic

import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

/**
 * The JVM (language/toolchain) version used to COMPILE this project. JDK 25 is
 * the latest LTS; it is auto-provisioned by the Foojay toolchain resolver.
 */
private const val JVM_TOOLCHAIN = 25

/**
 * The bytecode target. Android's D8/R8 cannot consume Java 25 class files, so
 * we emit Java 17 bytecode (Android's recommended target) even though we
 * compile with a newer JDK.
 */
private const val JAVA_VERSION = 17

class ReolinkJvmLibraryPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.jvm")

            extensions.configure<KotlinJvmProjectExtension> {
                jvmToolchain(JVM_TOOLCHAIN)
            }

            extensions.configure<JavaPluginExtension> {
                sourceCompatibility = JavaVersion.toVersion(JAVA_VERSION)
                targetCompatibility = JavaVersion.toVersion(JAVA_VERSION)
            }

            tasks.withType<KotlinCompile>().configureEach {
                compilerOptions {
                    jvmTarget.set(JvmTarget.fromTarget(JAVA_VERSION.toString()))
                    optIn.add("kotlin.time.ExperimentalTime")
                }
            }

            tasks.withType<Test>().configureEach {
                useJUnitPlatform()
            }
        }
    }
}
