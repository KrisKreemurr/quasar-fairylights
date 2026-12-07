package de.lucalabs.fairylights.quasar;

import de.lucalabs.fairylights.main.feature.light.ColorChangingBehavior;
import de.lucalabs.fairylights.main.feature.light.ColorLightBehavior;
import de.lucalabs.fairylights.main.feature.light.Light;
import de.lucalabs.fairylights.main.feature.light.LightBehavior;
import de.lucalabs.fairylights.main.feature.light.MultiLightBehavior;
import de.lucalabs.fairylights.main.feature.light.StandardLightBehavior;
import de.lucalabs.fairylights.main.items.LightVariant;
import de.lucalabs.fairylights.main.items.SimpleLightVariant;
import de.lucalabs.fairylights.main.util.StackData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Quasar MC: tells Quasium's coloured light what colour each fairy light glows, so bulbs on strings and placed lamps
 * tint the area around them. Talks to {@code io.github.kriskreemurr.quasarmc.quasium.light.LightColorHooks} by
 * reflection: without Quasium (or on a server) every call does nothing. Client side, client thread only.
 */
public final class QuasiumLightColors {
    /** Lamps with a flame or a filament: no dye colour of their own, so a fixed warm one. */
    private static final int FLAME = 0xFFAE5C, FILAMENT = 0xFFD49A;

    private static MethodHandle set, clear;
    private static boolean looked;

    private QuasiumLightColors() {}

    private static boolean ready() {
        if (!looked) {
            looked = true;
            try {
                Class<?> c = Class.forName("io.github.kriskreemurr.quasarmc.quasium.light.LightColorHooks", true,
                        QuasiumLightColors.class.getClassLoader());
                MethodHandles.Lookup l = MethodHandles.publicLookup();
                set = l.findStatic(c, "set", MethodType.methodType(void.class, String.class, long.class, int.class));
                clear = l.findStatic(c, "clear", MethodType.methodType(void.class, String.class, long.class));
                de.lucalabs.fairylights.Constants.LOG.info("Quasar: fairy light colours go to Quasium's coloured light");
            } catch (Throwable t) {
                set = clear = null;
                de.lucalabs.fairylights.Constants.LOG.info("Quasar: Quasium's coloured light not found, fairy lights stay uncoloured ({})", t.toString());
            }
        }
        return set != null;
    }

    public static void set(final Level level, final BlockPos pos, final int rgb) {
        if (level == null || !level.isClientSide() || !ready()) return;
        try {
            set.invokeExact(level.dimension().toString(), pos.asLong(), rgb);
        } catch (Throwable t) {
            set = null;
            de.lucalabs.fairylights.Constants.LOG.warn("Quasar: sending a fairy light colour to Quasium failed, colours off", t);
        }
    }

    public static void clear(final Level level, final BlockPos pos) {
        if (level == null || !level.isClientSide() || !ready()) return;
        try {
            clear.invokeExact(level.dimension().toString(), pos.asLong());
        } catch (Throwable t) {
            set = null;
            de.lucalabs.fairylights.Constants.LOG.warn("Quasar: clearing a fairy light colour in Quasium failed, colours off", t);
        }
    }

    /** The steady colour a light gives off (0xRRGGBB); colour-cycling bulbs use their first colour. */
    public static int colorOf(final Light<?> light) {
        return colorOf(light.getItem(), light.getVariant(), light.getBehavior());
    }

    public static int colorOf(final ItemStack stack, final LightVariant<?> variant, final LightBehavior behavior) {
        if (variant == SimpleLightVariant.CANDLE_LANTERN || variant == SimpleLightVariant.OIL_LANTERN) return FLAME;
        if (variant == SimpleLightVariant.INCANDESCENT_LIGHT) return FILAMENT;
        if (ColorChangingBehavior.exists(stack)) {
            final CompoundTag tag = StackData.get(stack);
            final ListTag list = tag == null ? new ListTag() : tag.getListOrEmpty("colors");
            if (!list.isEmpty()) return list.getIntOr(0, 0xFFFFFF) & 0xFFFFFF;
        }
        ColorLightBehavior color = null;
        if (behavior instanceof ColorLightBehavior c) color = c;
        else if (behavior instanceof MultiLightBehavior m) {
            final StandardLightBehavior first = m.get(0);
            if (first != null) color = first;
        }
        if (color == null) return FILAMENT;
        return pack(color.getRed(1.0F), color.getGreen(1.0F), color.getBlue(1.0F));
    }

    private static int pack(final float r, final float g, final float b) {
        return clamp(r) << 16 | clamp(g) << 8 | clamp(b);
    }

    private static int clamp(final float v) {
        return Math.max(0, Math.min(255, Math.round(v * 255.0F)));
    }
}
