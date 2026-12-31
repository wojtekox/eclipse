package dev.eclipse.mixin;

import dev.eclipse.EclipseClient;
import dev.eclipse.Module;
import dev.eclipse.Settings;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Unique
	private float eclipse$zoom = 1.0F;
	@Unique
	private long eclipse$lastFrame;

	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void eclipse$applyZoom(Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<Float> cir) {
		// useFovSetting is false for the first-person hand, which should not zoom.
		if (!useFovSetting) return;
		float target = Module.ZOOM.enabled && EclipseClient.zoomKey.isDown() ? Settings.zoomFactor() : 1.0F;
		long now = System.nanoTime();
		float seconds = Math.min(0.1F, (now - eclipse$lastFrame) / 1.0e9F);
		eclipse$lastFrame = now;
		if (Module.SMOOTH_ZOOM.enabled) {
			eclipse$zoom += (target - eclipse$zoom) * Math.min(1.0F, seconds * 14.0F);
		} else {
			eclipse$zoom = target;
		}
		cir.setReturnValue(cir.getReturnValueF() / eclipse$zoom);
	}
}
