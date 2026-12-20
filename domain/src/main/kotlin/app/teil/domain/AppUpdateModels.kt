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
  const val DEFAULT_UPDATE_HOST = "teil-household-2611.web.app"
  const val DEFAULT_MANIFEST_URL = "https://teil-household-2611.web.app/updates/latest.json"

  private val json = Json { ignoreUnknownKeys = true }

  fun parseManifest(rawJson: String): AppUpdateManifest? =
    runCatching { json.decodeFromString<AppUpdateManifest>(rawJson) }.getOrNull()

  fun isAllowedApkUrl(url: String, allowedHost: String = DEFAULT_UPDATE_HOST): Boolean {
    if (url.isBlank() || url.any { it.isWhitespace() } || ".." in url) return false
    val prefix = "https://$allowedHost/"
    return url.startsWith(prefix) && url.length > prefix.length && url.endsWith(".apk")
  }

  fun isValidSha256(hash: String): Boolean =
    hash.length == 64 && hash.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }

  fun isUpdateAvailable(
    currentVersionCode: Int,
    manifest: AppUpdateManifest,
    allowedHost: String = DEFAULT_UPDATE_HOST,
  ): Boolean =
    manifest.versionCode > currentVersionCode &&
      manifest.versionName.isNotBlank() &&
      isAllowedApkUrl(manifest.apkUrl, allowedHost) &&
      isValidSha256(manifest.sha256)

  fun formatSizeMb(sizeBytes: Long): String {
    if (sizeBytes <= 0L) return ""
    val tenths = ((sizeBytes * 10L) + 524_288L) / 1_048_576L
    val whole = tenths / 10L
    val frac = tenths % 10L
    return if (whole == 0L && frac == 0L) "<0.1 MB" else "$whole.$frac MB"
  }
}
