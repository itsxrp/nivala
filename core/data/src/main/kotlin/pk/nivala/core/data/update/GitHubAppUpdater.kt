package pk.nivala.core.data.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.net.toUri
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import pk.nivala.core.data.network.safeCall
import pk.nivala.core.domain.update.AppRelease
import pk.nivala.core.domain.update.AppUpdater
import pk.nivala.core.domain.update.AppVersion
import pk.nivala.core.domain.update.InstallResult
import pk.nivala.core.domain.update.UpdateError
import pk.nivala.core.domain.update.UpdateState
import pk.nivala.core.domain.util.DataError
import pk.nivala.core.domain.util.Result
import java.io.File
import java.io.IOException

@Serializable
internal data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
internal data class GitHubAssetDto(
    val name: String,
    @SerialName("browser_download_url") val url: String,
    val size: Long = 0,
)

/**
 * Reads the latest release of the app's GitHub repository. Only the public releases API is called,
 * with the app's generic User-Agent: nothing about the user or the phone is sent.
 */
class GitHubAppUpdater(
    private val context: Context,
    private val client: HttpClient,
    private val repository: String = REPOSITORY,
) : AppUpdater {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = context.getSharedPreferences("updates", Context.MODE_PRIVATE)
    private val folder = File(context.cacheDir, "updates")
    private var job: Job? = null

    override val currentVersion: AppVersion = run {
        val name = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
        name?.let(AppVersion::parse) ?: AppVersion(0, 0, 0)
    }

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    override val state = _state.asStateFlow()

    private val _showPrompt = MutableStateFlow(false)
    override val showPrompt = _showPrompt.asStateFlow()

    init {
        // An APK from an earlier update is no longer needed once that version is installed.
        folder.listFiles()?.forEach { f ->
            val v = AppVersion.parse(f.name.removePrefix("nivala-").removeSuffix(".apk"))
            if (v == null || v <= currentVersion) f.delete()
        }
    }

    override fun check(manual: Boolean) {
        when (_state.value) {
            UpdateState.Checking -> return
            is UpdateState.Downloading, is UpdateState.Ready -> {
                if (manual) _showPrompt.value = true
                return
            }
            else -> Unit
        }
        val now = System.currentTimeMillis()
        if (!manual && now - prefs.getLong(KEY_LAST_CHECK, 0) < CHECK_EVERY_MS) return
        job?.cancel()
        job = scope.launch {
            _state.value = UpdateState.Checking
            if (manual) _showPrompt.value = true
            val result = safeCall<GitHubReleaseDto> {
                client.get("https://api.github.com/repos/$repository/releases/latest") {
                    header(HttpHeaders.Accept, "application/vnd.github+json")
                }
            }
            // Only a check that reached GitHub counts: after a failure (offline, server error) the next start tries again.
            if (result is Result.Success) prefs.edit { putLong(KEY_LAST_CHECK, now) }
            when (result) {
                is Result.Error -> {
                    _state.value = UpdateState.Failed(result.error.toUpdateError())
                    if (!manual) _state.value = UpdateState.Idle
                }
                is Result.Success -> {
                    val release = result.data.toRelease()
                    when {
                        release == null || release.version <= currentVersion -> {
                            _state.value = UpdateState.UpToDate
                            if (!manual) _showPrompt.value = false
                        }
                        existingApk(release) != null -> {
                            _state.value = UpdateState.Ready(release)
                            _showPrompt.value = manual || !snoozed(release, now)
                        }
                        else -> {
                            _state.value = UpdateState.Available(release)
                            _showPrompt.value = manual || !snoozed(release, now)
                        }
                    }
                }
            }
        }
    }

    override fun download() {
        val release = when (val s = _state.value) {
            is UpdateState.Available -> s.release
            is UpdateState.Failed -> s.release ?: return
            else -> return
        }
        job?.cancel()
        job = scope.launch {
            _state.value = UpdateState.Downloading(release, if (release.sizeBytes > 0) 0f else null, 0)
            folder.mkdirs()
            val part = File(folder, "nivala-${release.version}.apk.part")
            try {
                client.prepareGet(release.apkUrl) {
                    timeout {
                        requestTimeoutMillis = Long.MAX_VALUE
                        socketTimeoutMillis = 30_000
                    }
                }.execute { response ->
                    if (!response.status.isSuccess()) throw IOException("HTTP ${response.status.value}")
                    val total = response.headers[HttpHeaders.ContentLength]?.toLongOrNull() ?: release.sizeBytes
                    val channel = response.bodyAsChannel()
                    val buffer = ByteArray(64 * 1024)
                    var read = 0L
                    var lastShown = 0L
                    part.outputStream().use { out ->
                        while (true) {
                            val n = channel.readAvailable(buffer, 0, buffer.size)
                            if (n < 0) break
                            if (n == 0) {
                                if (channel.isClosedForRead) break else continue
                            }
                            out.write(buffer, 0, n)
                            read += n
                            if (read - lastShown >= 128 * 1024 || read == total) {
                                lastShown = read
                                _state.value = UpdateState.Downloading(
                                    release,
                                    if (total > 0) (read.toFloat() / total).coerceIn(0f, 1f) else null,
                                    read,
                                )
                            }
                        }
                    }
                    if (total > 0 && read != total) throw IOException("Short download")
                }
                val apk = File(folder, "nivala-${release.version}.apk")
                apk.delete()
                if (!part.renameTo(apk) || !isNewerNivala(apk)) {
                    apk.delete()
                    _state.value = UpdateState.Failed(UpdateError.BAD_FILE, release)
                    return@launch
                }
                _state.value = UpdateState.Ready(release)
            } catch (e: CancellationException) {
                part.delete()
                throw e
            } catch (e: IOException) {
                part.delete()
                val error = if (folder.usableSpace < release.sizeBytes) UpdateError.DISK_FULL
                else if (e.message == "Short download") UpdateError.BAD_FILE
                else UpdateError.NO_INTERNET
                _state.value = UpdateState.Failed(error, release)
            } catch (e: Exception) {
                part.delete()
                _state.value = UpdateState.Failed(UpdateError.UNKNOWN, release)
            }
        }
    }

    override fun cancelDownload() {
        val s = _state.value as? UpdateState.Downloading ?: return
        job?.cancel()
        _state.value = UpdateState.Available(s.release)
    }

    override fun install(): InstallResult {
        val release = (_state.value as? UpdateState.Ready)?.release ?: return InstallResult.NOT_READY
        val apk = existingApk(release) ?: run {
            _state.value = UpdateState.Available(release)
            return InstallResult.NOT_READY
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val settings = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return try {
                context.startActivity(settings)
                InstallResult.NEEDS_PERMISSION
            } catch (e: ActivityNotFoundException) {
                InstallResult.NOT_READY
            }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            InstallResult.STARTED
        } catch (e: ActivityNotFoundException) {
            InstallResult.NOT_READY
        }
    }

    override fun dismiss() {
        _showPrompt.value = false
        when (val s = _state.value) {
            is UpdateState.Available -> prefs.edit {
                putString(KEY_SKIPPED, s.release.version.toString())
                putLong(KEY_SKIPPED_AT, System.currentTimeMillis())
            }
            is UpdateState.Failed -> _state.value = s.release?.let { UpdateState.Available(it) } ?: UpdateState.Idle
            UpdateState.UpToDate -> _state.value = UpdateState.Idle
            else -> Unit
        }
    }

    /** "Later" hides this version's popup for [SNOOZE_MS]; then it shows again, once per check. */
    private fun snoozed(release: AppRelease, now: Long): Boolean =
        prefs.getString(KEY_SKIPPED, null) == release.version.toString() && now - prefs.getLong(KEY_SKIPPED_AT, 0) < SNOOZE_MS

    private fun existingApk(release: AppRelease): File? =
        File(folder, "nivala-${release.version}.apk").takeIf { it.isFile && it.length() > 0 && (release.sizeBytes <= 0 || it.length() == release.sizeBytes) }

    /** The file must be this app (same package) and newer than what is installed. */
    @Suppress("DEPRECATION")
    private fun isNewerNivala(apk: File): Boolean {
        val pm = context.packageManager
        val archive = pm.getPackageArchiveInfo(apk.path, 0) ?: return false
        if (archive.packageName != context.packageName) return false
        val installed = try {
            pm.getPackageInfo(context.packageName, 0)
        } catch (e: PackageManager.NameNotFoundException) {
            return false
        }
        val newCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) archive.longVersionCode else archive.versionCode.toLong()
        val oldCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) installed.longVersionCode else installed.versionCode.toLong()
        return newCode > oldCode
    }

    private fun GitHubReleaseDto.toRelease(): AppRelease? {
        if (draft || prerelease) return null
        val version = AppVersion.parse(tagName) ?: return null
        val apk = assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) } ?: return null
        return AppRelease(version, body.orEmpty().trim(), apk.url, apk.size, htmlUrl)
    }

    private fun DataError.Network.toUpdateError(): UpdateError = when (this) {
        DataError.Network.NO_INTERNET, DataError.Network.REQUEST_TIMEOUT -> UpdateError.NO_INTERNET
        DataError.Network.NOT_FOUND -> UpdateError.NO_FEED
        else -> UpdateError.UNKNOWN
    }

    companion object {
        const val REPOSITORY = "itsxrp/nivala"
        // New key: the old one could hold the time of a failed check from when the repository was private.
        private const val KEY_LAST_CHECK = "last_successful_check"
        private const val KEY_SKIPPED = "skipped_version"
        private const val KEY_SKIPPED_AT = "skipped_at"
        private const val HOUR_MS = 60L * 60 * 1000
        private const val CHECK_EVERY_MS = 6 * HOUR_MS
        private const val SNOOZE_MS = 72 * HOUR_MS
    }
}

/** Separate class so it does not clash with the label-photo FileProvider in the merged manifest. */
class UpdateFileProvider : FileProvider()
