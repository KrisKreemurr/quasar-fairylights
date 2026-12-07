package de.lucalabs.fairylights.client.renderer.block.entity;

import de.lucalabs.fairylights.client.renderer.FLBufferSource;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.lucalabs.fairylights.main.connection.Connection;
import de.lucalabs.fairylights.client.renderer.RenderConstants;
import de.lucalabs.fairylights.client.renderer.DiscardingVertexConsumer;
import de.lucalabs.fairylights.client.renderer.VertexRecorder;
import de.lucalabs.fairylights.main.util.Catenary;
import de.lucalabs.fairylights.main.util.Curve;
import de.lucalabs.fairylights.main.util.MathHelper;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import java.util.function.Function;

public abstract class ConnectionRenderer<C extends Connection> {
    private final WireModel model;
    private final float wireInflate;

    protected ConnectionRenderer(final Function<ModelLayerLocation, ModelPart> baker, final ModelLayerLocation wireModelLocation) {
        this(baker, wireModelLocation, 0.0F);
    }

    protected ConnectionRenderer(final Function<ModelLayerLocation, ModelPart> baker, final ModelLayerLocation wireModelLocation, final float wireInflate) {
        this.model = new WireModel(baker.apply(wireModelLocation));
        this.wireInflate = wireInflate;
    }

    public void render(
            final C conn,
            final float delta,
            final PoseStack matrix,
            final FLBufferSource source,
            final int packedLight,
            final int packedOverlay) {

        final Curve currCat = conn.getCatenary();
        final Curve prevCat = conn.getPrevCatenary();

        if (currCat != null && prevCat != null) {
            // Quasar MC: a string that isn't moving is built once and replayed (rope, rings, tinsel);
            // only animated parts (lights, pennants) are built every frame.
            if (currCat == prevCat) {
                final int key = 31 * (31 * packedLight + packedOverlay) + this.staticKey(conn);
                final Object texture = RenderConstants.textureKey();
                Cached cached = this.cache.get(conn);
                if (cached == null || cached.curve != currCat || cached.key != key || cached.texture != texture) {
                    final VertexRecorder rec = new VertexRecorder();
                    this.renderStatic(conn, currCat, delta, new PoseStack(), type -> type == RenderConstants.SOLID ? rec : DiscardingVertexConsumer.INSTANCE, packedLight, packedOverlay);
                    cached = new Cached(currCat, key, texture, rec.trim());
                    this.cache.put(conn, cached);
                }
                cached.mesh.replay(matrix.last(), source.getBuffer(RenderConstants.SOLID));
                if (!this.hookIsStatic()) {
                    this.render(conn, currCat, delta, matrix, source, packedLight, packedOverlay);
                }
                return;
            }
            final Curve cat = prevCat.lerp(currCat, delta);
            this.renderStatic(conn, cat, delta, matrix, source, packedLight, packedOverlay);
            if (!this.hookIsStatic()) {
                this.render(conn, cat, delta, matrix, source, packedLight, packedOverlay);
            }
        }
    }

    private final java.util.Map<Connection, Cached> cache = new java.util.WeakHashMap<>();

    private record Cached(Curve curve, int key, Object texture, VertexRecorder mesh) {
    }

    /** Extra data the static mesh depends on (besides the curve, light and texture). */
    protected int staticKey(final C conn) {
        return this.getWireColor(conn);
    }

    /** Whether {@link #render(Connection, Curve, float, PoseStack, FLBufferSource, int, int)} draws only unmoving, solid geometry. */
    protected boolean hookIsStatic() {
        return true;
    }

    private void renderStatic(
            final C conn,
            final Curve cat,
            final float delta,
            final PoseStack matrix,
            final FLBufferSource source,
            final int packedLight,
            final int packedOverlay) {
        {
            final Curve.SegmentIterator it = cat.iterator();
            final VertexConsumer buf = RenderConstants.solid(source);

            final int color = this.getWireColor(conn);
            final float r = ((color >> 16) & 0xFF) / 255.0F;
            final float g = ((color >> 8) & 0xFF) / 255.0F;
            final float b = (color & 0xFF) / 255.0F;

            while (it.next()) {
                matrix.pushPose();
                matrix.translate(it.getX(0.0F), it.getY(0.0F),  it.getZ(0.0F));
                matrix.rotate(Axis.YP.rotation(MathHelper.PI / 2.0F - it.getYaw()));
                matrix.rotate(Axis.XP.rotation(-it.getPitch()));
                matrix.scale(1.0F + this.wireInflate, 1.0F, it.getLength() * 16.0F);
                this.model.renderToBuffer(matrix, buf, packedLight, packedOverlay, r, g, b, 1.0F);
                matrix.popPose();
                this.renderSegment(conn, it, delta, matrix, packedLight, source, packedOverlay);
            }
            if (this.hookIsStatic()) {
                this.render(conn, cat, delta, matrix, source, packedLight, packedOverlay);
            }
        }
    }

    protected int getWireColor(final C conn) {
        return 0xFFFFFF;
    }

    protected void render(
            final C conn,
            final Curve catenary,
            final float delta,
            final PoseStack matrix,
            final FLBufferSource source,
            final int packedLight,
            final int packedOverlay) {}

    protected void renderSegment(final C connection, final Catenary.SegmentView it, final float delta, final PoseStack matrix, final int packedLight, final FLBufferSource source, final int packedOverlay) {}

    public static class WireModel extends Model<Void> {
        final ModelPart root;

        WireModel(final ModelPart root) {
            super(root, RenderTypes::entityCutout);
            this.root = root;
        }

        public void renderToBuffer(final PoseStack matrix, final VertexConsumer builder, final int light, final int overlay, final float r, final float g, final float b, final float a) {
            this.root.render(matrix, builder, light, overlay, ARGB.colorFromFloat(a, r, g, b));
        }

        public static LayerDefinition createLayer(final int u, final int v, final int size) {
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create()
                    .texOffs(u, v)
                    .addBox(-size * 0.5F, -size * 0.5F, 0.0F, size, size, 1.0F), PartPose.ZERO);
            return LayerDefinition.create(mesh, 128, 128);
        }
    }
}
