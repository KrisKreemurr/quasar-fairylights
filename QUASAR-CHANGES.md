# Quasar MC changes

Fork of [lucalabs-de/FairyLightsFabric](https://github.com/lucalabs-de/FairyLightsFabric) (MIT, © Paul Fulham / lucalabs-de),
itself a port of pau101's Fairy Lights. Our branch `quasar/26.3` starts from upstream's `26.1.2` branch
(multiloader: common + fabric + neoforge, 2026-12-06).

## Build
- Target: Minecraft 26.3, NeoForge 26.3.0.115, Java 25. Only the NeoForge module is built (fabric left in the tree, not included).
- `common` compiles against NeoForge instead of a separate NeoForm version.
- Display name "Fairy Lights (Quasar MC)", mod id stays `fairylights`.

## Changes
- **Port 26.1.2 → 26.3 (compiles 2026-12-07):**
  - `FLBufferSource` replaces vanilla `MultiBufferSource` (removed in 26.2); `RenderConstants.submit` hands each
    `submitCustomGeometry` consumer to the renderers. Connection sprite UVs via `AtlasManager.get(SpriteId).wrap(...)`.
  - Glow pipeline on `com.mojang.renderpearl.api.pipeline.*`; overlay sampler via `BindGroupLayouts.SAMPLER1`.
  - Selection highlights (cords, fence fasteners, hit boxes) are vanilla gizmo lines queued from `RenderFrameEvent.Pre`
    (no immediate line buffer on 26.3).
  - `PoseStack.mulPose(Quaternion)` → `rotate`; `VertexConsumer.setUv3`; `EntityTypes.ITEM`; `swing(hand, SwingAnimation, bool)`;
    `drop(stack, bool, Prediction)`; coloured items via `ColorCollection` (`Items.WOOL.white()`); `EntityRenderer.shouldRender(..., partialTick)`.
  - `ChatFormatting` lost its id/name/colour helpers → `QuasarFormatting` (ids = declaration order, colour via `TextColor.fromLegacyFormat`).
  - Block codecs removed (FastenerBlock, LightBlock).
  - Jar: `QuasarFairyLights-neoforge-26.3-*.jar`; CI artifact `quasar-fairylights` holds only that jar.

## Planned (after the port)
- Ropes baked as GPU meshes; bulbs feed Quasium coloured + round light.
