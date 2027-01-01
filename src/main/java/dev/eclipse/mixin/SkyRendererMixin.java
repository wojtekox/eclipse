package dev.eclipse.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eclipse.Module;
import dev.eclipse.Sky;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.world.level.MoonPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the custom sky before the sun and moon. */
@Mixin(SkyRenderer.class)
public class SkyRendererMixin {
	@Inject(method = "renderSunMoonAndStars", at = @At("HEAD"))
	private void eclipse$sky(PoseStack pose, float sunAngle, float moonAngle, float starAngle, MoonPhase phase,
			float rainBrightness, float starBrightness, CallbackInfo ci) {
		if (Module.CUSTOM_SKY.enabled) Sky.render(pose, rainBrightness);
	}
}
