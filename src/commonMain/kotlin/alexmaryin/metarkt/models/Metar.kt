package alexmaryin.metarkt.models

import kotlinx.datetime.LocalDateTime

public data class Metar(
    val station: String?,
    val reportTime: LocalDateTime?,
    val wind: Wind?,
    val visibility: Visibility?,
    val phenomenons: List<WeatherPhenomenon>,
    val clouds: List<CloudLayer>,
    val temperature: Temperature?,
    val pressureQNH: PressureQNH?,
    val pressureQFE: PressureQFE?,
    val raw: String
) {
    val ceilingAndVisibilityOK: Boolean
        get() = clouds.none {
            it.type != CloudsType.CLEAR && it.type != CloudsType.NIL_SIGNIFICANT
        } &&
            visibility?.distAll == 9999 &&
            phenomenons.isEmpty()
}
