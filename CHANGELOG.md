# Changelog

All notable changes to this project are documented in this file.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.2.2 -> 1.2.3]

### Fixed

- **Cold-temperature altitude correction now matches FAA AIM 7-3-1 / TBL 7-3-1 and
  AIM 7-3-5 / 7-3-6 guidance**:
  - Removed non-standard rounding up to the nearest 10 ft and removed rounding of
    height above airport to the next table value. Interpolated corrections are now
    rounded up to the next whole foot.
  - `roundUpForSafety = true` on `calculateColdTemperatureCorrections` now rounds the
    final-segment **correction** up to the next whole 100 ft, rather than rounding the
    MDA height up to the next table value.
  - Temperatures above +10 °C now require no correction and return the input altitude
    unchanged instead of clamping to the +10 °C column.
  - Added optional `missedApproachHoldingAltitude` parameter,
    `missedApproachCorrection` property, and `correctMissedApproachSegment()` helper.
  - Deprecated `mdaHeightAboveAirportRounded` (it now always equals
    `mdaHeightAboveAirport`; FAA guidance does not round height to a table value).
  - Interpolation now retains `Double` precision until final rounding.
- **`Wind.componentForRunwayTrue`**:
  - Fixed `fromLeft` incorrectly returning `true` for exact reciprocal tailwind due
    to `sin(-180°)` floating-point sign.
  - Crosswind/headwind magnitudes are now computed from a folded angle so opposite
    runway ends always produce identical component magnitudes, including exact
    zero-crosswind cases.
  - Removed dead private `Wind.toKph` utility.
- **Cloud layer heights**: `CloudLayer.lowMarginFt` is now stored in actual feet
  (`METAR height code × 100`), matching the property name and documentation.
  Clear-sky/nil-significant groups (`CLR`, `SKC`, `NSC`) without a height are now
  parsed with `lowMarginFt = 0`.
- **Parser robustness**:
  - Station parsing skips `METAR`/`SPECI` prefixes instead of parsing them as a station.
  - Cloud parsing supports clear-sky groups without a 3-digit height.
  - Missing/partial temperature-dewpoint groups no longer throw an exception; the
    temperature is left unparsed.
  - Wind regex requires `G` for gusts and anchors unit suffixes.
  - Report time, visibility SM/CAVOK, pressure, station and temperature-dewpoint
    regexes are fully anchored.
  - Added `Phenomenons.UNKNOWN_PRECIPITATION` (`UP`) to avoid a crash on valid `UP`
    phenomenon codes.
  - `formatToFloat` now rounds half up instead of truncating converted inHg values.
- **Documentation**:
  - Wind component contract corrected: `headwind` and `crosswind` are in the same
    speed unit as `Wind.speedUnits`, not always knots.
  - QFE/QNH conversion docs clarify the ICAO rounding rule, the isothermal
    approximation in `toCorrectedQnh`, and ISA tropospheric validity.
  - Cold-temperature docs and references updated from non-standard nearest-10-ft
    rounding to FAA AIM 7-3-5/7-3-6 behavior.

### Changed

- `ColdTemperatureCorrections` gained optional `missedApproachCorrection`; existing
  constructor calls remain source-compatible.
- Test expectations updated for whole-foot/100-ft FAA correction behavior, input-unit
  wind components, cloud heights in feet, and parser fixes.

## [1.2.1 -> 1.2.2]

### Fixed

- **BREAKING** `Wind.componentForRunwayTrue`: the `fromLeft` flag of the returned
  `WindComponent` had inverted semantics. It was `true` when the crosswind came from
  the **right** side of the aircraft. It is now `true` when the wind blows **from the
  pilot's left side**, matching the KDoc and standard aviation convention
  (source-of-wind perspective).
  Callers that compensated for the inversion locally must flip their handling back.
- `Wind.componentForRunwayTrue`: the relative wind angle is now normalized to
  `[-180, 180)` before trigonometric calculations. Previously, the two ends of the same
  physical runway could report differently rounded crosswind components for the same
  wind (e.g. wind `150/05KT`: RWY 18 displayed crosswind `2`, RWY 36 displayed `3`).
  Opposite runway ends now always agree on the crosswind magnitude.

### Changed

- Clarified KDoc for `WindComponent.fromLeft` and
  `Wind.componentForRunwayTrue`: `fromLeft` is `true` when the wind blows from the
  pilot's left side.

### Added

- Unit tests for `componentForRunwayTrue` covering known METAR wind/runway
  combinations, opposite-runway-end consistency, calm wind, variable direction,
  pure headwind/tailwind, and angles wrapping across north.
