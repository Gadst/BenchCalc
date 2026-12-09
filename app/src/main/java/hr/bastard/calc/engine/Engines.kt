package hr.bastard.calc.engine


object ESeries {
    // Base values per decade
    val E6 = listOf(1.0, 1.5, 2.2, 3.3, 4.7, 6.8)
    val E12 = E6 + listOf(1.2, 1.8, 2.7, 3.9, 5.6, 8.2)
    val E24 = E12 + listOf(1.1, 1.3, 1.6, 2.0, 2.4, 3.0, 3.6, 4.3, 5.1, 6.2, 7.5, 9.1)
    val E96 = listOf(
        1.00,1.02,1.05,1.07,1.10,1.13,1.15,1.18,1.21,1.24,1.27,1.30,1.33,1.37,1.40,1.43,
        1.47,1.50,1.54,1.58,1.62,1.65,1.69,1.74,1.78,1.82,1.87,1.91,1.96,2.00,2.05,2.10,
        2.15,2.21,2.26,2.32,2.37,2.43,2.49,2.55,2.61,2.67,2.74,2.80,2.87,2.94,3.01,3.09,
        3.16,3.24,3.32,3.40,3.48,3.57,3.65,3.74,3.83,3.92,4.02,4.12,4.22,4.32,4.42,4.53,
        4.64,4.75,4.87,4.99,5.11,5.23,5.36,5.49,5.62,5.76,5.90,6.04,6.19,6.34,6.49,6.65,
        6.81,6.98,7.15,7.32,7.50,7.68,7.87,8.06,8.25,8.45,8.66,8.87,9.09,9.31,9.53,9.76
    )

    fun series(name: String) = when (name) {
        "E6" -> E6; "E12" -> E12; "E24" -> E24; else -> E96
    }

    fun nearest(value: Double, seriesName: String = "E24"): String {
        val base = series(seriesName)
        var best = base[0]; var bestDiff = Double.MAX_VALUE
        for (d in -2..6) {
            val mult = Math.pow(10.0, d.toDouble())
            for (b in base) {
                val v = b * mult
                val diff = kotlin.math.abs(v - value)
                if (diff < bestDiff) { bestDiff = diff; best = v }
            }
        }
        return formatOhms(best)
    }

    fun formatOhms(v: Double): String = when {
        v >= 1e6 -> fmt(v / 1e6) + " M"
        v >= 1e3 -> fmt(v / 1e3) + " k"
        v >= 1.0 -> fmt(v) + " "
        else -> fmt(v * 1e3) + " m" // rare
    }.trim()

    private fun fmt(v: Double): String {
        val r = kotlin.math.round(v * 100) / 100
        return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString()
    }
}

object OhmsLaw {
    /** Any two of u,v,i,r,p non-null -> solve the rest. Voltage in V, current A, resistance R, power W. */
    data class Result(val u: Double?, val i: Double?, val r: Double?, val p: Double?)

    fun solve(u: Double?, i: Double?, r: Double?, p: Double?): Result {
        var U = u; var I = i; var R = r; var P = p
        fun pu() { val p0 = P; val u0 = U; val i0 = I; if (p0 == null && u0 != null && i0 != null) P = u0 * i0 }
        fun pi() { val p0 = P; val u0 = U; val r0 = R; if (p0 == null && u0 != null && r0 != null) P = u0 * u0 / r0 }
        fun pr() { val p0 = P; val i0 = I; val r0 = R; if (p0 == null && i0 != null && r0 != null) P = i0 * i0 * r0 }
        fun ui() { val i0 = I; val u0 = U; val r0 = R; if (i0 == null && u0 != null && r0 != null) I = u0 / r0 }
        fun ur() { val r0 = R; val u0 = U; val i0 = I; if (r0 == null && u0 != null && i0 != null) R = u0 / i0 }
        fun ir() { val u0 = U; val i0 = I; val r0 = R; if (u0 == null && i0 != null && r0 != null) U = i0 * r0 }
        fun pir() { val i0 = I; val p0 = P; val r0 = R; if (i0 == null && p0 != null && r0 != null) I = kotlin.math.sqrt(p0 / r0) }
        fun pur() { val u0 = U; val p0 = P; val r0 = R; if (u0 == null && p0 != null && r0 != null) U = kotlin.math.sqrt(p0 * r0) }
        repeat(3) { pu(); pi(); pr(); ui(); ur(); ir(); pir(); pur() }
        return Result(U, I, R, P)
    }
}

object SmdResistor {
    /** code -> ohms. Supports 3-digit (472), 4-digit (4702), R notation (4R7), EIA-96 (01C). */
    fun decode(code: String): Double? {
        val c = code.trim().uppercase()
        return when {
            c.contains("R") -> c.replace("R", ".").toDoubleOrNull()?.let { if (c.startsWith("0R")) it else it } // milliohm forms like R047
            c.length == 3 && c.all { it.isDigit() } ->
                (c[0].digitToInt() * 10 + c[1].digitToInt()) * Math.pow(10.0, c[2].digitToInt().toDouble())
            c.length == 4 && c.all { it.isDigit() } ->
                (c[0].digitToInt() * 100 + c[1].digitToInt() * 10 + c[2].digitToInt()) * Math.pow(10.0, c[3].digitToInt().toDouble())
            c.length == 3 && c[2].isLetter() -> eia96(c)
            else -> null
        }
    }

    /** value -> standard code (3-digit E24 / EIA-96 for E96) */
    fun encode(v: Double): String {
        val e96 = listOf(
            1.00,1.02,1.05,1.07,1.10,1.13,1.15,1.18,1.21,1.24,1.27,1.30,1.33,1.37,1.40,1.43,
            1.47,1.50,1.54,1.58,1.62,1.65,1.69,1.74,1.78,1.82,1.87,1.91,1.96,2.00,2.05,2.10,
            2.15,2.21,2.26,2.32,2.37,2.43,2.49,2.55,2.61,2.67,2.74,2.80,2.87,2.94,3.01,3.09,
            3.16,3.24,3.32,3.40,3.48,3.57,3.65,3.74,3.83,3.92,4.02,4.12,4.22,4.32,4.42,4.53,
            4.64,4.75,4.87,4.99,5.11,5.23,5.36,5.49,5.62,5.76,5.90,6.04,6.19,6.34,6.49,6.65,
            6.81,6.98,7.15,7.32,7.50,7.68,7.87,8.06,8.25,8.45,8.66,8.87,9.09,9.31,9.53,9.76)
        val letters = "ABCDEFGHJKLMNPQRSTUVWXYZ" // EIA-96 multiplier letters (Z=0.001 skipped for simplicity: use standard set)
        val eiaLetters = "YZXABCDEFGHJKLMNP" // Z=0.001 Y=0.01 X=0.1 A=1 ...
        if (v <= 0) return "?"
        // normalized mantissa in [100, 1000)
        var mant = v; var exp = 0
        while (mant >= 1000) { mant /= 10; exp++ }
        while (mant < 100) { mant *= 10; exp-- }
        val m = Math.round(mant)
        if (e96.contains(m / 10.0)) {
            val idx = e96.indexOf(m / 10.0)
            val code = (idx + 1).toString().padStart(2, '0')
            val letterIdx = exp + 2 // Z(0.001)=0, Y=1, X=2, A=3 ...
            return if (letterIdx in eiaLetters.indices) code + eiaLetters[letterIdx] else "$m\u00D710^$exp"
        }
        // 3-digit E24
        val e24 = listOf(10,12,15,18,22,27,33,39,47,56,68,82)
        val best = e24.minBy { kotlin.math.abs(it - m/10.0) * 10 }
        val mm = best * 10 // mantissa 3-digit style
        var mm2 = mm.toDouble(); var ex = exp
        while (mm2 >= 1000) { mm2 /= 10; ex++ }
        while (mm2 < 100) { mm2 *= 10; ex-- }
        val twoDigit = (Math.round(mm2) / 10).toString().padStart(2, '0')
        val mult = ex + 3 // exp for mantissa/100: 47 -> 47*10^? ... standard: value = 2digits * 10^n
        // value = best(mantissa)*10^exp -> twoDigit*10^n where n = exp + (position compensation)
        val n = exp + (Math.log10(m/ (twoDigit.toDouble())) )
        val nR = Math.round(n).toInt()
        return if (nR in 0..9) "$twoDigit$nR" else "$m\u00D710^$exp"
    }

    private fun eia96(code: String): Double? {
        val e96 = listOf(
            1.00,1.02,1.05,1.07,1.10,1.13,1.15,1.18,1.21,1.24,1.27,1.30,1.33,1.37,1.40,1.43,
            1.47,1.50,1.54,1.58,1.62,1.65,1.69,1.74,1.78,1.82,1.87,1.91,1.96,2.00,2.05,2.10,
            2.15,2.21,2.26,2.32,2.37,2.43,2.49,2.55,2.61,2.67,2.74,2.80,2.87,2.94,3.01,3.09,
            3.16,3.24,3.32,3.40,3.48,3.57,3.65,3.74,3.83,3.92,4.02,4.12,4.22,4.32,4.42,4.53,
            4.64,4.75,4.87,4.99,5.11,5.23,5.36,5.49,5.62,5.76,5.90,6.04,6.19,6.34,6.49,6.65,
            6.81,6.98,7.15,7.32,7.50,7.68,7.87,8.06,8.25,8.45,8.66,8.87,9.09,9.31,9.53,9.76)
        val letters = mapOf('Z' to 0.001, 'Y' to 0.01, 'X' to 0.1, 'A' to 1.0, 'B' to 10.0,
            'C' to 100.0, 'D' to 1000.0, 'E' to 1e4, 'F' to 1e5)
        val num = code.substring(0, 2).toIntOrNull() ?: return null
        val mult = letters[code[2]] ?: return null
        if (num !in 1..96) return null
        return e96[num - 1] * mult
    }
}

object SmdCapacitor {
    /** "104" -> 100nF. Returns farads. */
    fun decode(code: String): Double? {
        val c = code.trim()
        val digits = c.filter { it.isDigit() }
        if (digits.length != 3) return null
        val pf = (digits[0].digitToInt() * 10 + digits[1].digitToInt()) * Math.pow(10.0, digits[2].digitToInt().toDouble())
        return pf // in pF actually
    }
}

object VoltageDivider {
    /** Given R1 (top), R2 (bottom), Vin -> Vout */
    fun vout(r1: Double, r2: Double, vin: Double) = vin * r2 / (r1 + r2)

    /** Target Vout from Vin -> best E24 pair. Returns R1, R2. */
    fun bestPair(vin: Double, voutWanted: Double, seriesName: String = "E24"): Pair<Double, Double> {
        val base = ESeries.series(seriesName)
        var best = 4.7 to 4.7; var bestErr = Double.MAX_VALUE
        for (d1 in 1..6) for (d2 in 1..6) {
            for (b1 in base) for (b2 in base) {
                val r1 = b1 * Math.pow(10.0, d1.toDouble())
                val r2 = b2 * Math.pow(10.0, d2.toDouble())
                if (r1 * r2 > 1e8) continue // sanity
                val err = kotlin.math.abs(vout(r1, r2, vin) - voutWanted)
                if (err < bestErr) { bestErr = err; best = r1 to r2 }
            }
        }
        return best
    }
}

object LedResistor {
    data class Result(val ohms: Double, val watts: Double)
    fun calc(vin: Double, vf: Double, mA: Double): Result? {
        if (mA <= 0 || vin <= vf) return null
        val r = (vin - vf) / (mA / 1000.0)
        val i = mA / 1000.0
        return Result(r, (vin - vf) * i)
    }
}

object Wire {
    /** Copper ampacity, short runs, conservative shop values per mm². */
    fun ampacity(mm2: Double): Double {
        val table = listOf(0.5 to 3.0, 0.75 to 6.0, 1.0 to 11.0, 1.5 to 14.0, 2.5 to 20.0,
            4.0 to 27.0, 6.0 to 34.0, 10.0 to 46.0, 16.0 to 61.0, 25.0 to 75.0)
        return table.lastOrNull { it.first <= mm2 + 0.001 }?.second
            ?: if (mm2 < 0.5) 3.0 else 75.0 + (mm2 - 25) * 2.2
    }

    /** Voltage drop: length(m, one-way), mm2 copper, load A -> V and %, at system V */
    fun voltageDrop(lengthM: Double, mm2: Double, amps: Double, systemV: Double): Pair<Double, Double> {
        val rho = 0.0175 // ohm·mm²/m copper
        val r = 2 * rho * lengthM / mm2 // round trip
        val drop = r * amps
        return drop to (drop / systemV * 100)
    }
}

object Fuse {
    /** next standard fuse above load*1.25 */
    val standard = listOf(0.5, 1.0, 2.0, 3.15, 4.0, 5.0, 6.3, 8.0, 10.0, 13.0, 16.0, 20.0, 25.0, 32.0, 40.0, 50.0, 63.0, 80.0, 100.0)
    fun next(amps: Double): Double = standard.firstOrNull { it >= amps * 1.25 } ?: amps * 1.25
}

object AdcDivider {
    /** R1 top, R2 bottom, Vin, vref (3.3/5.0), bits -> (vAtPin, counts, resolution mV) */
    data class Result(val pinV: Double, val counts: Long, val mvPerCount: Double)
    fun calc(r1: Double, r2: Double, vin: Double, vref: Double, bits: Int): Result? {
        if (vref <= 0) return null
        val pin = VoltageDivider.vout(r1, r2, vin)
        val clipped = pin.coerceAtMost(vref)
        val max = (1L shl bits) - 1
        val counts = Math.round(clipped / vref * max)
        return Result(pin, counts, vref * 1000 / max)
    }
}

object UnitConv {
    data class PairDef(val label: String, val factor: Double) // left * factor = right
    val categories = linkedMapOf(
        "Length" to listOf(PairDef("mm → in", 1.0 / 25.4), PairDef("cm → in", 1.0/2.54), PairDef("m → ft", 1.0/0.3048)),
        "Mass" to listOf(PairDef("kg → lb", 2.20462), PairDef("g → oz", 0.035274)),
        "Temp" to listOf(PairDef("°C → °F", 33.8)), // special
        "Pressure" to listOf(PairDef("bar → psi", 14.5038), PairDef("kPa → psi", 0.145038)),
        "Torque" to listOf(PairDef("Nm → ft·lb", 0.737562), PairDef("Nm → in·lb", 8.85075)),
        "Flow/Energy" to listOf(PairDef("Wh → Ah @12V", 1.0/12.0), PairDef("kJ → kcal", 0.239006))
    )
    fun convert(label: String, v: Double): Double = when (label) {
        "°C → °F" -> v * 9 / 5 + 32
        else -> categories.values.flatten().firstOrNull { it.label == label }?.let { v * it.factor } ?: v
    }
}

object Battery {
    /** runtime hours: Ah * v Pack V not needed if load in W and Wh known: Wh = Ah*V; 80% DoD for LiFePO4 */
    fun runtimeHours(ah: Double, packV: Double, loadW: Double, lifepo4: Boolean): Double {
        val dod = if (lifepo4) 0.8 else 1.0
        return ah * packV * dod / loadW
    }
}

object Solar {
    /** daily Wh from panels, peak-sun-hours, inverter eff */
    fun dailyWh(panelW: Double, count: Int, sunHours: Double, eff: Double = 0.85): Double =
        panelW * count * sunHours * eff
}


object TapDrill {
    // size -> coarse pitch, drill = size - pitch
    val coarse = mapOf(1.0 to 0.25, 1.2 to 0.25, 1.4 to 0.3, 1.6 to 0.35, 2.0 to 0.4,
        2.5 to 0.45, 3.0 to 0.5, 4.0 to 0.7, 5.0 to 0.8, 6.0 to 1.0, 8.0 to 1.25,
        10.0 to 1.5, 12.0 to 1.75, 14.0 to 2.0, 16.0 to 2.0, 18.0 to 2.5, 20.0 to 2.5,
        24.0 to 3.0, 30.0 to 3.5, 36.0 to 4.0)
    // fine pitch variants
    val fine = mapOf(4.0 to listOf(0.5), 5.0 to listOf(0.5), 6.0 to listOf(0.75),
        8.0 to listOf(0.75, 1.0), 10.0 to listOf(0.75, 1.0, 1.25), 12.0 to listOf(1.0, 1.25, 1.5),
        16.0 to listOf(1.0, 1.5), 20.0 to listOf(1.0, 1.5, 2.0))

    fun drillFor(size: Double, pitch: Double): Double = Math.round((size - pitch) * 10) / 10.0

    /** size (e.g. 3.0) -> list of "M5×0.8 → drill 4.2" strings */
    fun options(size: Double): List<String> {
        val out = mutableListOf<String>()
        val pitch = coarse[size] ?: return emptyList()
        out.add("M${fmt(size)} coarse ×${fmt(pitch)} → drill ${fmt(drillFor(size, pitch))} mm")
        fine[size]?.forEach { fp ->
            out.add("M${fmt(size)} fine ×${fmt(fp)} → drill ${fmt(drillFor(size, fp))} mm")
        }
        return out
    }

    fun fmt(v: Double): String = if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()
}

object ThreadFromDrill {
    /** given drill diameter -> which standard threads can be tapped */
    fun candidates(drill: Double): List<String> {
        val out = mutableListOf<String>()
        TapDrill.coarse.forEach { (size, pitch) ->
            val d = TapDrill.drillFor(size, pitch)
            if (kotlin.math.abs(d - drill) < 0.25) out.add("M${TapDrill.fmt(size)} coarse → drill ${TapDrill.fmt(d)}")
        }
        return out
    }
}
