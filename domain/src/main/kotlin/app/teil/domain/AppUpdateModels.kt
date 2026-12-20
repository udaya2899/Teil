package app.teil.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AppUpdateManifest(
  val versionCode: Int,
  val versionName: String,
  val apkUrl: String,
  val sha256: String,
  val sizeBytes: Long = 0L,
  val notes: String = "",
)

object AppUpdateValidator {
  const val DEFAULT_ALLOWED_APK_PREFIX = "https://github.com/udaya2899/Teil/releases/download/"
  const val DEFAULT_MANIFEST_URL = "https://github.com/udaya2899/Teil/releases/download/latest/latest.json"

  private val json = Json { ignoreUnknownKeys = true }

  fun parseManifest(rawJson: String): AppUpdateManifest? =
    runCatching { json.decodeFromString<AppUpdateManifest>(rawJson) }.getOrNull()

  fun isAllowedApkUrl(url: String, allowedPrefix: String = DEFAULT_ALLOWED_APK_PREFIX): Boolean {
    if (url.isBlank() || url.any { it.isWhitespace() } || ".." in url) return false
    return url.startsWith(allowedPrefix) && url.length > allowedPrefix.length && url.endsWith(".apk")
  }

  fun isValidSha256(hash: String): Boolean =
    hash.length == 64 && hash.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }

  fun isUpdateAvailable(
    currentVersionCode: Int,
    manifest: AppUpdateManifest,
    allowedPrefix: String = DEFAULT_ALLOWED_APK_PREFIX,
  ): Boolean =
    manifest.versionCode > currentVersionCode &&
      manifest.versionName.isNotBlank() &&
      isAllowedApkUrl(manifest.apkUrl, allowedPrefix) &&
      isValidSha256(manifest.sha256)

  fun formatSizeMb(sizeBytes: Long): String {
    if (sizeBytes <= 0L) return ""
    val tenths = ((sizeBytes * 10L) + 524_288L) / 1_048_576L
    val whole = tenths / 10L
    val frac = tenths % 10L
    return if (whole == 0L && frac == 0L) "<0.1 MB" else "$whole.$frac MB"
  }
}
