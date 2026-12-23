package pl.vespera.mixin;

import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.vespera.VUtil;
import pl.vespera.VesperaConfig;

@Mixin(ClientWorld.class)
public abstract class ClientWorldMixin {

    // Galaktyczne niebo: fioletowy, lekko pulsujący kolor nieba (tylko Overworld).
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void vespera$skyColor(Vec3d cameraPos, float tickDelta, CallbackInfoReturnable<Integer> cir) {
        if (!VesperaConfig.galacticSky) return;
        if (((ClientWorld) (Object) this).getRegistryKey() != World.OVERWORLD) return;
        float s = 0.5f + 0.5f * (float) Math.sin(Util.getMeasuringTimeMs() / 2500.0);
        cir.setReturnValue(0xFF000000 | VUtil.lerpColor(0x24104F, 0x4B1A8C, s));
    }

    // Gwiazdy widoczne cały czas, także w dzień.
    @Inject(method = "getStarBrightness", at = @At("RETURN"), cancellable = true)
    private void vespera$stars(float tickDelta, CallbackInfoReturnable<Float> cir) {
        if (!VesperaConfig.galacticSky) return;
        if (((ClientWorld) (Object) this).getRegistryKey() != World.OVERWORLD) return;
        cir.setReturnValue(1.0f);
    }
}
