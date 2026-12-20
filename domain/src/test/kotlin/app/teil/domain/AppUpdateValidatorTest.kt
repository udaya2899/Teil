package app.teil.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateValidatorTest {
  private val validHash = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
  private val validUrl = "https://github.com/udaya2899/Teil/releases/download/latest/teil-v42.apk"

  @Test
  fun parseManifestAcceptsValidJsonWithUnknownFields() {
    val raw = """
      {
        "versionCode": 42,
        "versionName": "1.0-abc1234",
        "apkUrl": "$validUrl",
        "sha256": "$validHash",
        "sizeBytes": 8808038,
        "notes": "Plain copy update",
        "extraFutureField": true
      }
    """.trimIndent()

    val parsed = AppUpdateValidator.parseManifest(raw)
    assertNotNull(parsed)
    assertEquals(42, parsed!!.versionCode)
    assertEquals("1.0-abc1234", parsed.versionName)
    assertEquals(validUrl, parsed.apkUrl)
    assertEquals(validHash, parsed.sha256)
    assertEquals(8_808_038L, parsed.sizeBytes)
    assertEquals("Plain copy update", parsed.notes)
  }

  @Test
  fun parseManifestReturnsNullForMalformedJson() {
    assertNull(AppUpdateValidator.parseManifest("{not-valid"))
    assertNull(AppUpdateValidator.parseManifest(""))
    assertNull(AppUpdateValidator.parseManifest("""{"versionCode": 1}"""))
  }

  @Test
  fun isUpdateAvailableChecksVersionPrefixSchemeAndChecksum() {
    val manifest = AppUpdateManifest(
      versionCode = 10,
      versionName = "1.0-abcdef0",
      apkUrl = validUrl,
      sha256 = validHash,
    )

    assertTrue(AppUpdateValidator.isUpdateAvailable(currentVersionCode = 9, manifest = manifest))
    assertFalse(AppUpdateValidator.isUpdateAvailable(currentVersionCode = 10, manifest = manifest))
    assertFalse(AppUpdateValidator.isUpdateAvailable(currentVersionCode = 11, manifest = manifest))

    // Reject HTTP, other GitHub repo, path traversal, non-APK, blank version name, bad SHA-256
    assertFalse(AppUpdateValidator.isUpdateAvailable(1, manifest.copy(apkUrl = "http://github.com/udaya2899/Teil/releases/download/latest/a.apk")))
    assertFalse(AppUpdateValidator.isUpdateAvailable(1, manifest.copy(apkUrl = "https://github.com/other/repo/releases/download/latest/a.apk")))
    assertFalse(AppUpdateValidator.isUpdateAvailable(1, manifest.copy(apkUrl = "https://github.com/udaya2899/Teil/releases/download/latest/../a.apk")))
    assertFalse(AppUpdateValidator.isUpdateAvailable(1, manifest.copy(apkUrl = "https://github.com/udaya2899/Teil/releases/download/latest/a.zip")))
    assertFalse(AppUpdateValidator.isUpdateAvailable(1, manifest.copy(versionName = "   ")))
    assertFalse(AppUpdateValidator.isUpdateAvailable(1, manifest.copy(sha256 = "short")))
    assertFalse(AppUpdateValidator.isUpdateAvailable(1, manifest.copy(sha256 = validHash.dropLast(1) + "z")))
  }

  @Test
  fun formatSizeMbFormatsCleanly() {
    assertEquals("", AppUpdateValidator.formatSizeMb(0L))
    assertEquals("", AppUpdateValidator.formatSizeMb(-100L))
    assertEquals("<0.1 MB", AppUpdateValidator.formatSizeMb(1024L))
    assertEquals("8.4 MB", AppUpdateValidator.formatSizeMb(8_808_038L))
    assertEquals("1.0 MB", AppUpdateValidator.formatSizeMb(1_048_576L))
  }
}
