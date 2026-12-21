# Fluidic Arm

[![MCVersion](https://img.shields.io/badge/Available%20for-MC%201.20%20|%201.12%20-informational)](https://www.curseforge.com/minecraft/mc-mods/fluidic-arm) [![License](https://img.shields.io/badge/License-LGPLv3-orange.svg?style=flat-square)](LICENSE)
---

## About

A [GregTech: CEu Modern](https://www.curseforge.com/minecraft/mc-mods/gregtechceu-modern) addon that introduces a new `Fluidic Arm` cover.

See [Releases](https://github.com/Cyber1551/Fluidic-Arm/releases) for the compiled jars.

<img src="/img/icons.png" alt="Fluidic Arm covers, LV to UV" width="500">

## Features

The `Fluidic Arm` cover combines a `Robot Arm` and a `Fluid Regulator` in one cover, so a single machine side can move both **items** and **fluids**.

- One cover per tier, LV to UV.
- It only attaches to machines that handle both items and fluids.
- Each half has its own transfer rate, direction, transfer mode and filter.

### Cover screen

Open the screen with a screwdriver. The tabs on the left switch between the `Robot Arm` settings and the `Fluid Regulator` settings.

<img src="/img/robotarm.png" alt="Robot Arm tab" width="350"> <img src="/img/fluidregulator.png" alt="Fluid Regulator tab" width="350">

## Config

The `Fluidic Arm` cover can be configured to use different recipe types.

`config/fluidic_arm-common.toml`:

```toml
[general]
	# Allowed Values: NONE, EASY, NORMAL
	recipeType = "NORMAL"
```

### `NORMAL` (default)

Follows the same pattern as GregTech: a 3x3 crafting recipe or an assembler recipe for LV to IV, and assembly line recipes with the necessary research for LuV to UV.

<img src="/img/3x3.png" alt="Crafting recipe" width="300">

<img src="/img/assembler.png" alt="Assembler recipe" width="300">

<img src="/img/assemblyline.png" alt="Assembly line recipe" width="300">

### `EASY`

Every tier is made from a `Robot Arm` and a `Fluid Regulator` of that tier, either shapeless in a crafting grid or in an assembler.

<img src="/img/2x2.png" alt="Shapeless recipe" width="300">

### `NONE`

Disables all recipes for the cover. Useful if you are making a custom pack and want to add your own recipes.

## Requirements

- Minecraft **1.20.1** (Forge)
- [GregTech CEu Modern](https://www.curseforge.com/minecraft/mc-mods/gregtechceu-modern)

## License

Licensed under [LGPL-3.0](LICENSE), matching GregTech CEu Modern.
