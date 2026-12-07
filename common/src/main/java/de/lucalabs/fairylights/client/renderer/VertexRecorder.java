package de.lucalabs.fairylights.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;

/**
 * Quasar MC: stores vertices so they can be built once and replayed later (or several times).
 * Positions and normals are stored as received (already moved by the recording pose); {@link #replay}
 * moves them by the pose of the frame they are drawn in. Used to draw each fastener once per frame
 * instead of once per render layer, and to keep the static parts of a string (rope, garland rings,
 * tinsel) between frames.
 */
public final class VertexRecorder implements VertexConsumer {
    private static final int FLOATS = 10; // x y z u v nx ny nz u3 v3
    private static final int INTS = 4;    // color overlay light flags

    private static final int HAS_UV3 = 1;

    private float[] f = new float[FLOATS * 64];
    private int[] i = new int[INTS * 64];
    private int count;

    public int size() {
        return this.count;
    }

    public boolean isEmpty() {
        return this.count == 0;
    }

    public void clear() {
        this.count = 0;
    }

    /** Drops spare capacity; for recordings kept between frames. */
    public VertexRecorder trim() {
        this.f = Arrays.copyOf(this.f, this.count * FLOATS);
        this.i = Arrays.copyOf(this.i, this.count * INTS);
        return this;
    }

    private int cur() {
        return this.count - 1;
    }

    @Override
    public VertexConsumer addVertex(final float x, final float y, final float z) {
        if ((this.count + 1) * FLOATS > this.f.length) {
            final int cap = Math.max(64, this.count * 2);
            this.f = Arrays.copyOf(this.f, cap * FLOATS);
            this.i = Arrays.copyOf(this.i, cap * INTS);
        }
        final int fo = this.count * FLOATS;
        final int io = this.count * INTS;
        this.f[fo] = x;
        this.f[fo + 1] = y;
        this.f[fo + 2] = z;
        this.f[fo + 3] = 0.0F;
        this.f[fo + 4] = 0.0F;
        this.f[fo + 5] = 0.0F;
        this.f[fo + 6] = 1.0F;
        this.f[fo + 7] = 0.0F;
        this.f[fo + 8] = 0.0F;
        this.f[fo + 9] = 0.0F;
        this.i[io] = -1;
        this.i[io + 1] = 0;
        this.i[io + 2] = 0;
        this.i[io + 3] = 0;
        this.count++;
        return this;
    }

    @Override
    public VertexConsumer setColor(final int r, final int g, final int b, final int a) {
        return this.setColor((a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | (b & 0xFF));
    }

    @Override
    public VertexConsumer setColor(final int color) {
        if (this.count > 0) this.i[this.cur() * INTS] = color;
        return this;
    }

    @Override
    public VertexConsumer setUv(final float u, final float v) {
        if (this.count > 0) {
            final int fo = this.cur() * FLOATS;
            this.f[fo + 3] = u;
            this.f[fo + 4] = v;
        }
        return this;
    }

    @Override
    public VertexConsumer setUv1(final int u, final int v) {
        if (this.count > 0) this.i[this.cur() * INTS + 1] = (u & 0xFFFF) | (v & 0xFFFF) << 16;
        return this;
    }

    @Override
    public VertexConsumer setUv2(final int u, final int v) {
        if (this.count > 0) this.i[this.cur() * INTS + 2] = (u & 0xFFFF) | (v & 0xFFFF) << 16;
        return this;
    }

    @Override
    public VertexConsumer setUv3(final float u, final float v) {
        if (this.count > 0) {
            final int fo = this.cur() * FLOATS;
            this.f[fo + 8] = u;
            this.f[fo + 9] = v;
            this.i[this.cur() * INTS + 3] |= HAS_UV3;
        }
        return this;
    }

    @Override
    public VertexConsumer setNormal(final float x, final float y, final float z) {
        if (this.count > 0) {
            final int fo = this.cur() * FLOATS;
            this.f[fo + 5] = x;
            this.f[fo + 6] = y;
            this.f[fo + 7] = z;
        }
        return this;
    }

    @Override
    public VertexConsumer setLineWidth(final float width) {
        return this;
    }

    /** Appends this recording to another recorder unchanged (no pose). */
    public void appendTo(final VertexRecorder out) {
        for (int v = 0; v < this.count; v++) {
            final int fo = v * FLOATS;
            final int io = v * INTS;
            out.addVertex(this.f[fo], this.f[fo + 1], this.f[fo + 2]);
            out.setColor(this.i[io]);
            out.setUv(this.f[fo + 3], this.f[fo + 4]);
            out.setUv1(this.i[io + 1] & 0xFFFF, this.i[io + 1] >>> 16);
            out.setUv2(this.i[io + 2] & 0xFFFF, this.i[io + 2] >>> 16);
            out.setNormal(this.f[fo + 5], this.f[fo + 6], this.f[fo + 7]);
            if ((this.i[io + 3] & HAS_UV3) != 0) out.setUv3(this.f[fo + 8], this.f[fo + 9]);
        }
    }

    /** Appends this recording to another recorder, moved by {@code pose}. */
    public void appendTo(final VertexRecorder out, final PoseStack.Pose pose) {
        this.replay(pose, out);
    }

    /** Writes every vertex into {@code out}, moved by {@code pose}. */
    public void replay(final PoseStack.Pose pose, final VertexConsumer out) {
        for (int v = 0; v < this.count; v++) {
            final int fo = v * FLOATS;
            final int io = v * INTS;
            out.addVertex(pose, this.f[fo], this.f[fo + 1], this.f[fo + 2]);
            out.setColor(this.i[io]);
            out.setUv(this.f[fo + 3], this.f[fo + 4]);
            out.setUv1(this.i[io + 1] & 0xFFFF, this.i[io + 1] >>> 16);
            out.setUv2(this.i[io + 2] & 0xFFFF, this.i[io + 2] >>> 16);
            out.setNormal(pose, this.f[fo + 5], this.f[fo + 6], this.f[fo + 7]);
            if ((this.i[io + 3] & HAS_UV3) != 0) out.setUv3(this.f[fo + 8], this.f[fo + 9]);
        }
    }
}
