package alexmaryin.metarkt.helpers

/**
 * Wind components for a given runway heading, expressed in the same speed unit as the source
 * wind's `Wind.speedUnits` (KT, MPS or KPH).
 *
 * @property headwind positive = headwind, negative = tailwind, in the wind's speed unit
 * @property crosswind always non-negative crosswind magnitude in the wind's speed unit
 * @property fromLeft true when the wind blows FROM the pilot's left side (standard
 * source-of-wind convention); false for right crosswind and when crosswind is zero
 */
public data class WindComponent(
    val headwind: Double,
    val crosswind: Double,
    val fromLeft: Boolean
)
