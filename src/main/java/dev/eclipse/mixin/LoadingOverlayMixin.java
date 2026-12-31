package dev.eclipse.mixin;

import dev.eclipse.Draw;
import dev.eclipse.Settings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Covers the red Mojang screen. Only plain shapes: textures are still loading at that point. */
@Mixin(LoadingOverlay.class)
public class LoadingOverlayMixin {
	@Shadow
	private float currentProgress;
	@Shadow
	private long fadeOutStart;

	@Inject(method = "render", at = @At("TAIL"))
	private void eclipse$cover(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		float fade = fadeOutStart > -1 ? (Util.getMillis() - fadeOutStart) / 1000.0F : 0;
		int alpha = (int) (255 * Math.max(0, Math.min(1, 1 - fade)));
		if (alpha < 4) return;
		int accent = Settings.accent() & 0xFFFFFF;
		int x = g.guiWidth() / 2;
		int y = g.guiHeight() / 2;
		g.nextStratum();
		g.fill(0, 0, g.guiWidth(), g.guiHeight(), alpha << 24 | 0x0B0816);
		Draw.round(g, x - 34, y - 60, 68, 68, 34, alpha << 24 | accent);
		Draw.round(g, x - 34, y - 55, 60, 60, 30, alpha << 24 | 0x120C20);
		Draw.round(g, x - 80, y + 30, 160, 6, 3, alpha << 24 | 0x2A2345);
		float done = Math.max(0, Math.min(1, currentProgress));
		if (done > 0.02F) Draw.round(g, x - 80, y + 30, 160 * done, 6, 3, alpha << 24 | accent);
	}
}
