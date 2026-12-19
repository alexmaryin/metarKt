# AGENTS.md

## Project Overview
Kotlin Multiplatform library for parsing METAR aviation weather reports into pure Kotlin data classes.
Published to Maven Central as `io.github.alexmaryin.metarkt:metarkt`. Current release: **1.2.3**.

## Key Commands
```bash
./gradlew build                  # Full build
./gradlew test                   # All tests (all targets)
./gradlew jvmTest                # JVM tests only (fastest)
./gradlew allTests               # All targets with aggregated report
./gradlew publishToMavenCentral  # Publish (requires secrets)
```

Run a single JVM test:
```bash
./gradlew jvmTest --tests "parser.ParserTests.parser_should_find_all_station_names"
```

## Architecture
- **Entry point**: `MetarParser.current()` returns `MetarParserKt` implementation
- **Main package**: `alexmaryin.metarkt`
- **Models**: `alexmaryin.metarkt.models` (`Metar`, `Wind`, `Visibility`, `CloudLayer`, `Temperature`,
  `PressureQNH`, `PressureQFE`, `Phenomenons`, etc.)
- **Parser**: `alexmaryin.metarkt.parser` (`MetarParserKt`, `MetarGroups` regexes)
- **Helpers**: `alexmaryin.metarkt.helpers`
  - `windCalculations.kt` / `WindComponent.kt`: runway headwind/crosswind components, returned in the
    same speed unit as `Wind.speedUnits` (no unit conversion)
  - `qfeCalculations.kt`: QFE → ISA QNH and temperature-corrected QNH (ICAO rounding down to whole hPa)
  - `coldTemperatureAltitudeCorrection.kt`: FAA AIM TBL 7-3-1 cold-temperature corrections and
    segment-based approach corrections (AIM 7-3-5/7-3-6)
- **Tests**: `src/commonTest/kotlin/` using `kotlin.test`

## Targets
JVM, Android (API 24+), iOS (x64/arm64/simulatorArm64), linuxX64

## Important Details
- Kotlin 2.4.0, Gradle 9.9.4, JDK 21
- `explicitApi()` enabled — all public API must have explicit visibility modifiers and KDoc where useful
- Uses `kotlinx-datetime` for date/time (not `java.time`) and Kotlin `Clock`/`kotlin.time` APIs
- No linter/formatter configured
- CI publishes on GitHub release via `.github/workflows/publish.yml`
- Secrets in `gradle.properties` are gitignored — use env vars for CI
- Increment version in `build.gradle.kts` and update `CHANGELOG.md` when releasing
- Version 1.2.3 includes behavior fixes for FAA cold-temperature rounding, wind component unit contract,
  cloud heights in feet (`METAR code × 100`), parser regex robustness, and documentation

## Testing Quirks
- Parser tests use hardcoded METAR examples with date-dependent assertions (current year/month)
- `ColdTemperatureAltitudeCorrectionTest` assertions encode FAA whole-foot rounding and optional
  100-ft final-segment round-up; update `README.md` alongside any behavioral change
- Keep `README.md` examples synchronized with helper behavior (units, rounding, defaults)
