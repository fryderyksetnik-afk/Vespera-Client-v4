package pl.vespera.mixin;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.vespera.VesperaConfig;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    // Swing > 0: wolniejsza animacja bicia (tylko Twój gracz, tylko wizualnie).
    @Inject(method = "getHandSwingDuration", at = @At("RETURN"), cancellable = true)
    private void vespera$swingDuration(CallbackInfoReturnable<Integer> cir) {
        if (VesperaConfig.swing > 0 && (Object) this instanceof ClientPlayerEntity) {
            int base = cir.getReturnValue();
            cir.setReturnValue(Math.round(base * (1f + VesperaConfig.swing * 0.6f)));
        }
    }
}
