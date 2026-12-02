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

    fun isValidVersion(value: String): Boolean = SemVersion.parse(value) != null

    fun isNewerTag(tag: String, installedVersion: String): Boolean {
        val next = SemVersion.parse(tag) ?: return false
        val current = SemVersion.parse(installedVersion) ?: return false
        if (isLegacyForkVersion(current)) {
            return compareNumericVersions(next.core.firstOrNull() ?: "0", "1") >= 0
        }
        return next > current
    }

    /** Returns a positive value when [left] is newer than [right]. */
    fun compareVersions(left: String, right: String): Int {
        val a = SemVersion.parse(left) ?: return 0
        val b = SemVersion.parse(right) ?: return 0
        return a.compareTo(b)
    }

    private fun isLegacyForkVersion(version: SemVersion): Boolean =
        version.pre.isEmpty() && version.core.size >= 2 &&
            version.core[0] == "5" && version.core[1] == "0"

    private data class SemVersion(val core: List<String>, val pre: List<String>) : Comparable<SemVersion> {
        override fun compareTo(other: SemVersion): Int {
            val segments = maxOf(core.size, other.core.size)
            for (index in 0 until segments) {
                val result = compareNumericVersions(
                    core.getOrElse(index) { "0" },
                    other.core.getOrElse(index) { "0" }
                )
                if (result != 0) return result
            }
            if (pre.isEmpty() && other.pre.isEmpty()) return 0
            if (pre.isEmpty()) return 1
            if (other.pre.isEmpty()) return -1
            val identifiers = maxOf(pre.size, other.pre.size)
            for (index in 0 until identifiers) {
                if (index >= pre.size) return -1
                if (index >= other.pre.size) return 1
                val left = pre[index]
                val right = other.pre[index]
                val leftNumeric = left.all { it.isDigit() }
                val rightNumeric = right.all { it.isDigit() }
                val result = when {
                    leftNumeric && rightNumeric -> compareNumericVersions(left, right)
                    leftNumeric -> -1
                    rightNumeric -> 1
                    else -> left.compareTo(right)
                }
                if (result != 0) return result
            }
            return 0
        }

        companion object {
            fun parse(value: String): SemVersion? {
                val raw = value.trim().removePrefix("v").removePrefix("V")
                if (raw.isBlank()) return null
                val withoutBuild = raw.substringBefore('+')
                val dash = withoutBuild.indexOf('-')
                val corePart = if (dash >= 0) withoutBuild.substring(0, dash) else withoutBuild
                val prePart = if (dash >= 0) withoutBuild.substring(dash + 1) else ""
                if (dash >= 0 && prePart.isBlank()) return null
                val core = corePart.split('.').map { segment ->
                    if (segment.isEmpty() || !segment.all { it.isDigit() }) return null
                    segment.trimStart('0').ifEmpty { "0" }
                }
                if (core.isEmpty()) return null
                val pre = if (prePart.isEmpty()) emptyList() else prePart.split('.')
                return SemVersion(core, pre)
            }
        }
    }

}

private fun compareNumericVersions(left: String, right: String): Int {
    val a = left.trimStart('0').ifEmpty { "0" }
    val b = right.trimStart('0').ifEmpty { "0" }
    if (a.length != b.length) return a.length.compareTo(b.length)
    return a.compareTo(b)
}
