package dev.eclipse.mixin;

import dev.eclipse.EclipseClient;
import dev.eclipse.Module;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void eclipse$zoom(Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<Float> cir) {
		// useFovSetting is false for the first-person hand, which should not zoom.
		if (useFovSetting && Module.ZOOM.enabled && EclipseClient.zoomKey.isDown()) {
			cir.setReturnValue(cir.getReturnValueF() / 4.0F);
		}
	}
}
