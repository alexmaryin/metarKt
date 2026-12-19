package alexmaryin.metarkt.models

public enum class CloudsType(public val code: String) {
    CLEAR("SKC"), NIL_SIGNIFICANT("NSC"), FEW("FEW"), SCATTERED("SCT"), BROKEN("BKN"), OVERCAST("OVC")
}

public enum class CumulusType { CUMULONIMBUS, TOWERING_CUMULUS }

/**
 * @property type cloud layer type
 * @property lowMarginFt cloud base height above airfield in feet (METAR group value * 100);
 * 0 for clear-sky / nil-significant groups (CLR, SKC, NSC) that carry no height
 * @property cumulusType significant convective cloud type when reported (CB/TCU)
 */
public data class CloudLayer(
    val type: CloudsType,
    val lowMarginFt: Int,
    val cumulusType: CumulusType? = null
)
