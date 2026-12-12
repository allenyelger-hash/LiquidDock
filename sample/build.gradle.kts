import java.io.StringReader
import java.util.Properties
import javax.inject.Inject
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.allenyelgerhash.liquiddock.sample"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.allenyelgerhash.liquiddock.sample"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Signed with the debug key so the release sample APK can be installed directly for preview.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    sourceSets.getByName("main").assets.srcDir(rootProject.file("third_party"))
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

abstract class SyncSampleMedia @Inject constructor(
    private val files: FileSystemOperations,
) : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val mediaFiles: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun sync() {
        val media = outputDirectory.get().dir("media").asFile
        files.sync {
            from(mediaFiles)
            into(media)
        }
        // AGP also needs a generated source directory when there are no input files.
        check(media.isDirectory || media.mkdirs()) { "Cannot create $media" }
    }
}

val localProperties = providers.fileContents(rootProject.layout.projectDirectory.file("local.properties"))
    .asText.orNull
val sampleMediaPath = localProperties?.let {
    Properties().apply { load(StringReader(it)) }.getProperty("liquidDock.sampleMediaDir")
}?.takeIf { it.isNotBlank() }

val syncSampleMedia = tasks.register<SyncSampleMedia>("syncSampleMedia") {
    outputDirectory.set(layout.buildDirectory.dir("generated/sampleMedia"))
    if (sampleMediaPath != null) {
        val source = rootProject.file(sampleMediaPath)
        val extensions = setOf("mp4", "jpg", "jpeg", "png", "webp")
        mediaFiles.from(fileTree(source) {
            include { entry ->
                !entry.isDirectory && entry.relativePath.segments.size == 1 &&
                    entry.file.extension.lowercase() in extensions
            }
        })
    }
}

androidComponents.onVariants { variant ->
    variant.sources.assets?.addGeneratedSourceDirectory(syncSampleMedia, SyncSampleMedia::outputDirectory)
}

dependencies {
    implementation(project(":liquid-dock"))
    implementation(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
}
