package pk.nivala.core.domain.update

import kotlinx.coroutines.flow.StateFlow

/** "1.2.3", "v1.2.3" or "1.2.3-beta.1". A pre-release sorts below the release with the same numbers. */
data class AppVersion(val major: Int, val minor: Int, val patch: Int, val preRelease: String? = null) : Comparable<AppVersion> {

    override fun compareTo(other: AppVersion): Int = compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch })
        .takeIf { it != 0 }
        ?: when {
            preRelease == other.preRelease -> 0
            preRelease == null -> 1
            other.preRelease == null -> -1
            else -> preRelease.compareTo(other.preRelease)
        }

    override fun toString(): String = "$major.$minor.$patch" + (preRelease?.let { "-$it" } ?: "")

    companion object {
        private val PATTERN = Regex("""^[vV]?(\d+)(?:\.(\d+))?(?:\.(\d+))?(?:-([0-9A-Za-z.-]+))?""")

        fun parse(text: String): AppVersion? {
            val m = PATTERN.find(text.trim()) ?: return null
            return AppVersion(
                major = m.groupValues[1].toInt(),
                minor = m.groupValues[2].ifEmpty { "0" }.toInt(),
                patch = m.groupValues[3].ifEmpty { "0" }.toInt(),
                preRelease = m.groupValues[4].ifEmpty { null },
            )
        }
    }
}

/** A published version of the app, with its APK. */
data class AppRelease(
    val version: AppVersion,
    /** The release notes, as written on the release (light Markdown). */
    val notes: String,
    val apkUrl: String,
    val sizeBytes: Long,
    val pageUrl: String,
)

enum class UpdateError {
    NO_INTERNET,
    /** The release feed could not be read (none published yet, or not public). */
    NO_FEED,
    /** The download was cut short or the file is not a newer Nivala. */
    BAD_FILE,
    DISK_FULL,
    UNKNOWN,
}

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val release: AppRelease) : UpdateState
    /** [progress] is 0..1, or null while the size is unknown. */
    data class Downloading(val release: AppRelease, val progress: Float?, val downloadedBytes: Long) : UpdateState
    data class Ready(val release: AppRelease) : UpdateState
    data class Failed(val error: UpdateError, val release: AppRelease? = null) : UpdateState
}

enum class InstallResult {
    /** The system installer is open. */
    STARTED,
    /** The user first has to allow Nivala to install apps; the system settings page is open. */
    NEEDS_PERMISSION,
    NOT_READY,
}

/**
 * Finds, downloads and hands newer versions of the app to the system installer. A single instance
 * lives for the whole process, so a download keeps going when the screen that started it closes.
 */
interface AppUpdater {
    val currentVersion: AppVersion
    val state: StateFlow<UpdateState>

    /** True when the update prompt should be on screen. */
    val showPrompt: StateFlow<Boolean>

    /**
     * Looks for a newer release. Automatic checks run at most once a day and stay quiet when the
     * user already put this version off; a [manual] check always runs and always shows the result.
     */
    fun check(manual: Boolean)

    fun download()

    fun cancelDownload()

    fun install(): InstallResult

    /** Hides the prompt. When nothing is downloading, this version is not offered again automatically. */
    fun dismiss()
}
