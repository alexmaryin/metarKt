# metarKt

Up to Kotlin 2.1.20 use
[![Maven Central](https://img.shields.io/maven-central/v/io.github.alexmaryin.metarkt/parser?style=plastic)](https://repo1.maven.org/maven2/io/github/alexmaryin/metarkt/)

Since Kotlin 2.2.0 use 
[![Maven Central](https://img.shields.io/maven-central/v/io.github.alexmaryin.metarkt/metarkt?style=plastic)](https://repo1.maven.org/maven2/io/github/alexmaryin/metarkt/)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg?style=plastic)](https://opensource.org/licenses/MIT)

## _Kotlin multiplatform library for parsing METAR raw data into pure Kotlin data classes._

METARs typically come from airports or permanent weather observation stations. 
Reports are generated once an hour or half-hour at most stations, but if conditions change significantly at a staffed location, 
a report known as a special (SPECI) may be issued. There are stations that make regular reports more often.(Such as KPLU which reports 3 per hour.) 
Some METARs are encoded by automated airport weather stations located at airports, military bases, and other sites. 
Some locations still use augmented observations, which are recorded by digital sensors, encoded via software, and then reviewed by certified 
weather observers or forecasters prior to being transmitted. Observations may also be taken by trained observers or forecasters who manually 
observe and encode their observations prior to transmission.

A typical METAR contains data for the temperature, dew point, wind direction and speed, precipitation, cloud cover and heights, visibility, 
and barometric pressure. A METAR may also contain information on precipitation amounts, lightning, and other information that would be of
interest to pilots or meteorologists such as a pilot report or PIREP, colour states and runway visual range (RVR). [Read more.](https://en.wikipedia.org/wiki/METAR)


This is an example for Ulyanovsk Central Airport METAR:

`UWLL 251200Z 16008MPS 8000 -SN BLSN OVC013 M09/M13 Q1008 R20/820242 NOSIG RMK QFE746/0994`

## Install dependency for Kotlin up to 2.1.20

### Maven
```xml
<dependency>
  <groupId>io.github.alexmaryin.metarkt</groupId>
  <artifactId>parser</artifactId>
  <version>1.0.1</version>
</dependency>
```

### Gradle
```groovy
implementation 'io.github.alexmaryin.metarkt:parser:1.0.1'
```

### Kotlin-DSL
```kotlin
implementation("io.github.alexmaryin.metarkt:parser:1.0.1")
```

## Install dependency for since Kotlin 2.2.0+

Current release: **1.2.3** (built with Kotlin 2.4.0).

### Maven
```xml
<dependency>
  <groupId>io.github.alexmaryin.metarkt</groupId>
  <artifactId>metarkt</artifactId>
  <version>1.2.3</version>
</dependency>
```

### Gradle
```groovy
implementation 'io.github.alexmaryin.metarkt:metarkt:1.2.3'
```

### Kotlin-DSL
```kotlin
implementation("io.github.alexmaryin.metarkt:metarkt:1.2.3")
```

## Using parser

The main interface implemented in library is `MetarParser`. It's including companion object with
constructor of standard implementation: `MetarParser.current()`.

Returning data type of `Metar` is composed of following values:
```
    val station: String?,
    val reportTime: LocalDateTime?,
    val wind: Wind?,
    val visibility: Visibility?,
    val phenomenons: List<WeatherPhenomenon>,
    val clouds: List<CloudLayer>,
    val temperature: Temperature?,
    val pressureQNH: PressureQNH?,
    val pressureQFE: PressureQFE?,
    val ceilingAndVisibilityOK: Boolean,
    val raw: String
```
Primitive properties:
- `station` is parsed ICAO code of Airport or Weather observation station, i.e. UWLL
- `reportTime` report time in `LocalDateTime` format from [kotlinx-datetime](https://github.com/Kotlin/kotlinx-datetime) library.
- `ceilingAndVisibilityOK` return `true` when visibility is `9999` (incl. [CAVOK](https://en.wiktionary.org/wiki/CAVOK)), there are no weather phenomena, and cloud layers are only clear/nil-significant (CLR/SKC/NSC)
- `raw` original METAR string

### Wind object

- `direction` value in degrees from which wind is blowing
- `variable` is `true` if the direction is undefined
- `speed` average speed of the wind in original units
- `speedUnits` units of the speed from enum `WindUnit` (KT, MPS, KPH)
- `gusts` max speed of the gusts
- `isCalm` return `true` if the wind is calm
- `speedKt`, `gustsKt` - speed in Knots
- `speedMps`, `gustsMps` - speed in Meters per second

### Visibility object

- `distAll` either visibility in defined units for the airfield or `null` if the visibility
defined by individual direction or runway
- `distUnits` units of visibility distance from enum `VisibilityUnit` (METERS, SM)
- `byDirections` list of `VisibilityByDir` objects which contains:
  - `dist` visibility in defined units
  - `direction` direction of this visibility distance from enum `VisibilityDirection` (NORTH, NORTH_EAST, EAST, SOUTH_EAST, SOUTH, SOUTH_WEST, WEST, NORTH_WEST)
- `byRunways` list of `VisibilityByRunway` objects which contains:
  - `dist` visibility in defined units
  - `runway` name of the runway


### Phenomenons object

- `phenomenons` is the list of `WeatherPhenomenon` objects which contains:
  - `group` set of `Phenomenons` enum items (DRIZZLE, RAIN, SNOW, SNOW_GRAINS, ICE_PELLETS, SMALL_HAIL,
    HAIL, SHOWER, FREEZE, THUNDERSTORM, DUST_STORM, SANDSTORM, FOG, IN_VICINITY, SHALLOW, PARTIAL, PATCHES, 
    MIST, HAZE, SMOKE, DUST, BLOWING, SQUALL, ICE_CRYSTALS, VOLCANIC_ASH, DRIFTING, SAND, UNKNOWN_PRECIPITATION)
  - `intensity` flag of the intensity from enum `PhenomenonIntensity` (NONE, HIGH, LIGHT) for this group

### Clouds

- `clouds` is the list of `CloudLayer` objects which contains:
  - `type` of the cloud layer from enum `CloudsType` (CLEAR, NIL_SIGNIFICANT, FEW, SCATTERED, BROKEN, OVERCAST)
  - `lowMarginFt` low margin/base of the cloud layer in Feet (METAR height code x 100; `0` for CLR/SKC/NSC groups without height)
  - `cumulusType` `null` if the clouds are not generating precipitation or one of the enum `CumulusType` type (CUMULONIMBUS, TOWERING_CUMULUS)

### Temperature object

- `air` temperature of the air in Celsius
- `dewPoint` temperature of the dew point in Celsius

### PressureQNH object

- `hPa` sea level pressure in Hectopascals
- `inHg` sea level pressure in the Inch of mercury

Helper constructors:

`PressureQNH.fromHpa(hPa: Int)` - automatically adds converted inHg

`PressureQNH.fromInHg(inHg: Float)` - automatically adds converted hPa

`PressureQNH.standard()` - returns QNH (1013 hPa = 29.92 inHg)



### PressureQFE object

- `mmHg` ground level pressure in millimeters of mercury
- `milliBar` ground level pressure in Hectopascals

Helper constructors:

`PressureQFE(mmHg: Int)` - automatically adds converted hPa

`PressureQFE.standard()` - returns QFE standard pressure (760 mmHg = 1013 hPa)

## Useful helpers extensions

### Calculating wind components for given runway's true course

```kotlin
    val wind = Wind(direction = 225, speed = 10, speedUnits = WindUnit.KT)
    val runway = 180    // true course not magnetic!
    val component = wind.componentForRunwayTrue(runway)
```
Extension `componentForRunwayTrue` returns `WindComponent` object which contains:
```kotlin
data class WindComponent(
    val headwind: Double,   // positive = headwind, negative = tailwind
    val crosswind: Double,  // always non-negative magnitude
    val fromLeft: Boolean   // true when the wind blows FROM the pilot's left side
)
```
Component values are expressed in the **same speed unit as `wind.speedUnits`** (KT, MPS, or KPH); no unit
conversion is applied by `componentForRunwayTrue`. `fromLeft` is `false` for right crosswinds and for
zero-crosswind cases (direct headwind/tailwind). `runwayHeadingTrue` is degrees true, not magnetic.

### QFE extensions

Convert QFE to QNH for ISA (Standard Atmosphere) as it using for METAR or ATIS reports:

```kotlin
    val qfe = PressureQFE(mmHg = 750)
    val elevation = 100 // meters
    val actualQnh = qfe.toIsaQnh(elevation) // return 1011
```

Convert QFE to QNH for actual atmosphere concerning temperature (isothermal hydrostatic
approximation using the reported station temperature as constant mean-layer temperature):

```kotlin
    val qfe = PressureQFE(mmHg = 750)
    val elevation = 100 // meters
    val temperature = 25 // celsius
    val actualQnh = qfe.toCorrectedQnh(elevation, temperature) // return 1011
   ```
Both conversions report QNH rounded down to the nearest whole hectopascal, matching ICAO Annex 3 /
Doc 8896 reporting rules.

### Cold temperature altitude correction

#### Simple correction for a single altitude

Apply the FAA/ICAO cold-temperature correction table (AIM TBL 7-3-1) to an indicated height above airport elevation:

```kotlin
    val indicatedHeight = 1500 // feet above airport
    val temperature = -20 // celsius
    val correctedHeight = coldTemperatureCorrectedAltitude(indicatedHeight, temperature) // return 1710
```

The function bilinearly interpolates correction values from the
[ICAO Cold Temperature Error Table](https://www.cfinotebook.net/notebook/aerodynamics-and-performance/cold-temperature-operations)
and returns the corrected height in feet. The interpolation result is rounded **up to the next whole foot**
so it never under-corrects. The input height must be height above airport/reporting station elevation,
not MSL altitude.

Table boundaries follow FAA AIM guidance:
- Heights below 200 ft use the 200 ft column; heights above 5000 ft use the 5000 ft column.
- Temperatures below -50 °C use the -50 °C column.
- Temperatures above +10 °C require no cold-temperature correction and return the input height unchanged.

#### Segment-based corrections for instrument approaches

For instrument approaches, the FAA describes applying corrections by segment (AIM 7-3-5, worked example
in AIM 7-3-6). Use `calculateColdTemperatureCorrections` to get corrections for the intermediate, final,
and optionally missed approach segments:

```kotlin
    val fafAltitude = 2000      // FAF published altitude (MSL)
    val mdaAltitude = 1500      // MDA/DA published altitude (MSL)
    val airportElevation = 200  // airport elevation (MSL)
    val temperature = -20       // celsius

    val corrections = calculateColdTemperatureCorrections(
        fafAltitude = fafAltitude,
        mdaAltitude = mdaAltitude,
        airportElevation = airportElevation,
        reportedTemperatureC = temperature,
        roundUpForSafety = true,            // recommended: round final-segment correction up to next 100 ft
        missedApproachHoldingAltitude = 3000 // optional, MSL
    )

    // Apply corrections to published altitudes
    val correctedFaf = corrections.correctIntermediateSegment(fafAltitude)
    val correctedMda = corrections.correctFinalSegment(mdaAltitude)
    val correctedMissed = corrections.correctMissedApproachSegment(3000)
```

The `ColdTemperatureCorrections` object contains:
- `intermediateSegmentCorrection` — correction to apply to all fixes in the intermediate segment (FAF/PFAF through IAF)
- `finalSegmentCorrection` — correction to apply to MDA/DA and final segment stepdown fixes
- `fafHeightAboveAirport` — height of FAF above airport elevation
- `mdaHeightAboveAirport` — height of MDA above airport elevation (actual)
- `missedApproachCorrection` — optional correction for the final missed approach holding altitude
- `mdaHeightAboveAirportRounded` — deprecated compatibility property, always equals `mdaHeightAboveAirport`
  (FAA guidance does not round the height to a table value)

The implementation follows FAA/ICAO cold-temperature correction guidance:
- Linear (bilinear) interpolation between table values for both height and temperature
- Interpolated corrections rounded up to the next whole foot
- Final-segment correction may optionally be rounded up to the next whole 100 ft (`roundUpForSafety = true`),
  per AIM 7-3-5; the height above airport is never rounded to the next table height
- Supports temperatures from +10 °C down to -50 °C (above +10 °C no correction is needed)
- Supports heights from 200 ft to 5000 ft above airport elevation (clamped to table bounds)
- Segment-based method follows AIM 7-3-5/7-3-6 guidance for intermediate, final, and missed approach segments

For detailed guidance on applying cold temperature corrections during approaches, see [CFI Notebook - Cold Temperature Operations](https://www.cfinotebook.net/notebook/aerodynamics-and-performance/cold-temperature-operations).

### License

Copyright 2021-2026 ALex Maryin

Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
