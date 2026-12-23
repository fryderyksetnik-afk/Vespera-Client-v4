package pl.vespera;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class VUtil {
    private static final Style GALACTIC = Style.EMPTY.withFont(Identifier.of("vespera", "galactic"));
    private static final Style SGA = Style.EMPTY.withFont(Identifier.of("minecraft", "alt"));

    /** Tekst w czcionce Vespera. */
    public static Text t(String s) {
        return Text.literal(s).setStyle(GALACTIC);
    }

    /** Tekst w galaktycznym alfabecie (Standard Galactic Alphabet z Minecrafta). */
    public static Text sga(String s) {
        return Text.literal(s).setStyle(SGA);
    }

    public static float easeOut(float t) {
        t = Math.max(0f, Math.min(1f, t));
        float u = 1f - t;
        return 1f - u * u * u;
    }

    public static int argb(float alpha, int rgb) {
        int a = (int) (Math.max(0f, Math.min(1f, alpha)) * 255f);
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    public static int lerpColor(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
        int g = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
        return (r << 16) | (g << 8) | bl;
    }

    /** Rysuje tekst; pomija go przy prawie zerowej przezroczystości (Minecraft traktuje wtedy kolor jako nieprzezroczysty). */
    public static void text(DrawContext ctx, TextRenderer tr, Text text, int x, int y, float alpha, int rgb) {
        if (alpha < 0.03f) return;
        ctx.drawTextWithShadow(tr, text, x, y, argb(alpha, rgb));
    }

    public static void outline(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
        ctx.fill(x1, y1, x2, y1 + 1, color);
        ctx.fill(x1, y2 - 1, x2, y2, color);
        ctx.fill(x1, y1, x1 + 1, y2, color);
        ctx.fill(x2 - 1, y1, x2, y2, color);
    }

    private VUtil() {}
}
