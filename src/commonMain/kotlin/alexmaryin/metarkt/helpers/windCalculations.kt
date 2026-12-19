package alexmaryin.metarkt.helpers

import alexmaryin.metarkt.models.Wind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * @param runwayHeadingTrue true course of runway in degrees.
 * @return [WindComponent] which contains headwind and crosswind components in the same speed unit
 * as [Wind.speedUnits] (the component values use the `speed` magnitude without unit conversion).
 * Also, boolean flag `fromLeft`: true when the wind blows FROM the pilot's left side
 * (source-of-wind perspective, standard aviation convention); false for a right crosswind and for
 * zero-crosswind cases (direct headwind/tailwind). For variable winds, the stored `direction`
 * value is used as-is.
 */
public fun Wind.componentForRunwayTrue(runwayHeadingTrue: Int): WindComponent {
    val relativeAngleDeg = normalizeRelativeAngle(direction - runwayHeadingTrue)
    val absoluteAngleDeg = abs(relativeAngleDeg)
    val foldedAngleDeg = if (absoluteAngleDeg > 90.0) 180.0 - absoluteAngleDeg else absoluteAngleDeg
    val foldedAngleRad = foldedAngleDeg * PI / 180.0
    val speedValue = speed.toDouble()

    // Use a folded angle so opposite ends of the same runway produce identical component
    // magnitudes (the same floating-point sin/cos inputs) and derive the tailwind sign explicitly.
    val longitudinal = if (foldedAngleDeg == 90.0) 0.0 else speedValue * cos(foldedAngleRad)
    val headwind = if (absoluteAngleDeg > 90.0) -longitudinal else longitudinal
    val crosswind = if (foldedAngleDeg == 0.0) 0.0 else speedValue * sin(foldedAngleRad)

    return WindComponent(
        headwind = headwind,
        crosswind = abs(crosswind),
        fromLeft = relativeAngleDeg < 0.0 && relativeAngleDeg > -180.0
    )
}

private fun normalizeRelativeAngle(angleDeg: Int): Double =
    ((((angleDeg + 180) % 360 + 360) % 360) - 180).toDouble()
