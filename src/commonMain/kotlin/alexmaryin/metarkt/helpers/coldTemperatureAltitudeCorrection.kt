package alexmaryin.metarkt.helpers

import kotlin.math.ceil

internal object ColdTemperatureCorrectionTable {
    private const val EPSILON = 1e-9

    private val heightsFt = intArrayOf(200, 300, 400, 500, 600, 700, 800, 900, 1000, 1500, 2000, 3000, 4000, 5000)
    private val temperaturesC = intArrayOf(10, 0, -10, -20, -30, -40, -50)
    private val correctionsFt = arrayOf(
        intArrayOf(10, 10, 10, 10, 20, 20, 20, 20, 20, 30, 40, 60, 80, 90),
        intArrayOf(20, 20, 30, 30, 40, 40, 50, 50, 60, 90, 120, 170, 230, 280),
        intArrayOf(20, 30, 40, 50, 60, 70, 80, 90, 100, 150, 200, 290, 390, 490),
        intArrayOf(30, 50, 60, 70, 90, 100, 120, 130, 140, 210, 280, 420, 570, 710),
        intArrayOf(40, 60, 80, 100, 120, 140, 150, 170, 190, 280, 380, 570, 760, 950),
        intArrayOf(50, 80, 100, 120, 150, 170, 190, 220, 240, 360, 480, 720, 970, 1210),
        intArrayOf(60, 90, 120, 150, 180, 210, 240, 270, 300, 450, 590, 890, 1190, 1500),
    )

    /**
     * Returns the interpolated correction in whole feet, rounded up to the next whole foot so the
     * result never under-corrects. Returns 0 when the reported temperature is above the table's
     * warmest column (+10 C), where no cold-temperature correction is required.
     */
    fun correctionFor(heightAboveAirportFt: Int, reportedTemperatureC: Int): Int {
        if (reportedTemperatureC > temperaturesC.first()) return 0
        val rawCorrection = correctionForDouble(heightAboveAirportFt, reportedTemperatureC)
        return ceil(rawCorrection - EPSILON).toInt().coerceAtLeast(0)
    }

    /**
     * Rounds a positive correction up to the next whole 100 ft, as permitted for final-segment
     * MDA/DA corrections by FAA AIM 7-3-5. Values already on a 100-ft boundary are unchanged.
     */
    fun roundUpToNextHundred(correctionFt: Int): Int =
        if (correctionFt <= 0) 0 else ((correctionFt + 99) / 100) * 100

    private fun correctionForDouble(heightAboveAirportFt: Int, reportedTemperatureC: Int): Double {
        val heightIndices = heightsFt.boundingIndices(heightAboveAirportFt)
        val temperatureIndices = temperaturesC.boundingIndicesDescending(reportedTemperatureC)

        val (hLower, hUpper) = heightIndices
        val (tLower, tUpper) = temperatureIndices

        val h0 = heightsFt[hLower]
        val h1 = heightsFt[hUpper]
        val t0 = temperaturesC[tLower]
        val t1 = temperaturesC[tUpper]

        val c00 = correctionsFt[tLower][hLower]
        val c01 = correctionsFt[tLower][hUpper]
        val c10 = correctionsFt[tUpper][hLower]
        val c11 = correctionsFt[tUpper][hUpper]

        val c0 = interpolate(heightAboveAirportFt, h0, h1, c00.toDouble(), c01.toDouble())
        val c1 = interpolate(heightAboveAirportFt, h0, h1, c10.toDouble(), c11.toDouble())
        return interpolate(reportedTemperatureC, t0, t1, c0, c1)
    }

    private fun interpolate(value: Int, v0: Int, v1: Int, c0: Double, c1: Double): Double {
        if (v0 == v1) return c0
        val fraction = (value - v0).toDouble() / (v1 - v0)
        return c0 + fraction * (c1 - c0)
    }

    private fun IntArray.boundingIndices(value: Int): Pair<Int, Int> {
        val upperIndex = indexOfFirst { value <= it }.let { if (it == -1) lastIndex else it }
        val lowerIndex = if (upperIndex > 0 && value < this[upperIndex]) upperIndex - 1 else upperIndex
        return lowerIndex to upperIndex
    }

    private fun IntArray.boundingIndicesDescending(value: Int): Pair<Int, Int> {
        val upperIndex = indexOfFirst { value >= it }.let { if (it == -1) lastIndex else it }
        val lowerIndex = if (upperIndex > 0 && value > this[upperIndex]) upperIndex - 1 else upperIndex
        return lowerIndex to upperIndex
    }
}

/**
 * Applies the FAA/ICAO cold-temperature correction table (AIM TBL 7-3-1) to an indicated height
 * above airport elevation.
 *
 * The correction is bilinearly interpolated between table heights and temperatures and rounded up
 * to the next whole foot so it never under-corrects. Heights below 200 ft use the 200 ft column;
 * heights above 5000 ft use the 5000 ft column as permitted by AIM; temperatures below -50 C use
 * the -50 C column. Temperatures above +10 C require no cold-temperature correction and return
 * the published height unchanged.
 *
 * @param heightAboveAirportFt height above airport/reporting station elevation in feet
 * @param reportedTemperatureC reported airport temperature in Celsius
 * @return corrected height above airport elevation in feet
 */
public fun coldTemperatureCorrectedAltitude(heightAboveAirportFt: Int, reportedTemperatureC: Int): Int =
    heightAboveAirportFt + ColdTemperatureCorrectionTable.correctionFor(heightAboveAirportFt, reportedTemperatureC)

/**
 * Calculates cold temperature corrections using the FAA segment-based method (AIM 7-3-5, with
 * worked example in AIM 7-3-6).
 *
 * According to FAA guidance, corrections should be applied by segment:
 * - **Intermediate Segment** (FAF/PFAF through IAF): Use ONE correction based on FAF/PFAF height
 *   above airport, applied to all fixes in the segment (IAFs, stepdown fixes, FAF)
 * - **Final Segment** (MDA/DA): Use correction based on MDA/DA height above airport
 * - **Missed Approach Segment**: Use correction based on final missed approach holding altitude
 *
 * Interpolated corrections are rounded up to whole feet to avoid under-correcting. For the final
 * segment, FAA AIM 7-3-5 permits using the interpolated correction as-is or rounding it up to the
 * next 100 ft; with `roundUpForSafety = true` the returned final correction is rounded up to the
 * next whole 100 ft. The height above airport is never rounded to a table value.
 *
 * @param fafAltitude The published altitude of the Final Approach Fix/PFAF (MSL, feet)
 * @param mdaAltitude The published Minimum Descent Altitude (or Decision Altitude) (MSL, feet)
 * @param airportElevation The airport/reporting station elevation (MSL, feet)
 * @param reportedTemperatureC The reported temperature at the airport in Celsius
 * @param roundUpForSafety If true (recommended), rounds the final-segment correction up to the next
 *        whole 100 ft per FAA guidance. Default is true.
 * @param missedApproachHoldingAltitude Optional published final missed approach holding altitude
 *        (MSL, feet). When provided, [ColdTemperatureCorrections.missedApproachCorrection] is
 *        calculated using its height above the airport.
 * @return A [ColdTemperatureCorrections] object containing corrections for each segment
 */
public fun calculateColdTemperatureCorrections(
    fafAltitude: Int,
    mdaAltitude: Int,
    airportElevation: Int,
    reportedTemperatureC: Int,
    roundUpForSafety: Boolean = true,
    missedApproachHoldingAltitude: Int? = null
): ColdTemperatureCorrections {
    val fafHeightAboveAirport = fafAltitude - airportElevation
    val mdaHeightAboveAirport = mdaAltitude - airportElevation

    // Intermediate segment: use exact FAF height above airport
    val intermediateCorrection = ColdTemperatureCorrectionTable.correctionFor(
        fafHeightAboveAirport,
        reportedTemperatureC
    )

    // Final segment: use MDA/DA height; optionally round the correction up to next 100 ft
    val finalCorrection = ColdTemperatureCorrectionTable.correctionFor(
        mdaHeightAboveAirport,
        reportedTemperatureC
    ).let { correction ->
        if (roundUpForSafety) ColdTemperatureCorrectionTable.roundUpToNextHundred(correction) else correction
    }

    val missedCorrection = missedApproachHoldingAltitude?.let { altitude ->
        ColdTemperatureCorrectionTable.correctionFor(
            altitude - airportElevation,
            reportedTemperatureC
        )
    }

    return ColdTemperatureCorrections(
        intermediateSegmentCorrection = intermediateCorrection,
        finalSegmentCorrection = finalCorrection,
        fafHeightAboveAirport = fafHeightAboveAirport,
        mdaHeightAboveAirport = mdaHeightAboveAirport,
        missedApproachCorrection = missedCorrection
    )
}

/**
 * Holds cold temperature corrections for different approach segments.
 *
 * @property intermediateSegmentCorrection Correction to apply to all fixes in the intermediate
 * segment (FAF/PFAF through IAF), based on the FAF height above airport
 * @property finalSegmentCorrection Correction to apply to MDA/DA and final segment stepdown fixes,
 * based on the MDA/DA height above airport, optionally rounded up to the next 100 ft
 * @property fafHeightAboveAirport Height of FAF above airport elevation
 * @property mdaHeightAboveAirport Height of MDA above airport elevation (actual)
 * @property mdaHeightAboveAirportRounded Deprecated compatibility property; FAA guidance does not
 * round the height to a table value, so this always equals [mdaHeightAboveAirport]
 * @property missedApproachCorrection Optional correction for the final missed approach holding
 * altitude, based on its height above airport
 */
public data class ColdTemperatureCorrections(
    public val intermediateSegmentCorrection: Int,
    public val finalSegmentCorrection: Int,
    public val fafHeightAboveAirport: Int,
    public val mdaHeightAboveAirport: Int,
    @Deprecated(
        "FAA guidance does not round height above airport to a table value; this always equals mdaHeightAboveAirport.",
        ReplaceWith("mdaHeightAboveAirport")
    )
    public val mdaHeightAboveAirportRounded: Int = mdaHeightAboveAirport,
    public val missedApproachCorrection: Int? = null
) {
    /**
     * Calculates the corrected altitude for a fix in the intermediate segment (FAF/PFAF through IAF).
     *
     * @param publishedAltitude The published altitude of the fix (MSL, feet)
     * @return The corrected altitude (MSL, feet)
     */
    public fun correctIntermediateSegment(publishedAltitude: Int): Int =
        publishedAltitude + intermediateSegmentCorrection

    /**
     * Calculates the corrected altitude for the MDA/DA or final segment stepdown fixes.
     *
     * @param publishedAltitude The published MDA/DA or stepdown fix altitude (MSL, feet)
     * @return The corrected altitude (MSL, feet)
     */
    public fun correctFinalSegment(publishedAltitude: Int): Int =
        publishedAltitude + finalSegmentCorrection

    /**
     * Calculates the corrected altitude for the final missed approach holding fix.
     *
     * If [missedApproachCorrection] is null (no missedApproachHoldingAltitude was provided to
     * [calculateColdTemperatureCorrections]), the published altitude is returned unchanged.
     *
     * @param publishedAltitude The published missed approach holding altitude (MSL, feet)
     * @return The corrected altitude (MSL, feet)
     */
    public fun correctMissedApproachSegment(publishedAltitude: Int): Int =
        publishedAltitude + (missedApproachCorrection ?: 0)
}
