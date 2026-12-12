import javax.imageio.ImageIO
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    `maven-publish`
}

group = "io.github.allenyelgerhash"
version = "0.1.0"

android {
    namespace = "io.github.allenyelgerhash.liquiddock"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }

    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

kotlin {
    explicitApi()
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = project.group.toString()
            artifactId = "liquid-dock"
            version = project.version.toString()

            afterEvaluate {
                from(components["release"])
            }

            pom {
                name.set("LiquidDock")
                description.set("A Jetpack Compose liquid-glass bottom navigation bar with independent page and label refraction.")
                url.set("https://github.com/allenyelger-hash/LiquidDock")
                licenses {
                    license {
                        name.set("The Apache License, Version 2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                    }
                }
                developers {
                    developer {
                        id.set("allenyelger-hash")
                        name.set("allenyelger-hash")
                        url.set("https://github.com/allenyelger-hash")
                    }
                }
                scm {
                    url.set("https://github.com/allenyelger-hash/LiquidDock")
                    connection.set("scm:git:git://github.com/allenyelger-hash/LiquidDock.git")
                    developerConnection.set("scm:git:ssh://git@github.com/allenyelger-hash/LiquidDock.git")
                }
            }
        }
    }
}

dependencies {
    api(platform(libs.compose.bom))
    api(libs.compose.ui)
    api(libs.compose.ui.graphics)
    api(libs.backdrop)
    implementation(libs.compose.animation)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.shapes)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test)
    androidTestImplementation(libs.activity.compose)
    androidTestImplementation(libs.compose.icons)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.compose.test.manifest)
}

// Instrumentation assertions finish before Gradle pulls files and uninstalls the APK.
tasks.register("verifyDockEvidence") {
    group = "verification"
    description = "Check the host artifacts from the last full debug optical evidence run."
    val connectedOutput = layout.buildDirectory.dir(
        "outputs/connected_android_test_additional_output/debugAndroidTest/connected",
    )
    inputs.dir(connectedOutput)
    mustRunAfter("connectedDebugAndroidTest")
    doLast {
        val devices = connectedOutput.get().asFile.listFiles { file -> file.isDirectory }.orEmpty()
        check(devices.isNotEmpty()) { "Run connectedDebugAndroidTest with dockEvidence=true first." }
        for (device in devices) {
            val evidence = device.resolve("dock-evidence")
            // Cover both the controlled shader fixture and the live-input fixture.
            for (name in listOf("m3-fold-sweep.png", "live-3-idle.png")) {
                val image = evidence.resolve(name)
                check(image.isFile && ImageIO.read(image) != null) { "Missing or unreadable PNG: $image" }
            }
            val metrics = evidence.resolve("m3-fold-metrics.csv")
            check(metrics.isFile && metrics.useLines { it.drop(1).any(String::isNotBlank) }) {
                "Missing optical measurements: $metrics"
            }
        }
    }
}
