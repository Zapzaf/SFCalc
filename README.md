# SFCalc (Minecraft 26.3 port)
A calculator for the plugin Slimefun. This is based off of john000708's SlimeCalculator.

This branch is a port of [Seggan/SFCalc](https://github.com/Seggan/SFCalc) to **Minecraft / Paper 26.3** on **Java 25**,
for the [Zapzaf Slimefun fork](https://github.com/Zapzaf/Slimefun4/releases) (v4.9-fork.9 or newer).
Download: [releases](https://github.com/Zapzaf/SFCalc/releases).

## Usage

This addon for Slimefun adds a new command: /sfcalc. This command can calculate how much basic slimefun resources you need to make the specified item.

Usage: `/sfcalc [required: item] [optional: amount]`

Item is the id of the item you want to craft. An item id is like this: "electric_motor", "carbonado", "solar_generator" (basic solar generator), etc. For tiered machines that are not lowest tier, add the tier number after the id. For example: "solar_generator_3" (carbonado solar generator), "lava_generator_2" (advanced lava generator), "carbon_press" (carbon press [tier 1]), etc.

Amount is the number of items you want to craft. It defaults to 1 if you don't specify any amount.

## Changes in this port

- Built against the Paper 26.3 API and the Zapzaf Slimefun fork, with Java 25 and Gradle 9.8.2
- Vanilla item names in the output come from Paper's API (Slimefun's bundled library returns "unknown" for them on 26.x)
- No auto-updater (it would replace this jar with upstream builds that don't run on 26.3) and no automatic error reports to the upstream author
- `org.apache.commons.lang.Validate`, which Paper 26.3 no longer provides, replaced with `java.util.Objects`

## Building

`./gradlew build` with JDK 25. The Slimefun fork must be in your local Maven repository as
`com.github.Zapzaf:Slimefun4:4.9-UNOFFICIAL-26.3`. The jar is `build/libs/SFCalc-26.3.jar`.

Minecraft version: Paper 26.3

Slimefun version: Zapzaf fork v4.9-fork.9 or newer
