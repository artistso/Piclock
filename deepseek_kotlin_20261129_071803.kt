package com.piclock.data

import java.math.BigInteger

/**
 * Unbounded spigot algorithm for π — Gibbons (2006),
 * "Unbounded Spigot Algorithms for the Digits of Pi".
 *
 * Yields the integer part (3) first, then decimals, computing each
 * digit in O(n) BigInteger work. 3,000 digits ≈ 400–600 ms on modern
 * hardware, so we run it on Dispatchers.Default and cache the result.
 */
object PiSpigot {
    private val TWO = BigInteger.TWO
    private val THREE = BigInteger.valueOf(3)
    private val FOUR = BigInteger.valueOf(4)
    private val SEVEN = BigInteger.valueOf(7)
    private val TEN = BigInteger.TEN

    /** Returns [count] decimals of π (the leading `3.` is dropped). */
    fun decimals(count: Int): String {
        val sb = StringBuilder(count + 1)
        var q = BigInteger.ONE; var r = BigInteger.ZERO; var t = BigInteger.ONE
        var k = BigInteger.ONE; var n = THREE;           var l = THREE

        while (sb.length < count + 1) {
            if (FOUR * q + r - t < n * t) {
                sb.append(n)
                val nq = TEN * q
                val nr = TEN * (r - n * t)
                val nn = (TEN * (THREE * q + r)) / t - TEN * n
                q = nq; r = nr; n = nn
            } else {
                val nq = q * k
                val nr = (TWO * q + r) * l
                val nt = t * l
                val nk = k + BigInteger.ONE
                val nn = (q * (SEVEN * k + TWO) + r * l) / nt
                val nl = l + TWO
                q = nq; r = nr; t = nt; k = nk; n = nn; l = nl
            }
        }
        return sb.substring(1) // drop the integer '3'
    }
}