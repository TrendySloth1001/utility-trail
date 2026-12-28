package com.utilitytrail.app.core.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.net.ssl.HttpsURLConnection

interface ReleaseSource {
    /** Null if the latest release has nothing to install. */
    @Throws(IOException::class)
    suspend fun latest(): Release?

    @Throws(IOException::class)
    suspend fun download(
        release: Release,
        into: File,
        onProgress: (bytes: Long) -> Unit,
    )
}

/** The only code in the app that goes online. It sends no more than a request needs. */
class GitHubReleases
    @Inject
    constructor() : ReleaseSource {
        override suspend fun latest(): Release? =
            withContext(Dispatchers.IO) {
                request(LATEST) { connection ->
                    parseRelease(connection.inputStream.bufferedReader().use { it.readText() })
                }
            }

        override suspend fun download(
            release: Release,
            into: File,
            onProgress: (bytes: Long) -> Unit,
        ) = withContext(Dispatchers.IO) {
            request(release.apkUrl) { connection ->
                connection.inputStream.use { input ->
                    into.outputStream().use { output ->
                        val buffer = ByteArray(BUFFER_BYTES)
                        var total = 0L
                        while (true) {
                            ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            total += count
                            if (total > release.apkBytes) throw IOException("Larger than announced")
                            onProgress(total)
                        }
                    }
                }
            }
        }

        private inline fun <T> request(
            url: String,
            read: (HttpURLConnection) -> T,
        ): T {
            val connection = URL(url).openConnection() as? HttpsURLConnection ?: throw IOException("Not secure: $url")
            try {
                connection.connectTimeout = TIMEOUT_MILLIS
                connection.readTimeout = TIMEOUT_MILLIS
                // The default would tell GitHub the phone's model and Android version.
                connection.setRequestProperty("User-Agent", "UtilityTrail")
                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    throw IOException("GitHub answered ${connection.responseCode}")
                }
                return read(connection)
            } finally {
                connection.disconnect()
            }
        }

        private companion object {
            const val LATEST = "https://api.github.com/repos/TrendySloth1001/utility-trail/releases/latest"
            const val TIMEOUT_MILLIS = 15_000
            const val BUFFER_BYTES = 32 * 1024
        }
    }
