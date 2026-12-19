package alexmaryin.metarkt.parser

import alexmaryin.metarkt.MetarParser
import alexmaryin.metarkt.models.*
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

internal fun Double.formatToFloat(decimals: Int): Float {
    val multiplier = 10f.pow(decimals)
    return (round(this * multiplier) / multiplier).toFloat()
}

public class MetarParserKt : MetarParser {
    private val parts = mutableListOf<String>()

    private fun parseStation(): String? {
        parts.forEach { part ->
            if (part == "METAR" || part == "SPECI") return@forEach
            if (MetarGroups.STATION.matches(part)) {
                return part
            }
        }
        return null
    }

    @OptIn(ExperimentalTime::class)
    private fun parseReportTime(): LocalDateTime? {
        parts.forEach { part ->
            MetarGroups.REPORT_TIME.matchEntire(part)?.let {
                val stamp = Clock.System.now().toLocalDateTime(TimeZone.UTC)
                return LocalDateTime(
                    stamp.year,
                    stamp.month,
                    it.groupValues[1].toInt(),
                    it.groupValues[2].toInt(),
                    it.groupValues[3].toInt()
                )
            }
        }
        return null
    }

    private fun parseWind(): Wind? {
        parts.forEach { part ->
            MetarGroups.WIND.find(part)?.let {
                // Handle calm wind case
                if (it.groupValues[0] == "00000KT") {
                    return Wind(
                        direction = 0,
                        variable = false,
                        speed = 0,
                        speedUnits = WindUnit.KT,
                        gusts = 0
                    )
                }

                return Wind(
                    direction = it.groupValues[1].toIntOrNull() ?: 0,
                    variable = it.groupValues[1] == "VRB",
                    speed = it.groupValues[2].toIntOrNull() ?: 0,
                    speedUnits = when (it.groupValues[4]) {
                        "MPS" -> WindUnit.MPS
                        "KMH" -> WindUnit.KPH
                        else -> WindUnit.KT
                    },
                    gusts = it.groupValues[3].toIntOrNull() ?: 0
                )
            }
        }
        return null
    }

    private fun parseVisibility(): Visibility? {

        val byDirs: MutableList<VisibilityByDir> = mutableListOf()
        val byRunways: MutableList<VisibilityByRunway> = mutableListOf()

        parts.forEach { part ->
            MetarGroups.VISIBILITY.find(part)?.let {
                when {
                    it.groupValues[2].isBlank() && it.groupValues[6].isBlank() -> {
                        return Visibility(
                            distAll = it.groupValues[1].toIntOrNull() ?: it.groupValues[3].toIntOrNull()
                            ?: if (it.groupValues[5] == "CAVOK") 9999 else throw RuntimeException("Visibility undefined in part ${it.groupValues[0]}!"),
                            distUnits = if (it.groupValues[4] == "SM") VisibilityUnit.SM else VisibilityUnit.METERS,
                        )
                    }

                    it.groupValues[2].isNotBlank() -> {
                        byDirs += VisibilityByDir(
                            dist = it.groupValues[1].toIntOrNull()
                                ?: throw RuntimeException("Visibility for direction ${it.groupValues[2]} undefined!"),
                            direction = when (it.groupValues[2]) {
                                "N" -> VisibilityDirection.NORTH
                                "NE" -> VisibilityDirection.NORTH_EAST
                                "E" -> VisibilityDirection.EAST
                                "SE" -> VisibilityDirection.SOUTH_EAST
                                "S" -> VisibilityDirection.SOUTH
                                "SW" -> VisibilityDirection.SOUTH_WEST
                                "W" -> VisibilityDirection.WEST
                                "NW" -> VisibilityDirection.NORTH_WEST
                                else -> throw RuntimeException("Unknown visibility direction ${it.groupValues[2]}!")
                            }
                        )
                    }

                    it.groupValues[6].isNotBlank() -> {
                        byRunways += VisibilityByRunway(
                            dist = it.groupValues[7].toIntOrNull()
                                ?: throw RuntimeException("Visibility for runway ${it.groupValues[6]} undefined!"),
                            runway = it.groupValues[6]
                        )
                    }
                }
            }
        }
        return if (byDirs.isNotEmpty() || byRunways.isNotEmpty()) Visibility(
            byDirections = byDirs,
            byRunways = byRunways
        ) else null
    }

    private fun parsePhenomenons(): List<WeatherPhenomenon> {

        val items = mutableListOf<WeatherPhenomenon>()

        parts.forEach { part ->
            MetarGroups.PHENOMENONS.find(part)?.let { match ->
                val intensity = if (match.groupValues[1].isNotBlank()) {
                    when (match.groupValues[1]) {
                        "+" -> PhenomenonIntensity.HIGH
                        "-" -> PhenomenonIntensity.LIGHT
                        else -> PhenomenonIntensity.NONE
                    }
                } else PhenomenonIntensity.NONE

                val group = mutableSetOf<Phenomenons>()
                if (match.groupValues[2].isNotBlank()) {
                    match.groupValues[2].windowed(2, 2) { code ->
                        group += Phenomenons.entries.first { it.code == code }
                    }
                }
                items += WeatherPhenomenon(group, intensity)
            }
        }
        return items
    }

    private fun parseClouds(): List<CloudLayer> {

        val items = mutableListOf<CloudLayer>()

        parts.forEach { part ->
            MetarGroups.CLOUDS.matchEntire(part)?.let { match ->
                val type = when (val rawType = match.groupValues[1]) {
                    "CLR", "SKC" -> CloudsType.CLEAR
                    "NSC" -> CloudsType.NIL_SIGNIFICANT
                    else -> CloudsType.entries.first { it.code == rawType }
                }
                val heightCode = match.groupValues[2]
                val isClearType = type == CloudsType.CLEAR || type == CloudsType.NIL_SIGNIFICANT
                val lowMarginFt = when {
                    heightCode.isNotBlank() -> heightCode.toInt() * 100
                    isClearType -> 0
                    else -> throw RuntimeException("No margin for cloud layer in ${match.groupValues[0]}")
                }
                val cumulus = when (match.groupValues[3]) {
                    "CB" -> CumulusType.CUMULONIMBUS
                    "TCU" -> CumulusType.TOWERING_CUMULUS
                    else -> null
                }
                items += CloudLayer(
                    type = type,
                    lowMarginFt = lowMarginFt,
                    cumulusType = cumulus
                )
            }
        }
        return items.sortedBy { it.lowMarginFt }
    }

    private fun parseTemperature(): Temperature? {
        parts.forEach { part ->
            MetarGroups.TEMPERATURE_DEW.find(part)?.let { match ->
                return Temperature(
                    air = match.groupValues[1].replace("M", "-").toInt(),
                    dewPoint = match.groupValues[2].replace("M", "-").toInt()
                )
            }
        }
        return null
    }

    private fun parsePressure(): PressureQNH? {
        parts.forEach { part ->
            MetarGroups.PRESSURE.find(part)?.let { match ->
                if (match.groupValues[1].isNotBlank()) {
                    return PressureQNH(
                        inHg = match.groupValues[1].substringAfter('A').toInt() / 100f,
                        hPa = round(match.groupValues[1].substringAfter('A').toInt() * ONE_INCH_HG / 100).toInt()
                    )
                }
                if (match.groupValues[2].isNotBlank()) {
                    return PressureQNH(
                        hPa = match.groupValues[2].substringAfter('Q').toInt(),
                        inHg = (match.groupValues[2].substringAfter('Q').toInt() / ONE_INCH_HG).formatToFloat(2)
                    )
                }
            }
        }
        return null
    }

    private fun parseQFE(): PressureQFE? {
        parts.forEach { part ->
            MetarGroups.QFE.find(part)?.let { match ->
                val mm = match.groupValues[1]
                val hpa = match.groupValues.getOrNull(2)?.takeIf { it.isNotEmpty() }
                return PressureQFE(
                    mmHg = mm.toInt(),
                    milliBar = hpa?.toInt() ?: (mm.toInt() * ONE_MM_HG).roundToInt()
                )
            }
        }
        return null
    }

    override fun parse(rawMetar: String): Metar {

        parts.clear()
        parts.addAll(rawMetar.split(" ", "\t"))

        return Metar(
            station = parseStation(),
            reportTime = parseReportTime(),
            wind = parseWind(),
            visibility = parseVisibility(),
            phenomenons = parsePhenomenons(),
            clouds = parseClouds(),
            temperature = parseTemperature(),
            pressureQNH = parsePressure(),
            pressureQFE = parseQFE(),
            raw = rawMetar
        )
    }
}
