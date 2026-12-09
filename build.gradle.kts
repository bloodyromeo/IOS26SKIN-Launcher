import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import org.gradle.api.file.DirectoryProperty

plugins {
    id("com.android.library") version "9.4.1" apply false
    id("com.android.application") version "9.4.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}

abstract class PrepareLegalResources : DefaultTask() {
    @get:Input abstract val moduleName: Property<String>
    @get:InputFiles @get:PathSensitive(PathSensitivity.NONE)
    abstract val legalFiles: ConfigurableFileCollection
    @get:OutputDirectory abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun prepare() {
        val output = outputDirectory.get().asFile
        output.deleteRecursively()
        val target = output.resolve("META-INF/glasmio/${moduleName.get()}")
        target.mkdirs()
        legalFiles.forEach { source ->
            val destination = if (source.extension == "txt") target.resolve("licenses/${source.name}")
                else target.resolve(source.name)
            destination.parentFile.mkdirs()
            source.copyTo(destination, overwrite = true)
        }
    }
}

allprojects {
    group = providers.gradleProperty("GROUP").get()
    version = providers.gradleProperty("VERSION_NAME").get()
}

subprojects {
    plugins.withId("com.android.library") {
        val legalResources = tasks.register<PrepareLegalResources>("prepareLegalResources") {
            moduleName.set(project.name)
            legalFiles.from(rootProject.file("LICENSE"), rootProject.file("THIRD_PARTY_NOTICES.md"), rootProject.file("licenses/Apache-2.0.txt"))
            outputDirectory.set(layout.buildDirectory.dir("generated/legal-resources"))
        }
        configure<LibraryAndroidComponentsExtension> {
            onVariants(selector().all()) { variant ->
                variant.sources.resources?.addGeneratedSourceDirectory(
                    legalResources, PrepareLegalResources::outputDirectory,
                )
            }
        }
        configure<LibraryExtension> {
            compileSdk { version = release(37) { minorApiLevel = 1 } }
            defaultConfig { minSdk = 33 }
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_21
                targetCompatibility = JavaVersion.VERSION_21
            }
            buildFeatures { compose = true }
        }
    }
}
