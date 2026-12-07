package de.lucalabs.fairylights.client.renderer;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import net.minecraft.client.renderer.BindGroupLayouts;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.lucalabs.fairylights.Constants;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ARGB;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;

public class RenderConstants {

    public static final float HIGHLIGHT_ALPHA = 0.4F;
    public static final int HIGHLIGHT_COLOR = ARGB.colorFromFloat(HIGHLIGHT_ALPHA, 0.0F, 0.0F, 0.0F);
    public static final float HIGHLIGHT_LINE_WIDTH = 2.0F;

    public static final SpriteId TEXTURE = new SpriteId(
            TextureAtlas.LOCATION_BLOCKS,
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "entity/connections"));

    public static final RenderType SOLID = RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS);

    private static final RenderPipeline GLOW_PIPELINE = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pipeline/glow"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER1) // Quasar MC: 26.3 samplers are bind groups
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, true, -1.0F, -1.0F))
            .build();

    public static final RenderType TRANSLUCENT = glowType("fairylights_glow", GLOW_PIPELINE);

    private static final List<RenderType> LAYERS = List.of(SOLID, TRANSLUCENT);

    private static RenderType glowType(final String name, final RenderPipeline pipeline) {
        return RenderType.create(name, RenderSetup.builder(pipeline)
                .withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS)
                .useLightmap()
                .useOverlay()
                .createRenderSetup());
    }

    public static VertexConsumer solid(final FLBufferSource source) {
        return buffer(source, SOLID);
    }

    public static VertexConsumer atlasSolid(final FLBufferSource source) {
        return source.getBuffer(SOLID);
    }

    public static VertexConsumer translucent(final FLBufferSource source) {
        return buffer(source, TRANSLUCENT);
    }

    private static VertexConsumer buffer(final FLBufferSource source, final RenderType type) {
        // Quasar MC: 26.3 SpriteId has no buffer(); look the sprite up and remap UVs ourselves
        return Minecraft.getInstance().getAtlasManager().get(TEXTURE).wrap(source.getBuffer(type));
    }

    // Quasar MC: recorders reused frame to frame (a frame's submits are drawn before the next frame starts).
    private static final java.util.ArrayList<VertexRecorder> POOL = new java.util.ArrayList<>();
    private static int poolUsed;

    /** Called once per frame before the level is drawn. */
    public static void newFrame() {
        poolUsed = 0;
    }

    private static VertexRecorder recorder() {
        if (poolUsed == POOL.size()) {
            POOL.add(new VertexRecorder());
        }
        final VertexRecorder r = POOL.get(poolUsed++);
        r.clear();
        return r;
    }

    /**
     * Quasar MC: builds the geometry once and hands each layer its part. Upstream ran {@code draw} once
     * per layer and threw the other layer's vertices away, so every fastener was built twice per frame.
     */
    public static void submit(final SubmitNodeCollector collector, final PoseStack matrix, final BiConsumer<PoseStack, FLBufferSource> draw) {
        final VertexRecorder solid = recorder();
        final VertexRecorder translucent = recorder();
        draw.accept(new PoseStack(), type -> type == SOLID ? solid : type == TRANSLUCENT ? translucent : DiscardingVertexConsumer.INSTANCE);
        if (!solid.isEmpty()) {
            collector.submitCustomGeometry(matrix, SOLID, (pose, consumer) -> solid.replay(pose, consumer));
        }
        if (!translucent.isEmpty()) {
            collector.submitCustomGeometry(matrix, TRANSLUCENT, (pose, consumer) -> translucent.replay(pose, consumer));
        }
    }

    /** The sprite the string textures live in; changes identity on resource reload. */
    public static Object textureKey() {
        return Minecraft.getInstance().getAtlasManager().get(TEXTURE);
    }
}
