package com.winlator.cmod.core

import android.app.Activity
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

internal object GitHubReleases {
    private const val MAX_BYTES = 2L * 1024 * 1024 * 1024
    private val digestPattern = Regex("[0-9a-fA-F]{64}")
    private val client = OkHttpClient.Builder().connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS).build()

    data class Release(
        val tag: String,
        val version: String,
        val prerelease: Boolean,
        val size: Long,
        val digest: String,
        val url: String,
        val notes: String
    )

    fun available(activity: Activity, development: Boolean): UpstreamUpdates.AvailableUpdate? {
        val release = latest(development, AppMetadata.installedVersion(activity)) ?: return null
        val manifest = JSONObject()
            .put("packageName", activity.packageName)
            .put("versionName", release.version)
            .put("size", release.size)
            .put("sha256", release.digest)
            .put("apkUrl", release.url)
            .put("notes", release.notes)
        return UpstreamUpdates.AvailableUpdate(development, manifest = manifest, release = release)
    }

    private fun latest(development: Boolean, installedVersion: String): Release? {
        val payload = body(AppMetadata.RELEASES_API + "?per_page=100") ?: return null
        val releases = JSONArray(payload)
        return (0 until releases.length()).asSequence()
            .mapNotNull { releases.optJSONObject(it) }
            .filter { !it.optBoolean("draft") }
            .filter { development || !it.optBoolean("prerelease") }
            .mapNotNull(::parse)
            .filter { AppMetadata.isNewerTag(it.tag, installedVersion) }
            .maxWithOrNull { left, right -> AppMetadata.compareVersions(left.tag, right.tag) }
    }

    private fun parse(value: JSONObject): Release? {
        val tag = value.optString("tag_name").trim()
        val version = AppMetadata.versionFromTag(tag)
        if (tag.isBlank() || version.isBlank() || !AppMetadata.isValidVersion(tag)) return null
        val assets = value.optJSONArray("assets") ?: return null
        val asset = (0 until assets.length()).asSequence()
            .mapNotNull { assets.optJSONObject(it) }
            .filter { it.optString("name").endsWith(".apk", true) }
            .filter { it.optString("state").ifBlank { "uploaded" } == "uploaded" }
            .firstOrNull { candidate ->
                val digest = candidate.optString("digest").removePrefix("sha256:")
                val size = candidate.optLong("size")
                candidate.optString("browser_download_url").startsWith("https://") &&
                    digestPattern.matches(digest) && size in 1..MAX_BYTES
            } ?: return null
        return Release(
            tag = tag,
            version = version,
            prerelease = value.optBoolean("prerelease"),
            size = asset.optLong("size"),
            digest = asset.optString("digest").removePrefix("sha256:").lowercase(),
            url = asset.optString("browser_download_url"),
            notes = value.optString("body")
        )
    }

    private fun body(url: String): String? {
        val request = Request.Builder().url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "WinlaGen5-Updater")
            .build()
        return client.newCall(request).execute().use { response ->
            if (response.code == 404) return@use null
            check(response.isSuccessful) { "GitHub update check failed (HTTP " + response.code + ")" }
            response.body?.string() ?: error("Empty GitHub response")
        }
    }
}
