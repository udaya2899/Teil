package app.teil.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import app.teil.domain.AppUpdateManifest
import app.teil.domain.AppUpdateValidator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.math.abs

sealed interface AppUpdateUiState {
  data object Idle : AppUpdateUiState
  data object Checking : AppUpdateUiState
  data object UpToDate : AppUpdateUiState
  data class Available(val manifest: AppUpdateManifest) : AppUpdateUiState
  data class Downloading(val manifest: AppUpdateManifest, val progress: Float?) : AppUpdateUiState
  data class ReadyToInstall(
    val manifest: AppUpdateManifest,
    val apkFilePath: String,
    val needsInstallPermission: Boolean,
  ) : AppUpdateUiState
  data class Failed(
    val message: String,
    val retryManifest: AppUpdateManifest? = null,
  ) : AppUpdateUiState
}

/**
 * Self-hosted in-app updater backed by public GitHub Releases (`latest.json` + signed APK).
 * Verifies URL prefix, HTTPS scheme, and SHA-256 checksum before launching the Android package installer.
 */
class AppUpdateManager(
  private val appContext: Context,
  private val manifestUrl: String = AppUpdateValidator.DEFAULT_MANIFEST_URL,
  private val allowedApkPrefix: String = AppUpdateValidator.DEFAULT_ALLOWED_APK_PREFIX,
  private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
  private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val _uiState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
  val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

  private var checkJob: Job? = null
  private var downloadJob: Job? = null

  val currentVersionCode: Int
  val currentVersionName: String

  init {
    val pkgInfo = runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        appContext.packageManager.getPackageInfo(
          appContext.packageName,
          PackageManager.PackageInfoFlags.of(0),
        )
      } else {
        @Suppress("DEPRECATION")
        appContext.packageManager.getPackageInfo(appContext.packageName, 0)
      }
    }.getOrNull()
    currentVersionCode = pkgInfo?.longVersionCode?.toInt() ?: 1
    currentVersionName = pkgInfo?.versionName.orEmpty().ifBlank { "1.0" }
  }

  fun maybeAutoCheck(nowMs: Long = System.currentTimeMillis()) {
    val state = _uiState.value
    if (state !is AppUpdateUiState.Idle && state !is AppUpdateUiState.UpToDate) return
    val lastCheck = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
    if (lastCheck > 0L && nowMs - lastCheck < AUTO_CHECK_INTERVAL_MS) return
    if (checkJob?.isActive == true) return

    checkJob = scope.launch {
      val manifest = runCatching { fetchManifest() }.getOrNull()
      prefs.edit().putLong(KEY_LAST_CHECK_MS, nowMs).apply()
      if (manifest != null && AppUpdateValidator.isUpdateAvailable(currentVersionCode, manifest, allowedApkPrefix)) {
        _uiState.value = AppUpdateUiState.Available(manifest)
      }
    }
  }

  fun checkForUpdates(nowMs: Long = System.currentTimeMillis()) {
    if (_uiState.value is AppUpdateUiState.Checking || _uiState.value is AppUpdateUiState.Downloading) return
    checkJob?.cancel()
    _uiState.value = AppUpdateUiState.Checking

    checkJob = scope.launch {
      val result = runCatching { fetchManifest() }
      prefs.edit().putLong(KEY_LAST_CHECK_MS, nowMs).apply()
      result
        .onSuccess { manifest ->
          when {
            manifest == null -> {
              _uiState.value = AppUpdateUiState.Failed("Could not read update info.")
            }
            AppUpdateValidator.isUpdateAvailable(currentVersionCode, manifest, allowedApkPrefix) -> {
              _uiState.value = AppUpdateUiState.Available(manifest)
            }
            else -> {
              _uiState.value = AppUpdateUiState.UpToDate
            }
          }
        }
        .onFailure {
          _uiState.value = AppUpdateUiState.Failed("Couldn't check for updates right now. Try again later.")
        }
    }
  }

  fun downloadUpdate(manifest: AppUpdateManifest) {
    if (!AppUpdateValidator.isAllowedApkUrl(manifest.apkUrl, allowedApkPrefix) ||
      !AppUpdateValidator.isValidSha256(manifest.sha256)
    ) {
      _uiState.value = AppUpdateUiState.Failed("Update details could not be verified.")
      return
    }

    downloadJob?.cancel()
    _uiState.value = AppUpdateUiState.Downloading(manifest, progress = 0f)

    downloadJob = scope.launch {
      val updatesDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
      updatesDir.listFiles()?.forEach { file ->
        if (file.name.endsWith(".apk") || file.name.endsWith(".part")) {
          file.delete()
        }
      }

      val partFile = File(updatesDir, "teil-v${manifest.versionCode}.apk.part")
      val finalFile = File(updatesDir, "teil-v${manifest.versionCode}.apk")

      runCatching {
        val connection = (URL(manifest.apkUrl).openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          instanceFollowRedirects = true
          connectTimeout = 15_000
          readTimeout = 60_000
          setRequestProperty("Cache-Control", "no-cache")
        }
        try {
          val status = connection.responseCode
          if (status !in 200..299) {
            error("HTTP $status")
          }
          val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: manifest.sizeBytes
          val digest = MessageDigest.getInstance("SHA-256")
          var downloaded = 0L
          var lastReportedProgress = 0f

          connection.inputStream.use { input ->
            FileOutputStream(partFile).use { output ->
              val buffer = ByteArray(16 * 1024)
              while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                digest.update(buffer, 0, read)
                downloaded += read

                if (totalBytes > 0L) {
                  val progress = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                  if (progress >= 1f || abs(progress - lastReportedProgress) >= 0.02f) {
                    lastReportedProgress = progress
                    _uiState.value = AppUpdateUiState.Downloading(manifest, progress)
                  }
                } else if (lastReportedProgress != -1f) {
                  lastReportedProgress = -1f
                  _uiState.value = AppUpdateUiState.Downloading(manifest, null)
                }
              }
            }
          }

          val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }
          if (!actualSha256.equals(manifest.sha256, ignoreCase = true)) {
            partFile.delete()
            _uiState.value = AppUpdateUiState.Failed(
              message = "Download verification failed. Please try again.",
              retryManifest = manifest,
            )
            return@launch
          }

          if (finalFile.exists()) finalFile.delete()
          if (!partFile.renameTo(finalFile)) {
            partFile.copyTo(finalFile, overwrite = true)
            partFile.delete()
          }

          val needsPermission = !appContext.packageManager.canRequestPackageInstalls()
          _uiState.value = AppUpdateUiState.ReadyToInstall(
            manifest = manifest,
            apkFilePath = finalFile.absolutePath,
            needsInstallPermission = needsPermission,
          )
        } finally {
          connection.disconnect()
        }
      }.onFailure {
        partFile.delete()
        _uiState.value = AppUpdateUiState.Failed(
          message = "Could not download the update. Please try again.",
          retryManifest = manifest,
        )
      }
    }
  }

  fun installDownloadedUpdate(activityContext: Context) {
    val current = _uiState.value as? AppUpdateUiState.ReadyToInstall ?: return
    val apkFile = File(current.apkFilePath)
    if (!apkFile.exists()) {
      _uiState.value = AppUpdateUiState.Available(current.manifest)
      return
    }

    if (!activityContext.packageManager.canRequestPackageInstalls()) {
      _uiState.value = current.copy(needsInstallPermission = true)
      val intent = Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${activityContext.packageName}"),
      ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      runCatching { activityContext.startActivity(intent) }
      return
    }

    val uri = FileProvider.getUriForFile(
      activityContext,
      "${activityContext.packageName}.fileprovider",
      apkFile,
    )
    val installIntent = Intent(Intent.ACTION_VIEW)
      .setDataAndType(uri, "application/vnd.android.package-archive")
      .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { activityContext.startActivity(installIntent) }
      .onFailure {
        _uiState.value = AppUpdateUiState.Failed(
          message = "Could not open the Android installer.",
          retryManifest = current.manifest,
        )
      }
  }

  fun refreshInstallPermission() {
    val current = _uiState.value as? AppUpdateUiState.ReadyToInstall ?: return
    val needsPermission = !appContext.packageManager.canRequestPackageInstalls()
    if (needsPermission != current.needsInstallPermission) {
      _uiState.value = current.copy(needsInstallPermission = needsPermission)
    }
  }

  private fun fetchManifest(): AppUpdateManifest? {
    val connection = (URL(manifestUrl).openConnection() as HttpURLConnection).apply {
      requestMethod = "GET"
      instanceFollowRedirects = true
      connectTimeout = 10_000
      readTimeout = 15_000
      setRequestProperty("Cache-Control", "no-cache")
      setRequestProperty("Accept", "application/json")
    }
    try {
      val status = connection.responseCode
      if (status !in 200..299) {
        error("HTTP $status")
      }
      val output = ByteArrayOutputStream()
      val buffer = ByteArray(4096)
      var total = 0
      connection.inputStream.use { input ->
        while (true) {
          val read = input.read(buffer)
          if (read == -1) break
          total += read
          if (total > MAX_MANIFEST_BYTES) error("Manifest too large")
          output.write(buffer, 0, read)
        }
      }
      return AppUpdateValidator.parseManifest(output.toString(Charsets.UTF_8.name()))
    } finally {
      connection.disconnect()
    }
  }

  companion object {
    private const val PREFS_NAME = "teil_update_prefs"
    private const val KEY_LAST_CHECK_MS = "last_check_epoch_ms"
    private const val AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
    private const val MAX_MANIFEST_BYTES = 64 * 1024
  }
}
