package pl.vespera;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class HudEditorScreen extends Screen {
    private int dragId = -1, offX, offY;

    public HudEditorScreen() {
        super(Text.literal("Vespera HUD"));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x99080212);
        VesperaHud.render(ctx, true);

        for (int id = 0; id < 3; id++) {
            int x = VesperaHud.x(id, width), y = VesperaHud.y(id, height);
            int w = VesperaHud.w(id), h = VesperaHud.h(id);
            boolean active = id == dragId;
            boolean hover = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
            int col = active ? 0xFFE0C8FF : (hover ? 0xFFB98CFF : 0xFF8A5CFF);
            VUtil.outline(ctx, x - 2, y - 2, x + w + 2, y + h + 2, col);
            ctx.drawTextWithShadow(textRenderer, VUtil.t(VesperaHud.NAMES[id]), x, y - 12, 0xFFC9A7FF);
        }

        String key = VesperaClient.editorKey.getBoundKeyLocalizedText().getString();
        Text hint = VUtil.t("Przeciągnij elementy myszką  •  " + key + " / ESC - zapisz i zamknij");
        ctx.drawTextWithShadow(textRenderer, hint, (width - textRenderer.getWidth(hint)) / 2, 8, 0xFFE8D9FF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (int id = 2; id >= 0; id--) {
                int x = VesperaHud.x(id, width), y = VesperaHud.y(id, height);
                if (mx >= x && mx <= x + VesperaHud.w(id) && my >= y && my <= y + VesperaHud.h(id)) {
                    dragId = id;
                    offX = (int) mx - x;
                    offY = (int) my - y;
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragId >= 0 && button == 0) {
            int nx = Math.max(0, Math.min(width - VesperaHud.w(dragId), (int) mx - offX));
            int ny = Math.max(0, Math.min(height - VesperaHud.h(dragId), (int) my - offY));
            VesperaConfig.pos[dragId * 2] = nx;
            VesperaConfig.pos[dragId * 2 + 1] = ny;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragId >= 0) {
            dragId = -1;
            VesperaConfig.save();
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || VesperaClient.editorKey.matchesKey(keyCode, scanCode)) {
            VesperaConfig.save();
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
