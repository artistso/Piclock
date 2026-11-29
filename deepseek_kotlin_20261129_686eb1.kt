package com.piclock.data

object PiDigits {
    /** Small synchronous fallback for first-frame rendering. */
    const val FALLBACK: String =
        "141592653589793238462643383279502884197169399375105820974944" +
        "592307816406286208998628034825342117067982148086513282306647" +
        "093844609550582231725359408128481117450284102701938521105559"

    /** Result of a time-in-π search. */
    data class Match(val query: String, val matched: String, val offset: Int)

    /**
     * Search [query] in [pool]. If the full string isn't present, we try
     * progressively shorter suffixes (dropping leading chars) down to length 3.
     * This lets "1422" fall back to "422", but never to ambiguous 2-digit noise.
     */
    fun search(query: String, pool: String): Match? {
        if (query.isEmpty() || pool.isEmpty()) return null
        var q = query
        while (q.length >= 3) {
            val idx = pool.indexOf(q)
            if (idx >= 0) return Match(query, q, idx + 1) // 1-based decimal index
            q = q.drop(1)
        }
        return null
    }
}