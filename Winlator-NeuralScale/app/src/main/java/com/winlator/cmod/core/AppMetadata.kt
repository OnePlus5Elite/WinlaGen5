package com.winlator.cmod.core

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager

object AppMetadata {
    const val REPO = "OnePlus5Elite/WinlaGen5"
    const val GITHUB_URL = "https://github.com/$REPO"
    const val ISSUES_URL = "$GITHUB_URL/issues"
    const val RELEASES_URL = "$GITHUB_URL/releases"
    const val RELEASES_API = "https://api.github.com/repos/$REPO/releases"
    const val LATEST_RELEASE_API = "$RELEASES_API/latest"
    const val DEVELOPER = "OnePlus5Elite"
    const val DEVELOPER_URL = "https://github.com/$DEVELOPER"

    private const val ACTIONS_BUILD = "com.winlator.cmod.ACTIONS_BUILD"
    private val shaPattern = Regex("[0-9a-f]{40}")

    data class Build(val branch: String, val sha: String, val number: Long, val attempt: Long) {
        companion object {
            fun parse(value: String?): Build? {
                val parts = value?.split(':') ?: return null
                if (parts.size != 5 || parts[0] != "v1" || !shaPattern.matches(parts[2])) return null
                val number = parts[3].toLongOrNull()?.takeIf { it > 0 } ?: return null
                val attempt = parts[4].toLongOrNull()?.takeIf { it > 0 } ?: return null
                return Build(parts[1], parts[2], number, attempt)
            }
        }
    }

    fun installedBuild(info: PackageInfo): Build? =
        Build.parse(info.applicationInfo?.metaData?.getString(ACTIONS_BUILD))

    @Suppress("DEPRECATION")
    fun installedBuild(context: Context): Build? =
        installedBuild(context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_META_DATA))

    @Suppress("DEPRECATION")
    fun installedVersion(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

    fun versionFromTag(tag: String): String =
        tag.trim().removePrefix("v").removePrefix("V")

    fun isNewerTag(tag: String, installedVersion: String): Boolean {
        val next = versionParts(tag)
        val current = versionParts(installedVersion)
        if (next.isEmpty()) return false
        for (index in 0 until maxOf(next.size, current.size)) {
            val left = next.getOrElse(index) { 0 }
            val right = current.getOrElse(index) { 0 }
            if (left != right) return left > right
        }
        return false
    }

    private fun versionParts(value: String): List<Int> {
        val normalized = versionFromTag(value).substringBefore('-').substringBefore('+')
        if (normalized.isBlank()) return emptyList()
        return normalized.split('.').map { it.toIntOrNull() ?: 0 }
    }
}
