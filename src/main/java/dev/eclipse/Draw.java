package dev.eclipse;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Small drawing helpers shared by the menu and the HUD. */
public final class Draw {
	private static final Identifier LOGO = Identifier.fromNamespaceAndPath("eclipse", "textures/logo.png");

	private Draw() {
	}

	/** Filled rectangle with rounded corners. */
	public static void round(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
		int r = Math.min(radius, Math.min(w, h) / 2);
		g.fill(x, y + r, x + w, y + h - r, color);
		for (int row = 0; row < r; row++) {
			double dy = r - row - 0.5;
			int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
			g.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
			g.fill(x + inset, y + h - row - 1, x + w - inset, y + h - row, color);
		}
	}

	public static void logo(GuiGraphics g, int x, int y, int size) {
		g.blit(RenderPipelines.GUI_TEXTURED, LOGO, x, y, 0, 0, size, size, 64, 64, 64, 64);
	}

	public static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
