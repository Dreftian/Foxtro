package com.ventario.lir.data.update

import com.google.common.truth.Truth.assertThat
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.net.InetSocketAddress
import java.security.MessageDigest

class GitHubUpdateServiceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun normalizeVersion_trimsAndStripsLeadingV() {
        assertThat(GitHubUpdateService.normalizeVersion("v1.0.1")).isEqualTo("1.0.1")
        assertThat(GitHubUpdateService.normalizeVersion("  V2.3.4-beta.1  ")).isEqualTo("2.3.4-beta.1")
        assertThat(GitHubUpdateService.normalizeVersion("1.0.0")).isEqualTo("1.0.0")
    }

    @Test
    fun isNewerVersion_handlesSemVerNumericAndPreReleases() {
        assertThat(GitHubUpdateService.isNewerVersion("v1.0.1", "1.0.0")).isTrue()
        assertThat(GitHubUpdateService.isNewerVersion("1.0.1", "v1.0.1")).isFalse()
        assertThat(GitHubUpdateService.isNewerVersion("v1.0.0", "1.0.1")).isFalse()

        // Numeric minor comparison: 1.10.0 > 1.2.0
        assertThat(GitHubUpdateService.isNewerVersion("v1.10.0", "1.2.0")).isTrue()
        assertThat(GitHubUpdateService.isNewerVersion("v1.2.0", "1.10.0")).isFalse()

        // Pre-release vs stable & numeric pre-release segments
        assertThat(GitHubUpdateService.isNewerVersion("v1.0.1", "1.0.1-beta")).isTrue()
        assertThat(GitHubUpdateService.isNewerVersion("v1.0.1-beta", "1.0.1")).isFalse()
        assertThat(GitHubUpdateService.isNewerVersion("v1.0.1-beta.2", "1.0.1-beta.1")).isTrue()
        assertThat(GitHubUpdateService.isNewerVersion("v1.0.1-beta", "1.0.0")).isTrue()

        // Invalid inputs fail safely
        assertThat(GitHubUpdateService.isNewerVersion("", "1.0.0")).isFalse()
        assertThat(GitHubUpdateService.isNewerVersion("latest", "1.0.0")).isFalse()
    }

    @Test
    fun parseLatestReleaseJson_prefersFoxtroApkAndExtractsDigest() {
        val sampleDigest = "A".repeat(64)
        val json = """
            {
              "tag_name": "v1.2.0",
              "name": "Foxtro v1.2.0 — Ramp Update",
              "body": "## Cambios\n- Soporte de actualizaciones\n- Mejoras OCR",
              "html_url": "https://github.com/Dreftian/Foxtro/releases/tag/v1.2.0",
              "published_at": "2026-12-06T19:00:00Z",
              "assets": [
                {
                  "url": "https://api.github.com/repos/Dreftian/Foxtro/releases/assets/101",
                  "name": "debug-helper.apk",
                  "size": 1024,
                  "browser_download_url": "https://github.com/Dreftian/Foxtro/releases/download/v1.2.0/debug-helper.apk"
                },
                {
                  "url": "https://api.github.com/repos/Dreftian/Foxtro/releases/assets/102",
                  "name": "Foxtro-v1.2.0-release.apk",
                  "size": 18452992,
                  "digest": "sha256:$sampleDigest",
                  "browser_download_url": "https://github.com/Dreftian/Foxtro/releases/download/v1.2.0/Foxtro-v1.2.0-release.apk"
                },
                {
                  "url": "https://api.github.com/repos/Dreftian/Foxtro/releases/assets/103",
                  "name": "SHA256SUMS.txt",
                  "size": 140,
                  "browser_download_url": "https://github.com/Dreftian/Foxtro/releases/download/v1.2.0/SHA256SUMS.txt"
                }
              ]
            }
        """.trimIndent()

        val parsed = GitHubUpdateService.parseLatestReleaseJson(json)
        assertThat(parsed).isNotNull()
        requireNotNull(parsed)
        assertThat(parsed.tagName).isEqualTo("v1.2.0")
        assertThat(parsed.versionName).isEqualTo("1.2.0")
        assertThat(parsed.releaseName).isEqualTo("Foxtro v1.2.0 — Ramp Update")
        assertThat(parsed.body).contains("Soporte de actualizaciones")
        assertThat(parsed.htmlUrl).isEqualTo("https://github.com/Dreftian/Foxtro/releases/tag/v1.2.0")
        assertThat(parsed.publishedAt).isEqualTo("2026-12-06T19:00:00Z")
        assertThat(parsed.apkAssetName).isEqualTo("Foxtro-v1.2.0-release.apk")
        assertThat(parsed.apkDownloadUrl).isEqualTo(
            "https://github.com/Dreftian/Foxtro/releases/download/v1.2.0/Foxtro-v1.2.0-release.apk",
        )
        assertThat(parsed.apkApiAssetUrl).isEqualTo(
            "https://api.github.com/repos/Dreftian/Foxtro/releases/assets/102",
        )
        assertThat(parsed.apkSizeBytes).isEqualTo(18452992L)
        assertThat(parsed.expectedSha256).isEqualTo("a".repeat(64))
    }

    @Test
    fun parseLatestReleaseJson_returnsNullWhenNoApkOrInvalidJson() {
        val noApkJson = """
            {
              "tag_name": "v1.0.1",
              "assets": [
                {
                  "url": "https://api.github.com/repos/Dreftian/Foxtro/releases/assets/1",
                  "name": "SHA256SUMS.txt",
                  "browser_download_url": "https://github.com/Dreftian/Foxtro/releases/download/v1.0.1/SHA256SUMS.txt"
                }
              ]
            }
        """.trimIndent()

        assertThat(GitHubUpdateService.parseLatestReleaseJson(noApkJson)).isNull()
        assertThat(GitHubUpdateService.parseLatestReleaseJson("{broken-json")).isNull()
    }

    @Test
    fun parseSha256Sums_extractsTargetChecksumAcrossFormats() {
        val expectedHash = "0123456789abcdef".repeat(4)
        val otherHash = "fedcba9876543210".repeat(4)
        val sumsText = """
            # Release checksums
            $otherHash  other-artifact.zip
            ${expectedHash.uppercase()} *./dist/Foxtro-v1.1.0-release.apk
        """.trimIndent()

        assertThat(
            GitHubUpdateService.parseSha256Sums(sumsText, "Foxtro-v1.1.0-release.apk"),
        ).isEqualTo(expectedHash)
        assertThat(
            GitHubUpdateService.parseSha256Sums(sumsText, "missing.apk"),
        ).isNull()
    }

    @Test
    fun computeSha256Hex_matchesMessageDigest() {
        val payload = "Foxtro-APK-payload-2026".toByteArray(Charsets.UTF_8)
        val file = tempFolder.newFile("Foxtro-test.apk")
        file.writeBytes(payload)

        val expected = MessageDigest.getInstance("SHA-256")
            .digest(payload)
            .joinToString("") { "%02x".format(it) }

        assertThat(GitHubUpdateService.computeSha256Hex(file)).isEqualTo(expected)
    }

    @Test
    fun checkForUpdates_publicRepoAndSha256SumsFallback() = runTest {
        val apkSha = "b".repeat(64)
        var capturedAccept: String? = null
        var capturedApiVersion: String? = null
        var capturedUserAgent: String? = null
        var capturedAuth: String? = null

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val baseUrl = "http://127.0.0.1:${server.address.port}"
        server.createContext("/releases/latest") { exchange ->
            capturedAccept = exchange.requestHeaders.getFirst("Accept")
            capturedApiVersion = exchange.requestHeaders.getFirst("X-GitHub-Api-Version")
            capturedUserAgent = exchange.requestHeaders.getFirst("User-Agent")
            capturedAuth = exchange.requestHeaders.getFirst("Authorization")

            val json = """
                {
                  "tag_name": "v1.1.0",
                  "name": "Foxtro v1.1.0",
                  "body": "Notas de versión",
                  "html_url": "https://github.com/Dreftian/Foxtro/releases/tag/v1.1.0",
                  "published_at": "2026-12-06T18:00:00Z",
                  "assets": [
                    {
                      "url": "$baseUrl/assets/apk",
                      "name": "Foxtro-v1.1.0-release.apk",
                      "size": 2048,
                      "browser_download_url": "$baseUrl/download/Foxtro-v1.1.0-release.apk"
                    },
                    {
                      "url": "$baseUrl/assets/sums",
                      "name": "SHA256SUMS.txt",
                      "size": 120,
                      "browser_download_url": "$baseUrl/download/SHA256SUMS.txt"
                    }
                  ]
                }
            """.trimIndent().toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(200, json.size.toLong())
            exchange.responseBody.use { it.write(json) }
        }
        server.createContext("/download/SHA256SUMS.txt") { exchange ->
            val sums = "$apkSha  Foxtro-v1.1.0-release.apk\n".toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(200, sums.size.toLong())
            exchange.responseBody.use { it.write(sums) }
        }
        server.start()

        try {
            val result = GitHubUpdateService.checkForUpdates(
                currentVersion = "1.0.0",
                token = null,
                apiUrl = "$baseUrl/releases/latest",
            )

            assertThat(capturedAccept).isEqualTo("application/vnd.github+json")
            assertThat(capturedApiVersion).isEqualTo("2022-11-28")
            assertThat(capturedUserAgent).isEqualTo("Foxtro-Android/1.0.0")
            assertThat(capturedAuth).isNull()

            assertThat(result).isInstanceOf(UpdateCheckResult.UpdateAvailable::class.java)
            val available = result as UpdateCheckResult.UpdateAvailable
            assertThat(available.currentVersion).isEqualTo("1.0.0")
            assertThat(available.release.tagName).isEqualTo("v1.1.0")
            assertThat(available.release.expectedSha256).isEqualTo(apkSha)

            val upToDate = GitHubUpdateService.checkForUpdates(
                currentVersion = "1.1.0",
                token = null,
                apiUrl = "$baseUrl/releases/latest",
            )
            assertThat(upToDate).isInstanceOf(UpdateCheckResult.UpToDate::class.java)
            assertThat((upToDate as UpdateCheckResult.UpToDate).latestTag).isEqualTo("v1.1.0")
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun checkForUpdates_privateRepoWithBearerTokenAndChecksumApiAsset() = runTest {
        val apkSha = "c".repeat(64)
        var releaseAuthHeader: String? = null
        var checksumAuthHeader: String? = null
        var checksumAcceptHeader: String? = null

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val baseUrl = "http://127.0.0.1:${server.address.port}"
        server.createContext("/releases/latest") { exchange ->
            releaseAuthHeader = exchange.requestHeaders.getFirst("Authorization")
            if (releaseAuthHeader != "Bearer ghp_test_token") {
                val err = """{"message":"Not Found"}""".toByteArray(Charsets.UTF_8)
                exchange.sendResponseHeaders(404, err.size.toLong())
                exchange.responseBody.use { it.write(err) }
                return@createContext
            }

            val json = """
                {
                  "tag_name": "v2.0.0",
                  "name": "Foxtro v2.0.0",
                  "body": "Private release",
                  "html_url": "https://github.com/Dreftian/Foxtro/releases/tag/v2.0.0",
                  "published_at": "2026-12-06T20:00:00Z",
                  "assets": [
                    {
                      "url": "$baseUrl/assets/200",
                      "name": "Foxtro-v2.0.0-release.apk",
                      "size": 4096,
                      "browser_download_url": "$baseUrl/download/Foxtro-v2.0.0-release.apk"
                    },
                    {
                      "url": "$baseUrl/assets/201",
                      "name": "SHA256SUMS.txt",
                      "size": 100,
                      "browser_download_url": "$baseUrl/download/SHA256SUMS.txt"
                    }
                  ]
                }
            """.trimIndent().toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(200, json.size.toLong())
            exchange.responseBody.use { it.write(json) }
        }
        server.createContext("/assets/201") { exchange ->
            checksumAuthHeader = exchange.requestHeaders.getFirst("Authorization")
            checksumAcceptHeader = exchange.requestHeaders.getFirst("Accept")
            val sums = "$apkSha  Foxtro-v2.0.0-release.apk\n".toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(200, sums.size.toLong())
            exchange.responseBody.use { it.write(sums) }
        }
        server.start()

        try {
            val result = GitHubUpdateService.checkForUpdates(
                currentVersion = "1.0.0",
                token = "ghp_test_token",
                apiUrl = "$baseUrl/releases/latest",
            )

            assertThat(releaseAuthHeader).isEqualTo("Bearer ghp_test_token")
            assertThat(checksumAuthHeader).isEqualTo("Bearer ghp_test_token")
            assertThat(checksumAcceptHeader).isEqualTo("application/octet-stream")
            assertThat(result).isInstanceOf(UpdateCheckResult.UpdateAvailable::class.java)
            val available = result as UpdateCheckResult.UpdateAvailable
            assertThat(available.release.expectedSha256).isEqualTo(apkSha)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun checkForUpdates_returnsAuthOrPrivateRepoErrorOn404And403() = runTest {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val baseUrl = "http://127.0.0.1:${server.address.port}"
        server.createContext("/404") { exchange ->
            val err = """{"message":"Not Found"}""".toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(404, err.size.toLong())
            exchange.responseBody.use { it.write(err) }
        }
        server.createContext("/403") { exchange ->
            val err = """{"message":"API rate limit exceeded"}""".toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(403, err.size.toLong())
            exchange.responseBody.use { it.write(err) }
        }
        server.start()

        try {
            val err404 = GitHubUpdateService.checkForUpdates(
                currentVersion = "1.0.0",
                token = null,
                apiUrl = "$baseUrl/404",
            )
            assertThat(err404).isInstanceOf(UpdateCheckResult.Error::class.java)
            val e404 = err404 as UpdateCheckResult.Error
            assertThat(e404.isAuthOrPrivateRepo).isTrue()
            assertThat(e404.httpCode).isEqualTo(404)
            assertThat(e404.message).contains("Dreftian/Foxtro")

            val err403 = GitHubUpdateService.checkForUpdates(
                currentVersion = "1.0.0",
                token = null,
                apiUrl = "$baseUrl/403",
            )
            assertThat(err403).isInstanceOf(UpdateCheckResult.Error::class.java)
            val e403 = err403 as UpdateCheckResult.Error
            assertThat(e403.isAuthOrPrivateRepo).isTrue()
            assertThat(e403.httpCode).isEqualTo(403)
        } finally {
            server.stop(0)
        }
    }
}
