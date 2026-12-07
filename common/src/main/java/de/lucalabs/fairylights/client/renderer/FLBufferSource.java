package de.lucalabs.fairylights.client.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * Quasar MC: stand-in for vanilla's {@code FLBufferSource}, which Minecraft 26.2 removed.
 * Fairy Lights' renderers ask for a buffer per render type; {@link RenderConstants#submit} answers
 * with the consumer of the matching {@code submitCustomGeometry} call.
 */
@FunctionalInterface
public interface FLBufferSource {
    VertexConsumer getBuffer(RenderType type);
}
