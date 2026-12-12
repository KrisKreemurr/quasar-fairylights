# Quasar MC changes

Fork of [lucalabs-de/FairyLightsFabric](https://github.com/lucalabs-de/FairyLightsFabric) (MIT, © Paul Fulham / lucalabs-de),
itself a port of pau101's Fairy Lights. Our branch `quasar/26.3` starts from upstream's `26.1.2` branch
(multiloader: common + fabric + neoforge, 2026-12-06).

## Build
- Target: Minecraft 26.3, NeoForge 26.3.0.115, Java 25. Only the NeoForge module is built (fabric left in the tree, not included).
- `common` compiles against NeoForge instead of a separate NeoForm version.
- Display name "Fairy Lights (Quasar MC)", mod id stays `fairylights`.

## Changes
- **Port 26.3 → 26.4 (2026-12-12, branch `quasar/26.4`):** NeoForge 26.4.0.21-beta, NeoForm 26.4-1.
  - Block sounds are sound sets (`BlockSoundSets.LANTERN`, `state.getSounds(level).placeSound()`).
  - Renderers, block entity renderers and the item tint source register through `RegisterEvent` on the client
    registries (`ClientRegistries.ENTITY_RENDERER` / `BLOCK_ENTITY_RENDERER` / `ITEM_TINT_SOURCE_TYPE`).
  - Glow layer uses vanilla `RenderTypes.entityTranslucentEmissive` (entity pipelines are per-OIT-stage providers now).
  - `Mth.clamp` → `Math.clamp`; dye colours via `CommonColors.TEXTURE_TINT_COLORS.pick`; `getUpdateTag(HolderGetter.Provider)`.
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

## Performance (2026-12-07)
- **One build per frame:** `RenderConstants.submit` records a fastener's geometry once (`VertexRecorder`) and hands the
  solid and glow layers their parts. Upstream ran the whole draw once per layer and discarded half, i.e. built everything twice.
  Recorders are pooled and reset each frame.
- **Still strings are cached:** when a connection's curve hasn't changed (prev == current catenary), the rope, garland
  rings and tinsel strips are built once and replayed (`ConnectionRenderer`, keyed on curve, light, colour and the
  texture sprite so a resource reload rebuilds them). Lights and pennants swing, so they're still built every frame.
- **Per-string culling** (`ConnectionCulling`): a string is drawn only if one of the 16-block sections it passes through
  is in vanilla's visible-section list for the frame (frustum + cave culling). Fail-open when that list is empty.
  Previously every fastener was on the always-draw list, so strings behind walls/terrain were drawn.

## Coloured light (2026-12-07)
- Bulbs and placed lamps tint the area in their own colour through Quasium's coloured/round light
  (`quasar/QuasiumLightColors`, reflection into `io.github.kriskreemurr.quasarmc.quasium.light.LightColorHooks`;
  without Quasium nothing happens). Client side only, nothing saved or sent.
- Strings: each lit block gets its bulbs' colour (several bulbs in one block are mixed); cleared when the block
  goes dark or the string is removed. Placed lamps: colour from the lamp's item, set on load, cleared on removal.
- Colour-cycling bulbs light in their first colour (steady); candle/oil lanterns a flame colour, incandescent a warm
  filament colour.
- String bulbs place light at 14 (15 for the kinds that are 15 anyway; was 15 for all; briefly their own levels, too dim), so
  dense mixed strings don't wash out to white. Old level-15 light blocks are brought down when the string updates.

## Planned
- Ropes baked as GPU meshes.
