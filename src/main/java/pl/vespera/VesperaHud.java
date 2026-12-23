package pl.vespera;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

public final class VesperaHud {
    public static final int STATS = 0, TARGET = 1, LOWHP = 2;
    public static final String[] NAMES = {"FPS / PING", "TARGET HUD", "LOW HP"};
    private static final int[] W = {84, 156, 176};
    private static final int[] H = {24, 66, 28};

    private static final Identifier HEART_CONTAINER = Identifier.ofVanilla("hud/heart/container");
    private static final Identifier HEART_FULL = Identifier.ofVanilla("hud/heart/full");
    private static final Identifier HEART_HALF = Identifier.ofVanilla("hud/heart/half");

    private static PlayerEntity lastTarget;
    private static long lastSeen;

    public static int w(int id) { return W[id]; }
    public static int h(int id) { return H[id]; }

    public static int x(int id, int sw) {
        int v = VesperaConfig.pos[id * 2];
        if (v == VesperaConfig.UNSET) {
            v = switch (id) {
                case STATS -> 4;
                case TARGET -> sw / 2 + 24;
                default -> (sw - W[LOWHP]) / 2;
            };
        }
        return Math.max(0, Math.min(sw - W[id], v));
    }

    public static int y(int id, int sh) {
        int v = VesperaConfig.pos[id * 2 + 1];
        if (v == VesperaConfig.UNSET) {
            v = switch (id) {
                case STATS -> 4;
                case TARGET -> sh / 2 - 33;
                default -> 34;
            };
        }
        return Math.max(0, Math.min(sh - H[id], v));
    }

    public static void render(DrawContext ctx, boolean editor) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        if (!editor && mc.options.hudHidden) return;
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        long now = Util.getMeasuringTimeMs();

        // --- FPS / PING ---
        if (editor || VesperaConfig.showHud) {
            int fps = mc.getCurrentFps();
            if (VesperaConfig.boostFps) fps *= 2; // wizualny x2
            int ping = 0;
            if (mc.getNetworkHandler() != null) {
                var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                if (entry != null) ping = entry.getLatency();
            }
            int x = x(STATS, sw), y = y(STATS, sh);
            ctx.drawTextWithShadow(mc.textRenderer, VUtil.t("FPS: " + fps), x, y + 1, 0xFFC9A7FF);
            ctx.drawTextWithShadow(mc.textRenderer, VUtil.t("PING: " + ping + "ms"), x, y + 13, 0xFFA98BFF);
        }

        // --- TARGET HUD ---
        PlayerEntity target = null;
        if (editor) {
            target = mc.player;
        } else if (VesperaConfig.targetHud && mc.currentScreen == null) {
            Entity e = mc.targetedEntity;
            if (e instanceof PlayerEntity p && p != mc.player) {
                lastTarget = p;
                lastSeen = now;
            }
            if (lastTarget != null && now - lastSeen < 400 && lastTarget.isAlive()) target = lastTarget;
        }
        if (target != null) drawTarget(ctx, mc, target, x(TARGET, sw), y(TARGET, sh));

        // --- LOW HP ---
        boolean low = mc.player.isAlive() && mc.player.getHealth() < 6.0f;
        if (editor || (VesperaConfig.lowHpWarn && low && mc.currentScreen == null)) {
            drawLowHp(ctx, mc, x(LOWHP, sw), y(LOWHP, sh), now);
        }
    }

    private static void drawTarget(DrawContext ctx, MinecraftClient mc, PlayerEntity p, int x, int y) {
        int w = W[TARGET], h = H[TARGET];
        ctx.fill(x, y, x + w, y + h, 0xDD0B0620);
        VUtil.outline(ctx, x, y, x + w, y + h, 0xFF6F45D6);
        ctx.fill(x, y, x + w, y + 2, 0xFFA06BFF);
        ctx.fill(x + 4, y + 4, x + 44, y + 62, 0xFF160C36);

        InventoryScreen.drawEntity(ctx, x + 4, y + 4, x + 44, y + 62, 24, 0.0625f,
                x + 24 - 28, y + 22, p);

        ctx.drawTextWithShadow(mc.textRenderer, VUtil.t(p.getName().getString()), x + 50, y + 8, 0xFFF0E6FF);

        float health = Math.max(0f, p.getHealth());
        int hearts = Math.min(20, (int) Math.ceil(Math.max(1f, p.getMaxHealth()) / 2f));
        for (int i = 0; i < hearts; i++) {
            int hx = x + 50 + (i % 10) * 9;
            int hy = y + 24 + (i / 10) * 10;
            ctx.drawGuiTexture(RenderLayer::getGuiTextured, HEART_CONTAINER, hx, hy, 9, 9);
            if (health >= 2f * (i + 1)) {
                ctx.drawGuiTexture(RenderLayer::getGuiTextured, HEART_FULL, hx, hy, 9, 9);
            } else if (health >= 2f * i + 1f) {
                ctx.drawGuiTexture(RenderLayer::getGuiTextured, HEART_HALF, hx, hy, 9, 9);
            }
        }
    }

    private static void drawLowHp(DrawContext ctx, MinecraftClient mc, int x, int y, long now) {
        int w = W[LOWHP], h = H[LOWHP];
        float t = now / 1000f;
        float pulse = 0.5f + 0.5f * (float) Math.sin(t * 9f);
        ctx.fill(x, y, x + w, y + h, VUtil.argb(0.80f, 0x0B0620));
        VUtil.outline(ctx, x, y, x + w, y + h, VUtil.argb(0.5f + 0.5f * pulse, 0xFF4F7A));

        float scale = 1f + 0.15f * pulse;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x + 15f, y + h / 2f, 0f);
        ctx.getMatrices().scale(scale, scale, 1f);
        ctx.drawGuiTexture(RenderLayer::getGuiTextured, HEART_CONTAINER, -9, -9, 18, 18);
        ctx.drawGuiTexture(RenderLayer::getGuiTextured, HEART_FULL, -9, -9, 18, 18);
        ctx.getMatrices().pop();

        VUtil.text(ctx, mc.textRenderer, VUtil.t("Masz poniżej 3 serc!"), x + 32, y + 10,
                0.55f + 0.45f * pulse, 0xFF6B8A);
    }

    private VesperaHud() {}
}
