package de.lucalabs.fairylights.client;

import de.lucalabs.fairylights.Constants;
import de.lucalabs.fairylights.client.events.ClientEventHandler;
import de.lucalabs.fairylights.client.items.StackTint;
import de.lucalabs.fairylights.client.model.light.*;
import de.lucalabs.fairylights.client.renderer.FairyLightModelLayers;
import de.lucalabs.fairylights.client.renderer.block.entity.*;
import de.lucalabs.fairylights.client.renderer.entity.FenceFastenerRenderer;
import de.lucalabs.fairylights.main.blocks.entity.FairyLightBlockEntities;
import de.lucalabs.fairylights.main.entity.FairyLightEntities;
import de.lucalabs.fairylights.platform.NeoForgeModelLoader;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * Client-side registration, mirroring the Fabric {@code FairyLightsClient}. Only loaded on the
 * client ({@link Dist#CLIENT}); all rendering logic itself lives in the common module.
 */
@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class FairyLightsClient {

    private FairyLightsClient() {
    }

    // 26.4: (block) entity renderers are client registries keyed by the (block) entity type's id
    @SubscribeEvent
    public static void onRegisterRenderers(final net.neoforged.neoforge.registries.RegisterEvent event) {
        event.register(net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER, helper -> {
            helper.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(FairyLightBlockEntities.FASTENER),
                    (net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider) NeoForgeFastenerBlockEntityRenderer::new);
            helper.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(FairyLightBlockEntities.LIGHT),
                    (net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider) LightBlockEntityRenderer::new);
        });
        event.register(net.minecraft.client.core.registries.ClientRegistries.ENTITY_RENDERER, helper ->
                helper.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(FairyLightEntities.FASTENER),
                        (net.minecraft.client.renderer.entity.EntityRendererProvider<de.lucalabs.fairylights.main.entity.FenceFastenerEntity>) FenceFastenerRenderer::new));
    }

    @SubscribeEvent
    public static void onRegisterLayerDefinitions(final EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(FairyLightModelLayers.BOW, BowModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.GARLAND_RINGS, GarlandVineRenderer.RingsModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.TINSEL_STRIP, GarlandTinselRenderer.StripModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.FAIRY_LIGHT, FairyLightModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.PAPER_LANTERN, PaperLanternModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.ORB_LANTERN, OrbLanternModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.FLOWER_LIGHT, FlowerLightModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.CANDLE_LANTERN_LIGHT, ColorCandleLanternModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.JACK_O_LANTERN, JackOLanternLightModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.SKULL_LIGHT, SkullLightModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.GHOST_LIGHT, GhostLightModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.SPIDER_LIGHT, SpiderLightModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.WITCH_LIGHT, WitchLightModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.SNOWFLAKE_LIGHT, SnowflakeLightModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.HEART_LIGHT, HeartLightModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.MOON_LIGHT, MoonLightModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.STAR_LIGHT, StarLightModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.ICICLE_LIGHTS_1, () -> IcicleLightsModel.createLayer(1));
        event.registerLayerDefinition(FairyLightModelLayers.ICICLE_LIGHTS_2, () -> IcicleLightsModel.createLayer(2));
        event.registerLayerDefinition(FairyLightModelLayers.ICICLE_LIGHTS_3, () -> IcicleLightsModel.createLayer(3));
        event.registerLayerDefinition(FairyLightModelLayers.ICICLE_LIGHTS_4, () -> IcicleLightsModel.createLayer(4));
        event.registerLayerDefinition(FairyLightModelLayers.METEOR_LIGHT, MeteorLightModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.CANDLE_LANTERN, CandleLanternModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.OIL_LANTERN, OilLanternModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.INCANDESCENT_LIGHT, IncandescentLightModel::createLayer);
        event.registerLayerDefinition(FairyLightModelLayers.TINSEL_WIRE, GarlandTinselRenderer::wireLayer);
        event.registerLayerDefinition(FairyLightModelLayers.VINE_WIRE, GarlandVineRenderer::wireLayer);
        event.registerLayerDefinition(FairyLightModelLayers.PENNANT_WIRE, PennantBuntingRenderer::wireLayer);
        event.registerLayerDefinition(FairyLightModelLayers.LIGHTS_WIRE, HangingLightsRenderer::wireLayer);
    }

    @SubscribeEvent
    public static void onRegisterStandaloneModels(final ModelEvent.RegisterStandalone event) {
        NeoForgeModelLoader.register(event);
    }

    // 26.4: item tint source types are a client registry
    @SubscribeEvent
    public static void onRegisterItemTintSources(final net.neoforged.neoforge.registries.RegisterEvent event) {
        event.register(net.minecraft.client.core.registries.ClientRegistries.ITEM_TINT_SOURCE_TYPE, StackTint.ID, () -> StackTint.CODEC);
    }

    // Quasar MC: highlights are gizmos now (no MultiBufferSource on 26.3); queue them each frame.
    @SubscribeEvent
    public static void onRenderFrame(final RenderFrameEvent.Pre event) {
        if (Minecraft.getInstance().level != null) {
            ClientEventHandler.onLevelRender();
        }
    }
}
