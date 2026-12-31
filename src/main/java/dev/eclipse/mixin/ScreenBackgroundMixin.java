package dev.eclipse.mixin;

import dev.eclipse.Background;
import dev.eclipse.Module;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces the spinning panorama behind all menus outside a world. */
@Mixin(Screen.class)
public class ScreenBackgroundMixin {
	@Shadow
	public int width;
	@Shadow
	public int height;

	@Inject(method = "renderPanorama", at = @At("HEAD"), cancellable = true)
	private void eclipse$background(GuiGraphics graphics, float partialTick, CallbackInfo ci) {
		if (Module.MENU.enabled) {
			Background.render(graphics, width, height);
			ci.cancel();
		}
	}
}
