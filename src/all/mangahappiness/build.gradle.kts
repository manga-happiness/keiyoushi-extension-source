import io.github.keiyoushi.gradle.api.ContentWarning

plugins {
    alias(kei.plugins.extension)
}

keiyoushi {
    name = "Manga Happiness"
    // Raise it for every change to what the extension ships; publication refuses a changed build under the same code
    versionCode = 2
    // A server library may hold NSFW works
    contentWarning = ContentWarning.MIXED

    source {
        name = "Manga Happiness"
        lang = "all"
        // Metadata only: every request goes to the address set in the source settings
        baseUrl = "http://127.0.0.1:8080"
        // Never changes: the first 8 MD5 bytes of "manga happiness/all/1", big-endian, sign bit cleared
        id = 1883543231580039803L
    }
}

// The license texts ship inside the APK, under assets/licenses/
abstract class LicenseAssets : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val licenses: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        val target = outputDir.get().asFile.resolve("licenses")
        target.deleteRecursively()
        target.mkdirs()
        licenses.forEach { it.copyTo(target.resolve(it.name)) }
    }
}

val licenseAssets = tasks.register<LicenseAssets>("licenseAssets") {
    licenses.from(rootProject.file("LICENSE"), rootProject.file("THIRD_PARTY_NOTICES.md"), rootProject.file("LICENSES/Apache-2.0.txt"), rootProject.file("LICENSES/Lucide-ISC.txt"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(licenseAssets, LicenseAssets::outputDir)
    }
}

// The source processor only handles the main classes: the unit tests have no @Source class of their own
tasks.matching { it.name.startsWith("ksp") && it.name.endsWith("UnitTestKotlin") }.configureEach {
    enabled = false
}

dependencies {
    testImplementation("com.squareup.okhttp3:mockwebserver3:5.4.0")
}
