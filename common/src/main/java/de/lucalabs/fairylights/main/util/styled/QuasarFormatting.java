package de.lucalabs.fairylights.main.util.styled;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.TextColor;
import org.jetbrains.annotations.Nullable;

/**
 * Quasar MC: Minecraft 26.3 stripped ChatFormatting down to its constants (no getId/getName/isColor/
 * getColor/getById). The vanilla ids were the declaration order: 16 colours, then the fancy styles.
 */
public final class QuasarFormatting {
    private static final ChatFormatting[] VALUES = ChatFormatting.values();

    private QuasarFormatting() {
    }

    public static int id(final ChatFormatting formatting) {
        return formatting.ordinal();
    }

    @Nullable
    public static ChatFormatting byId(final int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : null;
    }

    public static boolean isColor(final ChatFormatting formatting) {
        return formatting.ordinal() < 16;
    }

    public static String name(final ChatFormatting formatting) {
        return formatting.name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static Integer rgb(final ChatFormatting formatting) {
        final TextColor color = TextColor.fromLegacyFormat(formatting);
        return color == null ? null : color.getValue();
    }
}
