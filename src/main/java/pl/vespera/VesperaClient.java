package pl.vespera;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class VesperaClient implements ClientModInitializer {
    public static KeyBinding openGuiKey;
    public static KeyBinding editorKey;

    @Override
    public void onInitializeClient() {
        VesperaConfig.load();

        // Ustawienia -> Sterowanie -> kategoria "Vespera Client"
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.vespera.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.vespera"));
        editorKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.vespera.editor", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_KP_8, "category.vespera"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new VesperaScreen());
            }
            while (editorKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new HudEditorScreen());
            }
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.currentScreen instanceof HudEditorScreen) return;
            VesperaHud.render(context, false);
        });
    }
}
