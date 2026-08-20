package com.reolinktv.core.domain.version

/**
 * A dotted numeric version, e.g. "0.1.0". Comparison is numeric per segment,
 * with missing trailing segments treated as zero ("1.2" == "1.2.0").
 */
@JvmInline
value class Version(val value: String) : Comparable<Version> {

    init {
        require(value.isNotBlank()) { "Version must not be blank" }
    }

    private val parts: List<Int> get() = parse(value)

    override fun compareTo(other: Version): Int = compare(parts, other.parts)

    companion object {
        /** Strips a leading "v"/"V" (Git release-tag style) before comparing. */
        fun fromTag(raw: String): Version = Version(raw.trim().removePrefix("v").removePrefix("V"))

        private fun compare(a: List<Int>, b: List<Int>): Int {
            val length = maxOf(a.size, b.size)
            for (i in 0 until length) {
                val x = a.getOrElse(i) { 0 }
                val y = b.getOrElse(i) { 0 }
                if (x != y) return x.compareTo(y)
            }
            return 0
        }

        private fun parse(raw: String): List<Int> =
            raw.split('.').map { it.toIntOrNull() ?: 0 }
    }
}
