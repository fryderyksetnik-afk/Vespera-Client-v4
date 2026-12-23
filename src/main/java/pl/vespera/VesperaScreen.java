package pl.vespera;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.util.Random;

public class VesperaScreen extends Screen {
    private static final Identifier GALAXY = Identifier.of("vespera", "textures/gui/galaxy.png");
    private static final Identifier ICON = Identifier.of("vespera", "textures/gui/icon.png");
    private static final int GALAXY_W = 384, GALAXY_H = 216, ICON_SIZE = 256;

    // paleta - tylko fiolety
    private static final int C_PANEL = 0x0B0620;
    private static final int C_CARD = 0x160C36;
    private static final int C_CARD_HOVER = 0x20124A;
    private static final int C_ACCENT = 0x8A5CFF;
    private static final int C_ACCENT_LIGHT = 0xC9A7FF;
    private static final int C_TEXT = 0xF0E6FF;
    private static final int C_DIM = 0x9F86E8;
    private static final int C_OFF = 0x2E2152;

    private static final String[] TABS = {"HUD", "Visuals", "Swing", "Wydajność", "Info"};

    // typy wierszy
    private static final int T_TOGGLE = 0, T_BUTTON = 1, T_SLIDER = 2;

    private record Row(int type, int id, String title, String sub, int h) {}

    private static final Row[][] ROWS = {
            { // HUD
                    new Row(T_TOGGLE, 0, "FPS i Ping", "Licznik w rogu ekranu", 36),
                    new Row(T_TOGGLE, 1, "Target HUD", "Gracz na celowniku: postać i serca", 36),
                    new Row(T_TOGGLE, 2, "Alert niskiego HP", "Migające serce poniżej 3 serc", 36),
                    new Row(T_BUTTON, 0, "Przesuń elementy HUD", "Przeciągnij myszką (domyślnie Numpad 8)", 36)
            },
            { // Visuals
                    new Row(T_TOGGLE, 3, "Galaktyczne niebo", "Fioletowe niebo i gwiazdy cały czas", 36)
            },
            { // Swing
                    new Row(T_SLIDER, 0, "Swing", "", 70)
            },
            { // Wydajność
                    new Row(T_TOGGLE, 4, "Boost FPS", "x2 licznika FPS (tylko wizualnie)", 36)
            },
            {} // Info
    };
    private static final int ROW_GAP = 5;

    private static final int STAR_COUNT = 140;
    private final float[] starX = new float[STAR_COUNT];
    private final float[] starY = new float[STAR_COUNT];
    private final float[] starPhase = new float[STAR_COUNT];
    private final float[] starSpeed = new float[STAR_COUNT];

    private long openTime, tabSwitchTime;
    private int tab = 0;
    private float tabIndY;
    private final float[] togAnim = new float[5];
    private boolean draggingSlider = false;

    // animacja klikania
    private int rippleKey = -1, rippleX, rippleY;
    private long rippleStart;

    private int panelX, panelY, panelW, panelH;
    private int sideX, sideY, sideW, contX, contY, contW;
    private static final int HEADER_H = 48, TAB_H = 26, TAB_GAP = 4;

    public VesperaScreen() {
        super(Text.literal("Vespera Client"));
    }

    @Override
    protected void init() {
        openTime = Util.getMeasuringTimeMs();
        tabSwitchTime = openTime;
        for (int i = 0; i < togAnim.length; i++) togAnim[i] = getToggle(i) ? 1f : 0f;
        Random r = new Random(1337);
        for (int i = 0; i < STAR_COUNT; i++) {
            starX[i] = r.nextFloat();
            starY[i] = r.nextFloat();
            starPhase[i] = r.nextFloat() * 6.28f;
            starSpeed[i] = 0.4f + r.nextFloat() * 1.6f;
        }
        panelW = 430;
        panelH = 250;
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
        sideX = panelX + 10;
        sideY = panelY + HEADER_H + 8;
        sideW = 104;
        contX = panelX + 124;
        contY = sideY;
        contW = panelX + panelW - 12 - contX;
        tabIndY = tabY(tab);
    }

    private int tabY(int i) {
        return sideY + i * (TAB_H + TAB_GAP);
    }

    private int rowY(int tabIndex, int idx) {
        int y = contY;
        for (int i = 0; i < idx; i++) y += ROWS[tabIndex][i].h + ROW_GAP;
        return y;
    }

    private boolean getToggle(int id) {
        return switch (id) {
            case 0 -> VesperaConfig.showHud;
            case 1 -> VesperaConfig.targetHud;
            case 2 -> VesperaConfig.lowHpWarn;
            case 3 -> VesperaConfig.galacticSky;
            default -> VesperaConfig.boostFps;
        };
    }

    private void flipToggle(int id) {
        switch (id) {
            case 0 -> VesperaConfig.showHud = !VesperaConfig.showHud;
            case 1 -> VesperaConfig.targetHud = !VesperaConfig.targetHud;
            case 2 -> VesperaConfig.lowHpWarn = !VesperaConfig.lowHpWarn;
            case 3 -> VesperaConfig.galacticSky = !VesperaConfig.galacticSky;
            default -> VesperaConfig.boostFps = !VesperaConfig.boostFps;
        }
        VesperaConfig.save();
    }

    private void ripple(int key, double mx, double my) {
        rippleKey = key;
        rippleX = (int) mx;
        rippleY = (int) my;
        rippleStart = Util.getMeasuringTimeMs();
    }

    private void txt(DrawContext ctx, Text t, int x, int y, float alpha, int rgb) {
        VUtil.text(ctx, textRenderer, t, x, y, alpha, rgb);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = Util.getMeasuringTimeMs();
        float time = now / 1000f;
        float intro = VUtil.easeOut((now - openTime) / 450f);
        int slide = Math.round((1f - intro) * 24f);

        // --- tło: pikselowa galaktyka ---
        float scale = Math.max((float) width / GALAXY_W, (float) height / GALAXY_H) * 1.06f;
        int dw = Math.round(GALAXY_W * scale), dh = Math.round(GALAXY_H * scale);
        int dx = (width - dw) / 2 + Math.round((float) Math.sin(time * 0.15f) * 8f);
        int dy = (height - dh) / 2 + Math.round((float) Math.cos(time * 0.12f) * 5f);
        ctx.drawTexture(RenderLayer::getGuiTextured, GALAXY, dx, dy, 0, 0, dw, dh,
                GALAXY_W, GALAXY_H, GALAXY_W, GALAXY_H, VUtil.argb(intro, 0xFFFFFF));
        ctx.fill(0, 0, width, height, VUtil.argb(0.30f * intro, 0x0A0220));

        // --- kwadratowe, migoczące gwiazdy ---
        for (int i = 0; i < STAR_COUNT; i++) {
            float tw = 0.5f + 0.5f * (float) Math.sin(time * starSpeed[i] + starPhase[i]);
            int sx = (int) (starX[i] * width);
            int sy = (int) (((starY[i] + time * 0.004f * starSpeed[i]) % 1f) * height);
            int size = starSpeed[i] > 1.6f ? 2 : 1;
            ctx.fill(sx, sy, sx + size, sy + size, VUtil.argb((0.25f + 0.75f * tw) * intro, 0xE2CCFF));
        }

        // --- panel ---
        int px = panelX, py = panelY + slide;
        ctx.fill(px - 2, py - 2, px + panelW + 2, py + panelH + 2, VUtil.argb(0.35f * intro, C_ACCENT));
        ctx.fill(px, py, px + panelW, py + panelH, VUtil.argb(0.86f * intro, C_PANEL));
        int segs = 40;
        for (int i = 0; i < segs; i++) {
            float k = (float) i / segs;
            float wave = 0.5f + 0.5f * (float) Math.sin(time * 1.5f + k * 6.28f);
            int x1 = px + (panelW * i) / segs, x2 = px + (panelW * (i + 1)) / segs;
            ctx.fill(x1, py, x2, py + 2, VUtil.argb(intro, VUtil.lerpColor(0x7A3DFF, 0xBE6BFF, wave)));
        }

        // --- nagłówek ---
        float pulse = 1f + 0.06f * (float) Math.sin(time * 2.2f);
        int iconDraw = 30;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(px + 14 + iconDraw / 2f, py + 9 + iconDraw / 2f, 0);
        ctx.getMatrices().scale(pulse, pulse, 1f);
        ctx.drawTexture(RenderLayer::getGuiTextured, ICON, -iconDraw / 2, -iconDraw / 2, 0, 0,
                iconDraw, iconDraw, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE, VUtil.argb(intro, 0xFFFFFF));
        ctx.getMatrices().pop();

        txt(ctx, VUtil.t("V E S P E R A   C L I E N T"), px + 52, py + 11, intro, C_TEXT);
        txt(ctx, VUtil.sga("vespera client"), px + 52, py + 25, intro, C_DIM);

        String nick = client.getSession().getUsername();
        Text nickText = VUtil.t(nick);
        int nickX = px + panelW - 14 - textRenderer.getWidth(nickText);
        txt(ctx, nickText, nickX, py + 15, intro, 0xFFFFFF);
        ctx.drawTexture(RenderLayer::getGuiTextured, ICON, nickX - 14, py + 14, 0, 0,
                10, 10, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE, VUtil.argb(intro, 0xFFFFFF));
        ctx.fill(px + 12, py + HEADER_H - 4, px + panelW - 12, py + HEADER_H - 3, VUtil.argb(0.5f * intro, C_ACCENT));

        // --- zakładki ---
        tabIndY += (tabY(tab) - tabIndY) * 0.3f;
        int indY = Math.round(tabIndY) + slide;
        ctx.fill(sideX, indY, sideX + sideW, indY + TAB_H, VUtil.argb(0.9f * intro, 0x2A1668));
        ctx.fill(sideX, indY, sideX + 3, indY + TAB_H, VUtil.argb(intro, C_ACCENT_LIGHT));
        for (int i = 0; i < TABS.length; i++) {
            int ty = tabY(i) + slide;
            boolean hover = mouseX >= sideX && mouseX <= sideX + sideW && mouseY >= ty - slide && mouseY <= ty - slide + TAB_H;
            if (hover && i != tab) {
                ctx.fill(sideX, ty, sideX + sideW, ty + TAB_H, VUtil.argb(0.5f * intro, C_CARD));
            }
            drawRipple(ctx, 1000 + i, sideX, ty, sideW, TAB_H, intro);
            int col = i == tab ? C_TEXT : (hover ? C_ACCENT_LIGHT : C_DIM);
            txt(ctx, VUtil.t(TABS[i]), sideX + 12, ty + 9, intro, col);
        }

        // --- zawartość zakładki ---
        float sw = VUtil.easeOut((now - tabSwitchTime) / 250f);
        float cf = intro * sw;
        int shift = Math.round((1f - sw) * 12f);

        for (int i = 0; i < togAnim.length; i++) {
            togAnim[i] += ((getToggle(i) ? 1f : 0f) - togAnim[i]) * 0.25f;
        }

        Row[] rows = ROWS[tab];
        for (int i = 0; i < rows.length; i++) {
            int ry = rowY(tab, i) + slide;
            drawRow(ctx, rows[i], tab * 100 + i, contX + shift, ry, contW, cf, mouseX, mouseY - slide);
        }

        if (tab == 4) {
            int cx = contX + shift, cy = contY + slide;
            String k1 = VesperaClient.openGuiKey.getBoundKeyLocalizedText().getString();
            String k2 = VesperaClient.editorKey.getBoundKeyLocalizedText().getString();
            txt(ctx, VUtil.t("Vespera Client 1.0.0"), cx, cy + 2, cf, C_TEXT);
            txt(ctx, VUtil.t("Otwórz GUI: " + k1), cx, cy + 20, cf, C_ACCENT_LIGHT);
            txt(ctx, VUtil.t("Przesuwanie HUD: " + k2), cx, cy + 34, cf, C_ACCENT_LIGHT);
            txt(ctx, VUtil.t("Zmiana klawiszy: Ustawienia > Sterowanie > Vespera Client"), cx, cy + 52, cf, C_DIM);
            txt(ctx, VUtil.t("Czcionka: Poppins (SIL Open Font License)"), cx, cy + 66, cf, C_DIM);
        }

        // --- stopka ---
        Text foot = VUtil.t(VesperaClient.openGuiKey.getBoundKeyLocalizedText().getString() + " / ESC - zamknij");
        txt(ctx, foot, px + panelW - 12 - textRenderer.getWidth(foot), py + panelH - 14, 0.8f * intro, C_DIM);
    }

    private void drawRipple(DrawContext ctx, int key, int x, int y, int w, int h, float alpha) {
        if (rippleKey != key) return;
        float t = (Util.getMeasuringTimeMs() - rippleStart) / 450f;
        if (t >= 1f) return;
        int r = Math.round(VUtil.easeOut(t) * Math.max(w, h) * 1.3f);
        ctx.enableScissor(x, y, x + w, y + h);
        ctx.fill(rippleX - r, rippleY - r, rippleX + r, rippleY + r,
                VUtil.argb((1f - t) * 0.40f * alpha, C_ACCENT_LIGHT));
        ctx.disableScissor();
    }

    private void drawRow(DrawContext ctx, Row r, int key, int x, int y, int w, float alpha, int mouseX, int mouseY) {
        boolean hover = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + r.h;
        // efekt wciśnięcia: karta na chwilę się zmniejsza
        int inset = 0;
        if (rippleKey == key) {
            float t = (Util.getMeasuringTimeMs() - rippleStart) / 1000f;
            inset = t < 0.08f ? 2 : (t < 0.18f ? 1 : 0);
        }
        int cx = x + inset, cy = y + inset, cw = w - inset * 2, ch = r.h - inset * 2;
        ctx.fill(cx, cy, cx + cw, cy + ch, VUtil.argb(0.9f * alpha, hover ? C_CARD_HOVER : C_CARD));

        float active = r.type == T_TOGGLE ? togAnim[r.id] : 1f;
        ctx.fill(cx, cy, cx + 2, cy + ch, VUtil.argb(alpha, VUtil.lerpColor(0x3A2C6A, C_ACCENT, active)));
        drawRipple(ctx, key, cx, cy, cw, ch, alpha);

        txt(ctx, VUtil.t(r.title), x + 10, y + 8, alpha, 0xFFFFFF);
        if (!r.sub.isEmpty()) txt(ctx, VUtil.t(r.sub), x + 10, y + 21, alpha, C_DIM);

        if (r.type == T_TOGGLE) {
            int tw = 30, th = 14;
            int tx = x + w - tw - 10, ty = y + (r.h - th) / 2;
            float tog = togAnim[r.id];
            ctx.fill(tx, ty, tx + tw, ty + th, VUtil.argb(alpha, VUtil.lerpColor(C_OFF, C_ACCENT, tog)));
            int knob = 10;
            int kx = tx + 2 + Math.round((tw - knob - 4) * tog);
            ctx.fill(kx, ty + 2, kx + knob, ty + 2 + knob, VUtil.argb(alpha, 0xFFFFFF));
        } else if (r.type == T_BUTTON) {
            txt(ctx, VUtil.t(">"), x + w - 18, y + (r.h - 8) / 2, alpha, C_ACCENT_LIGHT);
        } else {
            drawSlider(ctx, x, y, w, alpha);
        }
    }

    private void drawSlider(DrawContext ctx, int x, int y, int w, float alpha) {
        int v = VesperaConfig.swing;
        int trackX = x + 12, trackW = w - 24, trackY = y + 34;

        String val = (v > 0 ? "+" : "") + v;
        Text valText = VUtil.t(val);
        txt(ctx, VUtil.t("Animacja bicia (-5 do 5)"), x + 10, y + 8, alpha, C_DIM);
        txt(ctx, valText, x + w - 10 - textRenderer.getWidth(valText), y + 8, alpha, C_ACCENT_LIGHT);

        ctx.fill(trackX, trackY, trackX + trackW, trackY + 2, VUtil.argb(alpha, C_OFF));
        int centerX = trackX + trackW / 2;
        int handleX = trackX + Math.round((v + 5) / 10f * trackW);
        ctx.fill(Math.min(centerX, handleX), trackY, Math.max(centerX, handleX), trackY + 2, VUtil.argb(alpha, C_ACCENT));
        for (int i = 0; i <= 10; i++) {
            int tx = trackX + Math.round(i / 10f * trackW);
            int len = i == 5 ? 6 : 3;
            ctx.fill(tx, trackY - len / 2, tx + 1, trackY + 2 + len / 2, VUtil.argb(0.7f * alpha, C_DIM));
        }
        ctx.fill(handleX - 3, trackY - 6, handleX + 3, trackY + 8, VUtil.argb(alpha, 0xFFFFFF));
        ctx.fill(handleX - 2, trackY - 5, handleX + 2, trackY + 7, VUtil.argb(alpha, C_ACCENT_LIGHT));

        txt(ctx, VUtil.t("-5 w dół"), trackX, y + 52, alpha, C_DIM);
        Text mid = VUtil.t("0");
        txt(ctx, mid, centerX - textRenderer.getWidth(mid) / 2, y + 52, alpha, C_DIM);
        Text right = VUtil.t("5 wolno do przodu");
        txt(ctx, right, trackX + trackW - textRenderer.getWidth(right), y + 52, alpha, C_DIM);
    }

    private void setSliderFromMouse(double mx) {
        int trackX = contX + 12, trackW = contW - 24;
        int v = (int) Math.round((mx - trackX) / trackW * 10.0 - 5.0);
        VesperaConfig.swing = Math.max(-5, Math.min(5, v));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (int i = 0; i < TABS.length; i++) {
                int ty = tabY(i);
                if (mx >= sideX && mx <= sideX + sideW && my >= ty && my <= ty + TAB_H) {
                    ripple(1000 + i, mx, my);
                    if (tab != i) {
                        tab = i;
                        tabSwitchTime = Util.getMeasuringTimeMs();
                    }
                    return true;
                }
            }
            Row[] rows = ROWS[tab];
            for (int i = 0; i < rows.length; i++) {
                int ry = rowY(tab, i);
                Row r = rows[i];
                if (mx >= contX && mx <= contX + contW && my >= ry && my <= ry + r.h) {
                    ripple(tab * 100 + i, mx, my);
                    if (r.type == T_TOGGLE) {
                        flipToggle(r.id);
                    } else if (r.type == T_BUTTON) {
                        client.setScreen(new HudEditorScreen());
                    } else if (my >= ry + 24) {
                        draggingSlider = true;
                        setSliderFromMouse(mx);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (draggingSlider && button == 0) {
            setSliderFromMouse(mx);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (draggingSlider) {
            draggingSlider = false;
            VesperaConfig.save();
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || VesperaClient.openGuiKey.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
