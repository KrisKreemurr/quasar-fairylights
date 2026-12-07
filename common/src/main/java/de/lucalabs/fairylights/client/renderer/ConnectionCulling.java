package de.lucalabs.fairylights.client.renderer;

import de.lucalabs.fairylights.main.connection.Connection;
import de.lucalabs.fairylights.main.util.Curve;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.SectionPos;
import net.minecraft.world.phys.Vec3;

/**
 * Quasar MC: per-string culling. A string is drawn only if at least one of the 16-block sections it
 * passes through is in vanilla's visible-section list for this frame (that list is already frustum-
 * and cave-culled). Fastener block entities stay on the always-draw list ({@code shouldRenderOffScreen}),
 * so without this, strings behind walls or off to the side were always drawn.
 * Fail-open: if the list is empty (e.g. another renderer doesn't fill it) everything is drawn.
 */
public final class ConnectionCulling {
    private static final LongOpenHashSet VISIBLE = new LongOpenHashSet();
    private static final Map<Connection, Sections> SECTIONS = new WeakHashMap<>();
    private static boolean dirty = true;
    private static boolean failOpen = true;

    private ConnectionCulling() {
    }

    /** Called once per frame before the level is drawn. */
    public static void newFrame() {
        dirty = true;
    }

    private static void refresh() {
        dirty = false;
        VISIBLE.clear();
        final Minecraft mc = Minecraft.getInstance();
        if (mc.levelRenderer == null) {
            failOpen = true;
            return;
        }
        for (final SectionRenderDispatcher.RenderSection section : mc.levelRenderer.visibleSections()) {
            VISIBLE.add(section.getSectionNode());
        }
        failOpen = VISIBLE.isEmpty();
    }

    public static boolean isVisible(final Connection conn) {
        if (dirty) {
            refresh();
        }
        if (failOpen) {
            return true;
        }
        final Curve cat = conn.getCatenary();
        if (cat == null) {
            return false;
        }
        Sections s = SECTIONS.get(conn);
        if (s == null || s.curve != cat) {
            s = new Sections(cat, sectionsOf(conn, cat));
            SECTIONS.put(conn, s);
        }
        for (final long key : s.keys) {
            if (VISIBLE.contains(key)) {
                return true;
            }
        }
        return false;
    }

    private static long[] sectionsOf(final Connection conn, final Curve cat) {
        final Vec3 o = conn.getFastener().getConnectionPoint();
        final LongOpenHashSet keys = new LongOpenHashSet();
        add(keys, o.x, o.y, o.z);
        final int n = cat.getCount();
        for (int i = 0; i < n; i++) {
            add(keys, o.x + cat.getX(i), o.y + cat.getY(i), o.z + cat.getZ(i));
        }
        add(keys, o.x + cat.getX(), o.y + cat.getY(), o.z + cat.getZ());
        return keys.toLongArray();
    }

    private static void add(final LongOpenHashSet keys, final double x, final double y, final double z) {
        keys.add(SectionPos.asLong(SectionPos.posToSectionCoord(x), SectionPos.posToSectionCoord(y), SectionPos.posToSectionCoord(z)));
    }

    private record Sections(Curve curve, long[] keys) {
    }
}
