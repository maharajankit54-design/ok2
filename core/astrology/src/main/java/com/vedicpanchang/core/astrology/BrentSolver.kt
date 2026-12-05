package com.vedicpanchang.core.astrology

import kotlin.math.abs

/**
 * Brent's root-finding method (< 1 second precision for Panchang & planetary ingress).
 */
object BrentSolver {
    fun findRoot(
        aInit: Double,
        bInit: Double,
        tol: Double = 1e-6, // ~0.086 seconds in Julian Days
        maxIter: Int = 80,
        f: (Double) -> Double
    ): Double {
        var a = aInit
        var b = bInit
        var fa = f(a)
        var fb = f(b)
        if (abs(fa) < 1e-12) return a
        if (abs(fb) < 1e-12) return b
        if (fa * fb > 0.0) {
            return if (abs(fa) < abs(fb)) a else b
        }

        var c = a
        var fc = fa
        var d = b - a
        var e = d

        for (iter in 0 until maxIter) {
            if (fb * fc > 0.0) {
                c = a
                fc = fa
                d = b - a
                e = d
            }
            if (abs(fc) < abs(fb)) {
                a = b; b = c; c = a
                fa = fb; fb = fc; fc = fa
            }
            val tol1 = 2.0 * 2.220446049250313e-16 * abs(b) + 0.5 * tol
            val xm = 0.5 * (c - b)
            if (abs(xm) <= tol1 || abs(fb) < 1e-12) return b

            if (abs(e) >= tol1 && abs(fa) > abs(fb)) {
                val s = fb / fa
                val p: Double
                val q: Double
                if (a == c) {
                    p = 2.0 * xm * s
                    q = 1.0 - s
                } else {
                    val qRatio = fa / fc
                    val r = fb / fc
                    p = s * (2.0 * xm * qRatio * (qRatio - r) - (b - a) * (r - 1.0))
                    q = (qRatio - 1.0) * (r - 1.0) * (s - 1.0)
                }
                val pAdj = if (p > 0.0) -p else p
                val qAdj = if (p > 0.0) q else -q
                if (2.0 * abs(pAdj) < minOf(3.0 * xm * qAdj - abs(tol1 * qAdj), abs(e * qAdj))) {
                    e = d
                    d = -pAdj / qAdj
                } else {
                    d = xm
                    e = d
                }
            } else {
                d = xm
                e = d
            }
            a = b
            fa = fb
            b += if (abs(d) > tol1) d else if (xm > 0.0) tol1 else -tol1
            fb = f(b)
        }
        return b
    }

    /** Signed shortest angular difference (current - target) in (-180, +180]. */
    fun signedAngleDiff(currentDeg: Double, targetDeg: Double): Double {
        var diff = (currentDeg - targetDeg) % 360.0
        if (diff > 180.0) diff -= 360.0
        if (diff <= -180.0) diff += 360.0
        return diff
    }
}
