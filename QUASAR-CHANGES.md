# Quasar MC changes

Fork of [lucalabs-de/FairyLightsFabric](https://github.com/lucalabs-de/FairyLightsFabric) (MIT, © Paul Fulham / lucalabs-de),
itself a port of pau101's Fairy Lights. Our branch `quasar/26.3` starts from upstream's `26.1.2` branch
(multiloader: common + fabric + neoforge, 2026-12-06).

## Build
- Target: Minecraft 26.3, NeoForge 26.3.0.115, Java 25. Only the NeoForge module is built (fabric left in the tree, not included).
- `common` compiles against NeoForge instead of a separate NeoForm version.
- Display name "Fairy Lights (Quasar MC)", mod id stays `fairylights`.

## Changes
- (port 26.1.2 → 26.3 in progress)

## Planned (after the port)
- Ropes baked as GPU meshes; bulbs feed Quasium coloured + round light.
