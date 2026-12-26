package com.datagasto.app.util

data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
)

fun normalizeVersion(version: String): String =
    version.trim().removePrefix("v").removePrefix("V")

/** Compara versiones numéricas separadas por puntos; p. ej. 1.10.0 > 1.9.3. */
fun compareVersions(a: String, b: String): Int {
    val left = normalizeVersion(a).split(Regex("[^0-9]+")).filter { it.isNotEmpty() }.map { it.toIntOrNull() ?: 0 }
    val right = normalizeVersion(b).split(Regex("[^0-9]+")).filter { it.isNotEmpty() }.map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(left.size, right.size)) {
        val diff = (left.getOrNull(i) ?: 0).compareTo(right.getOrNull(i) ?: 0)
        if (diff != 0) return diff
    }
    return 0
}

fun isNewerVersion(candidate: String, current: String): Boolean =
    compareVersions(candidate, current) > 0

fun pickApkAsset(assets: List<ReleaseAsset>): ReleaseAsset? =
    assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
