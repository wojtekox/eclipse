package dev.eclipse.mixin;

import dev.eclipse.Anim;
import dev.eclipse.Module;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Opening animation for the inventory, chests and other containers. */
@Mixin(Screen.class)
public class ScreenAnimationMixin {
	@Unique
	private long eclipse$born;
	@Unique
	private boolean eclipse$pushed;

	@Inject(method = "renderWithTooltipAndSubtitles", at = @At("HEAD"))
	private void eclipse$start(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		eclipse$pushed = Module.SCREEN_ANIMATION.enabled && (Object) this instanceof AbstractContainerScreen<?>;
		if (!eclipse$pushed) return;
		if (eclipse$born == 0) eclipse$born = System.currentTimeMillis();
		Screen screen = (Screen) (Object) this;
		Anim.push(g, screen.width, screen.height, eclipse$born);
	}

	@Inject(method = "renderWithTooltipAndSubtitles", at = @At("RETURN"))
	private void eclipse$end(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		if (eclipse$pushed) Anim.pop(g);
		eclipse$pushed = false;
	}

	// The dimming behind the window stays still, otherwise its edges would show.
	@Inject(method = "renderTransparentBackground", at = @At("HEAD"))
	private void eclipse$stillStart(GuiGraphics g, CallbackInfo ci) {
		if (!eclipse$pushed) return;
		g.pose().pushMatrix();
		g.pose().identity();
	}

	@Inject(method = "renderTransparentBackground", at = @At("RETURN"))
	private void eclipse$stillEnd(GuiGraphics g, CallbackInfo ci) {
		if (eclipse$pushed) g.pose().popMatrix();
	}
}
