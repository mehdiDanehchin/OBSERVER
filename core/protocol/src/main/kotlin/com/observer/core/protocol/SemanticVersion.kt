package com.observer.core.protocol

/**
 * A `major.minor.patch` version. Protocol versions are compared, not sorted as text.
 * A version with a different major version is not compatible.
 */
data class SemanticVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<SemanticVersion> {

    override fun compareTo(other: SemanticVersion): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        return patch.compareTo(other.patch)
    }

    /** Same major version means an existing session can still be read. */
    fun isCompatibleWith(other: SemanticVersion): Boolean = major == other.major

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        private val PATTERN = Regex("^(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)$")
        private const val MAX_PART = 1_000_000

        /** Returns null when the text is not a canonical three-part version. */
        fun parseOrNull(text: String): SemanticVersion? {
            val match = PATTERN.matchEntire(text) ?: return null
            val parts = match.groupValues.drop(1).map { it.toIntOrNull() ?: return null }
            if (parts.any { it > MAX_PART }) return null
            return SemanticVersion(parts[0], parts[1], parts[2])
        }
    }
}
