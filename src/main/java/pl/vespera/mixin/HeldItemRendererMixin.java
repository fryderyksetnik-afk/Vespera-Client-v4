package pl.vespera.mixin;

import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.vespera.VesperaConfig;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {

    // Swing: -5 = miecz ciągnięty w dół jak na linie, 0 = normalnie, 5 = powolne pchnięcie do przodu.
    @Inject(method = "applySwingOffset", at = @At("HEAD"))
    private void vespera$swing(MatrixStack matrices, Arm arm, float swingProgress, CallbackInfo ci) {
        int v = VesperaConfig.swing;
        if (v == 0 || swingProgress <= 0f) return;
        float s = MathHelper.sin(swingProgress * (float) Math.PI);
        float k = Math.abs(v) / 5f;
        if (v < 0) {
            matrices.translate(0f, -0.50f * k * s, 0.05f * k * s);
        } else {
            matrices.translate(0f, 0.05f * k * s, -0.55f * k * s);
        }
    }
}
