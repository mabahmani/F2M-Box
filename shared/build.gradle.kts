import java.io.File

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.kotlin.compose)
}

val generateF2mVersion by tasks.registering {
    val versionName = providers.gradleProperty("f2mVersionName")
    val versionCode = providers.gradleProperty("f2mVersionCode")
    val outFile =
        layout.buildDirectory.file("generated/f2mVersion/kotlin/com/mab/f2mbox/F2mVersion.kt")
    inputs.property("f2mVersionName", versionName)
    inputs.property("f2mVersionCode", versionCode)
    outputs.file(outFile)
    doLast {
        val file = outFile.get().asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            package com.mab.f2mbox

            /** Generated from gradle.properties — do not edit. */
            object F2mVersion {
                const val NAME: String = "${versionName.get()}"
                const val CODE: Int = ${versionCode.get()}
            }
            """.trimIndent() + "\n",
        )
    }
}

tasks.named("clean").configure {
    doFirst {
        delete(layout.buildDirectory.dir("generated/f2mVersion"))
    }
}

kotlin {
    android {
        namespace = "com.mab.f2mbox.shared"
        compileSdk = 37
        minSdk = 26
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }
    jvm {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(layout.buildDirectory.dir("generated/f2mVersion/kotlin"))
        }
        commonMain.dependencies {
            implementation(libs.okhttp)
            implementation(libs.jsoup)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.cmp.foundation)
            implementation(libs.cmp.material3)
            implementation(libs.cmp.material.icons.extended)
            implementation(libs.coil.compose)
        }
        androidMain.dependencies {
            implementation(libs.androidx.core.ktx)
            implementation(libs.coil.network.okhttp)
            implementation(libs.androidx.tv.material)
            implementation(libs.androidx.activity.compose)
        }
        jvmMain.dependencies {
            implementation(libs.coil.network.okhttp)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.junit)
        }
    }
    targets.configureEach {
        compilations.configureEach {
            compileTaskProvider.configure {
                dependsOn(generateF2mVersion)
            }
        }
    }
}