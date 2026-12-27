import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.lib(alias: String) = findLibrary(alias).get()

internal object NivalaSdk {
    const val COMPILE = 37
    const val COMPILE_MINOR = 2
    const val MIN = 26
    const val TARGET = 36
}

/** Shared Android settings for app and library modules. */
internal fun Project.configureAndroid(extension: CommonExtension) {
    extension.apply {
        // Compose 1.13 / core 1.20 need compileSdk 37.1 or newer.
        compileSdk { version = release(NivalaSdk.COMPILE) { minorApiLevel = NivalaSdk.COMPILE_MINOR } }
        defaultConfig.minSdk = NivalaSdk.MIN
        compileOptions.sourceCompatibility = JavaVersion.VERSION_17
        compileOptions.targetCompatibility = JavaVersion.VERSION_17
    }
}

internal fun Project.configureJUnit5() {
    tasks.withType<Test>().configureEach { useJUnitPlatform() }
    dependencies.add("testImplementation", libs.lib("junit-jupiter"))
    dependencies.add("testImplementation", libs.lib("assertk"))
    dependencies.add("testImplementation", libs.lib("kotlinx-coroutines-test"))
    dependencies.add("testRuntimeOnly", libs.lib("junit-platform-launcher"))
}
