package alexmaryin.metarkt.helpers

import kotlin.test.Test
import kotlin.test.assertEquals

class ColdTemperatureAltitudeCorrectionTest {

    private val missoElevationFt = 3206

    @Test
    fun `should return exact table value on grid point`() {
        assertEquals(1100, coldTemperatureCorrectedAltitude(heightAboveAirportFt = 1000, reportedTemperatureC = -10))
    }

    @Test
    fun `should interpolate for height and temperature between grid points`() {
        // 2994 ft at -12 C: bilinear interpolation gives ~315.4 ft, rounded up to 316 ft
        val correction = ColdTemperatureCorrectionTable.correctionFor(2994, -12)
        assertEquals(316, correction)
    }

    @Test
    fun `should interpolate for height and temperature - Missoula MDA example`() {
        // 1314 ft at -12 C: bilinear interpolation gives ~141.9 ft, rounded up to 142 ft
        val correction = ColdTemperatureCorrectionTable.correctionFor(1314, -12)
        assertEquals(142, correction)
    }

    @Test
    fun `should interpolate temperature between -10 and -20 at 3000 ft`() {
        // At 3000 ft: -10 C = 290, -20 C = 420. At -12 C exact = 316
        val correction = ColdTemperatureCorrectionTable.correctionFor(3000, -12)
        assertEquals(316, correction)
    }

    @Test
    fun `should interpolate height between 1000 and 1500 at -10C and round up to whole feet`() {
        // At -10 C: 1000 ft = 100, 1500 ft = 150
        // At 1314 ft: 100 + (314/500) * 50 = 131.4, rounded up to 132
        val correction = ColdTemperatureCorrectionTable.correctionFor(1314, -10)
        assertEquals(132, correction)
    }

    @Test
    fun `should handle exact grid point without interpolation`() {
        assertEquals(290, ColdTemperatureCorrectionTable.correctionFor(3000, -10))
        assertEquals(420, ColdTemperatureCorrectionTable.correctionFor(3000, -20))
        assertEquals(150, ColdTemperatureCorrectionTable.correctionFor(1500, -10))
        assertEquals(210, ColdTemperatureCorrectionTable.correctionFor(1500, -20))
    }

    @Test
    fun `should clamp values outside table bounds`() {
        // Height above max (5000 ft) uses 5000 ft column; temperature below -50 C uses -50 C
        val correction = ColdTemperatureCorrectionTable.correctionFor(6000, -60)
        assertEquals(1500, correction)
    }

    @Test
    fun `should return no correction above plus 10C`() {
        assertEquals(0, ColdTemperatureCorrectionTable.correctionFor(1000, 20))
        assertEquals(0, ColdTemperatureCorrectionTable.correctionFor(3000, 11))
        assertEquals(1000, coldTemperatureCorrectedAltitude(1000, 20))
        // +10 C is still within the table and uses the +10 C column
        assertEquals(20, ColdTemperatureCorrectionTable.correctionFor(1000, 10))
    }

    @Test
    fun `should correct Missoula FAF altitude at -20C`() {
        // SUPPY (FAF): 6200 ft, airport elevation 3206 ft -> height 2994 ft
        val heightAboveAirport = 6200 - missoElevationFt
        val correction = ColdTemperatureCorrectionTable.correctionFor(heightAboveAirport, -20)
        val correctedAltitude = 6200 + correction
        assertEquals(6620, correctedAltitude) // 6200 + 420 = 6620
    }

    @Test
    fun `should correct Missoula IAF altitude at -20C`() {
        // LANNY/CHARL/ODIRE (IAF): 9400 ft -> height 6194 ft, clamped to 5000 ft
        val heightAboveAirport = 9400 - missoElevationFt
        val correction = ColdTemperatureCorrectionTable.correctionFor(heightAboveAirport, -20)
        val correctedAltitude = 9400 + correction
        // At 5000 ft, -20 C: correction is 710 ft
        assertEquals(10110, correctedAltitude)
    }

    @Test
    fun `should correct Missoula LP MDA at -20C`() {
        // LP MDA: 4520 ft -> height 1314 ft
        val heightAboveAirport = 4520 - missoElevationFt
        val correction = ColdTemperatureCorrectionTable.correctionFor(heightAboveAirport, -20)
        val correctedAltitude = 4520 + correction
        // Interpolated correction at 1314 ft, -20 C: 183.96 -> rounded up to 184 ft
        assertEquals(4704, correctedAltitude)
    }

    @Test
    fun `should calculate Missoula corrections using FAA segment-based method at -12C`() {
        // FAA AIM 7-3-6 Example: Missoula RNAV (GPS) Y RWY 12
        // Airport elevation: 3,206 ft, Temperature: -12 C
        // FAF (SUPPY): 6,200 ft, MDA: 4,520 ft, MA holding: 12,000 ft
        val corrections = calculateColdTemperatureCorrections(
            fafAltitude = 6200,
            mdaAltitude = 4520,
            airportElevation = missoElevationFt,
            reportedTemperatureC = -12,
            roundUpForSafety = true,
            missedApproachHoldingAltitude = 12000
        )

        // Intermediate segment correction based on FAF height (2994 ft above airport): ~315.4 -> 316 ft
        assertEquals(316, corrections.intermediateSegmentCorrection)

        // Final segment correction based on MDA height (1314 ft): ~141.9 -> 142 ft,
        // then rounded up to next 100 ft for safety -> 200 ft (FAA permitted option)
        assertEquals(200, corrections.finalSegmentCorrection)
        assertEquals(1314, corrections.mdaHeightAboveAirport)

        // Missed approach holding altitude height above airport 12000 - 3206 = 8794 ft,
        // clamped to 5000 ft column; at -12 C exact = 534 ft
        assertEquals(534, corrections.missedApproachCorrection)

        // Intermediate segment fixes (IAFs and stepdown fixes) use the FAF correction
        assertEquals(9716, corrections.correctIntermediateSegment(9400)) // LANNY/CHARL/ODIRE
        assertEquals(7316, corrections.correctIntermediateSegment(7000)) // CALIP
        assertEquals(6516, corrections.correctIntermediateSegment(6200)) // SUPPY (FAF)

        // Final segment MDA: 4520 + 200 = 4720
        assertEquals(4720, corrections.correctFinalSegment(4520))

        // Missed approach holding fix: 12000 + 534 = 12534
        assertEquals(12534, corrections.correctMissedApproachSegment(12000))
    }

    @Test
    fun `should use exact interpolated correction when final rounding is disabled`() {
        val corrections = calculateColdTemperatureCorrections(
            fafAltitude = 6200,
            mdaAltitude = 4520,
            airportElevation = missoElevationFt,
            reportedTemperatureC = -12,
            roundUpForSafety = false
        )

        // 1314 ft at -12 C = 141.9 -> rounded up to whole foot 142
        assertEquals(142, corrections.finalSegmentCorrection)
        assertEquals(4662, corrections.correctFinalSegment(4520))
        // No missed approach altitude was supplied
        assertEquals(12000, corrections.correctMissedApproachSegment(12000))
    }

    @Test
    fun `should compare individual corrections with segment-based corrections`() {
        // Individual corrections (not the FAA segment method):
        val lannyIndividual = ColdTemperatureCorrectionTable.correctionFor(9400 - missoElevationFt, -12) // 534
        val suppyIndividual = ColdTemperatureCorrectionTable.correctionFor(6200 - missoElevationFt, -12) // 316
        val mdaIndividual = ColdTemperatureCorrectionTable.correctionFor(4520 - missoElevationFt, -12) // 142

        val corrections = calculateColdTemperatureCorrections(
            fafAltitude = 6200,
            mdaAltitude = 4520,
            airportElevation = missoElevationFt,
            reportedTemperatureC = -12,
            roundUpForSafety = true
        )

        // Segment-based intermediate correction (316 ft) is lower than individual IAF correction (534 ft)
        assertEquals(9934, 9400 + lannyIndividual)
        assertEquals(9716, corrections.correctIntermediateSegment(9400))
        assertEquals(6516, 6200 + suppyIndividual)
        assertEquals(6516, corrections.correctIntermediateSegment(6200))

        // Segment-based final correction applies the optional 100-ft upward rounding (200 ft)
        assertEquals(4662, 4520 + mdaIndividual)
        assertEquals(4720, corrections.correctFinalSegment(4520))
    }

    @Test
    fun `should round corrections up to next full hundred feet`() {
        assertEquals(0, ColdTemperatureCorrectionTable.roundUpToNextHundred(0))
        assertEquals(100, ColdTemperatureCorrectionTable.roundUpToNextHundred(100))
        assertEquals(200, ColdTemperatureCorrectionTable.roundUpToNextHundred(101))
        assertEquals(200, ColdTemperatureCorrectionTable.roundUpToNextHundred(150))
        assertEquals(200, ColdTemperatureCorrectionTable.roundUpToNextHundred(200))
        assertEquals(400, ColdTemperatureCorrectionTable.roundUpToNextHundred(316))
    }
}
