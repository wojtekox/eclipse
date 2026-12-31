package dev.eclipse.mixin;

import dev.eclipse.Settings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Dark violet rows on the Tab list instead of grey ones. */
@Mixin(PlayerTabOverlay.class)
public class TabOverlayMixin {
	@Redirect(method = "render", require = 0,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"))
	private void eclipse$tint(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
		// Bright fills are the semi-transparent player rows, dark ones the panel behind them.
		boolean row = (color & 0xFF) > 0x80;
		g.fill(x1, y1, x2, y2, row ? 0x38000000 | Settings.accent() & 0xFFFFFF : 0xC0100D1C);
	}
}
