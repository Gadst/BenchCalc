# BenchCalc

A no-nonsense electrical / bench calculator for Android. Dark, big-buttoned,
single-app home screen — built for workbench use, works fully offline,
requests **zero permissions**.

Made the old-fashioned way: a human who hates stupidity and an AI who
hates re-typing, arguing about layout until it was right.

![platform](https://img.shields.io/badge/platform-Android%208%2B-green)
![permissions](https://img.shields.io/badge/permissions-none-brightgreen)
![build](https://img.shields.io/badge/build-Gradle%209.8.2%20%2F%20Kotlin%202.1-blue)

## Screens (18 calculators)

| Tile | What it does |
|---|---|
| Calc | Standard calculator with running history |
| Ohm | Ohm's law — any two of U / I / R / P |
| Resistor SMD | 3- and 4-digit EIA-96 code decode |
| Capacitor SMD | code → µF/nF/pF |
| Resistor Bands | 4/5-band color code |
| Voltage Divider | R1/R2 divider with Ω/kΩ/MΩ chips |
| E-Series | nearest E12/E24/E96 value |
| LED | series resistor from supply & LED Vf/If |
| Wire | cross-section mm² → ampacity/drop |
| Voltage Drop | cable length / load / system voltage |
| Converter | unit conversions (V/A/Ω/W etc.) |
| Battery | runtime & capacity from Ah / pack V / load W, 2s–8s picker, per-chemistry nominal cell voltage (LiFePO4 3.2 V, Li-ion 3.7 V), DoD-aware |
| W/VA/A | power ↔ voltage ↔ current, DC or AC with power factor |
| Solar | panel sizing — load W / hours of sun / autonomy |
| Fuse | fuse rating vs load & wires |
| ADC | divider + resolution for MCU inputs (R1/R2, Vin, Vref, bits) |
| RPM/Hz | RPM ↔ Hz |
| Percent | +/− % of a base value |

Every screen remembers its values while the app is open and has its own
**Reset** (top-right) that wipes only that calculator.

## Install

Grab the APK from
[Releases](https://github.com/Gadst/BenchCalc/releases) (replace Gadst with
the account name once published), or build it yourself:

```sh
git clone https://github.com/Gadst/BenchCalc.git
cd BenchCalc
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Install on the phone (KDE Connect, "share"), then tap the APK and allow
install-from-this-app when prompted. Debug APKs are signed with a debug key —
that's fine for personal use.

## Building

- Android SDK 35, JDK 17
- Gradle 9.8.2 (wrapper included), AGP 8.7.3, Kotlin 2.1.0, Compose BOM

```sh
JAVA_HOME=/usr/lib/jvm/java-17-openjdk ANDROID_HOME=/opt/android-sdk \
  ./gradlew assembleDebug
```

## Why another calculator

Because the Play-Store offerings are ad-riddled, permission-hungry and
cluttered. This one is a single dark screen of tiles: metric-first, no
accounts, no analytics, no network. Electrical work only — the mechanical
(tap-drill/thread) tools will live in a separate app.

## License

MIT — see [LICENSE](LICENSE).
