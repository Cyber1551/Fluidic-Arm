# Fluidic Arm

[![MCVersion](http://cf.way2muchnoise.eu/versions/570458.svg)](https://www.curseforge.com/minecraft/mc-mods/fluidic-arm) [![License](https://img.shields.io/badge/License-LGPLv3-blue.svg?style=flat-square)](https://raw.githubusercontent.com/Cyber1551/Fluidic-Arm/refs/heads/main/LICENSE.txt)
---

## About

A [GregTech: Community Edition Unofficial](https://www.curseforge.com/minecraft/mc-mods/gregtech-ce-unofficial) addon that introduces a new `Fluidic Arm` cover. Requires GregTech CEu 2.8.10 or newer.

I created this to help with some logistics problems I was having in the [Nomifactory](https://www.curseforge.com/minecraft/modpacks/nomifactory) modpack.

See [Releases](https://github.com/Cyber1551/Fluidic-Arm/releases) for the compiled jars.

<img src="/img/icons.png" alt="Fluidic Arm covers, LV to UV" width="500">

## Features

The `Fluidic Arm` cover combines a `Robotic Arm` and a `Fluid Regulator` in one cover, so a single machine side can move both **items** and **fluids**.

- One cover per tier, LV to UV.
- Items and fluids move at the same rates as GregTech's `Robotic Arm` and `Fluid Regulator` of the same tier.
- Each half has its own direction, transfer mode (Transfer Any, Supply Exact, Keep Exact) and filter.

### Cover screen

Open the screen with a screwdriver. It has two tabs: the first holds the `Robotic Arm` settings and the second the `Fluid Regulator` settings. `Manual I/O` is shared by both.

<img src="/img/robotarm.png" alt="Robotic Arm tab" width="250"> <img src="/img/fluidregulator.png" alt="Fluid Regulator tab" width="250">

### Icons

The item icons are GregTech's `Fluid Regulator` with a pincer added, so they sit alongside GregTech's own covers. The icons used before version 1.1.0 are kept in [`backup/old-icons`](backup/old-icons).

## Config

The `Fluidic Arm` cover can be configured to use different recipe types.

`config/fluidic_arm.cfg`:

```
general {
    S:recipeType=normal
}
```

The value is not case sensitive; anything other than `none`, `easy` or `normal` falls back to `normal`.


The default recipe type is `normal` which follows the same pattern as gregtech; a 3x3 crafting recipe for LV-IV and assembly line recipes with the necessary research for LuV-UV.

<img src="/img/3x3.png" alt="image" width="250"><br /><img src="/img/assemblyline.png" alt="image" width="250">

The `easy` option generates a recipe that can be crafted in a 2x2 crafting grid or an assembler.

<img src="/img/2x2.png" alt="image" width="250">

The `none` option disables all recipes for the cover. Useful if you are making a custom pack and want to add your own recipes.

## Building

The build uses the GregTechCEu buildscript (RetroFuturaGradle) and needs a Java 17 JDK; the mod itself targets Java 8.

```
./gradlew build      # jar in build/libs
./gradlew runClient  # development client
```
