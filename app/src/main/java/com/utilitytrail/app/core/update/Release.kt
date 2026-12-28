package com.utilitytrail.app.core.update

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A published version of the app. */
data class Release(
    val version: String,
    val notes: String,
    val page: String,
    val apkUrl: String,
    val apkBytes: Long,
    /** Of the APK, in lowercase hex. */
    val sha256: String,
)

/** Whether this version, such as "0.4.0", comes after [other]. Ignores a leading "v" and suffixes like "-debug". */
internal fun String.isNewerThan(other: String): Boolean {
    val mine = versionParts(this)
    val theirs = versionParts(other)
    for (index in 0 until maxOf(mine.size, theirs.size)) {
        val difference = mine.getOrElse(index) { 0 } - theirs.getOrElse(index) { 0 }
        if (difference != 0) return difference > 0
    }
    return false
}

private fun versionParts(version: String): List<Int> =
    version
        .removePrefix("v")
        .substringBefore('-')
        .split('.')
        .map { it.toIntOrNull() ?: 0 }

/** Reads GitHub's answer. Null if it has no APK that can be verified. */
internal fun parseRelease(json: String): Release? {
    val release = GitHubJson.decodeFromString<GitHubRelease>(json)
    val apk = release.assets.find { it.name.endsWith(".apk") } ?: return null
    val sha256 = apk.digest?.takeIf { it.startsWith(SHA_256) }?.removePrefix(SHA_256) ?: return null
    return Release(
        version = release.tag.removePrefix("v"),
        notes = release.body.orEmpty(),
        page = release.page,
        apkUrl = apk.url,
        apkBytes = apk.size,
        sha256 = sha256.lowercase(),
    )
}

/** The part of the release notes about what changed, as plain lines. The app says the rest itself. */
internal fun readableNotes(notes: String): List<String> =
    notes
        .lineSequence()
        .map { it.trim() }
        .takeWhile { !it.startsWith("**Install") && !it.startsWith("SHA-256") }
        .map { line ->
            line
                .replace(MarkdownLink, "$1")
                .replace("**", "")
                .replace("`", "")
                .trimStart('#', '-', '*', ' ')
        }.filter { it.isNotEmpty() && it != "New" }
        .toList()

@Serializable
private class GitHubRelease(
    @SerialName("tag_name") val tag: String,
    @SerialName("html_url") val page: String,
    val body: String? = null,
    val assets: List<GitHubAsset> = emptyList(),
)

@Serializable
private class GitHubAsset(
    val name: String,
    val size: Long,
    val digest: String? = null,
    @SerialName("browser_download_url") val url: String,
)

private val GitHubJson = Json { ignoreUnknownKeys = true }
private val MarkdownLink = Regex("""\[([^]]+)]\([^)]+\)""")
private const val SHA_256 = "sha256:"
