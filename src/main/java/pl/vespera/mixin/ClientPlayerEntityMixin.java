package pl.vespera.mixin;

import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {

    // Ukryty, stały No Push: gracz nie jest wypychany z bloków.
    @Inject(method = "pushOutOfBlocks", at = @At("HEAD"), cancellable = true)
    private void vespera$noPush(double x, double z, CallbackInfo ci) {
        ci.cancel();
    }
}
