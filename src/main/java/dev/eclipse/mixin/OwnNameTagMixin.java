package dev.eclipse.mixin;

import dev.eclipse.Module;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;

/** Vanilla hides your own name tag; show it in third person. */
@Mixin(LivingEntityRenderer.class)
public class OwnNameTagMixin {
	@Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
	private void eclipse$ownName(LivingEntity entity, double distance, CallbackInfoReturnable<Boolean> cir) {
		Minecraft mc = Minecraft.getInstance();
		if (Module.NICK_LOGO.enabled && entity == mc.player && mc.screen == null && !mc.options.hideGui
				&& !mc.options.getCameraType().isFirstPerson()) {
			cir.setReturnValue(true);
		}
	}
}
