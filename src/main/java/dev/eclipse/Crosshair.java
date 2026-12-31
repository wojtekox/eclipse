package dev.eclipse;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class Crosshair {
	private Crosshair() {
	}

	public static void render(GuiGraphics g) {
		if (!Minecraft.getInstance().options.getCameraType().isFirstPerson()) return;
		int x = g.guiWidth() / 2;
		int y = g.guiHeight() / 2;
		int c = Settings.accent();
		switch (Settings.CROSSHAIR.index) {
			case 0 -> {
				g.fill(x - 5, y, x - 1, y + 1, c);
				g.fill(x + 2, y, x + 6, y + 1, c);
				g.fill(x, y - 5, x + 1, y - 1, c);
				g.fill(x, y + 2, x + 1, y + 6, c);
			}
			case 1 -> g.fill(x - 1, y - 1, x + 1, y + 1, c);
			default -> {
				g.fill(x - 2, y - 4, x + 3, y - 3, c);
				g.fill(x - 2, y + 4, x + 3, y + 5, c);
				g.fill(x - 4, y - 2, x - 3, y + 3, c);
				g.fill(x + 4, y - 2, x + 5, y + 3, c);
				g.fill(x, y, x + 1, y + 1, c);
			}
		}
	}
}
