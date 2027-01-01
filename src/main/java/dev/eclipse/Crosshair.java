package dev.eclipse;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class Crosshair {
	private static final int[] COLORS = {0xFFFFFFFF, 0xFF4FD675, 0xFFFF5C6C, 0xFFFFE066};

	private Crosshair() {
	}

	public static void render(GuiGraphics g) {
		if (!Minecraft.getInstance().options.getCameraType().isFirstPerson()) return;
		int x = g.guiWidth() / 2;
		int y = g.guiHeight() / 2;
		int c = Settings.CROSS_COLOR.index == 0 ? Settings.accent() : COLORS[Settings.CROSS_COLOR.index - 1];
		int len = new int[] {2, 4, 6, 9}[Settings.CROSS_SIZE.index];
		int gap = new int[] {0, 1, 2, 3, 5}[Settings.CROSS_GAP.index];
		int t = Settings.CROSS_THICK.index + 1;
		int half = t / 2;
		switch (Settings.CROSSHAIR.index) {
			case 0 -> {
				g.fill(x - gap - len, y - half, x - gap, y - half + t, c);
				g.fill(x + gap + 1, y - half, x + gap + 1 + len, y - half + t, c);
				g.fill(x - half, y - gap - len, x - half + t, y - gap, c);
				g.fill(x - half, y + gap + 1, x - half + t, y + gap + 1 + len, c);
			}
			case 1 -> g.fill(x - t, y - t, x + t, y + t, c);
			default -> {
				int r = gap + len;
				int side = Math.max(1, r / 2);
				g.fill(x - side, y - r, x + side + 1, y - r + t, c);
				g.fill(x - side, y + r + 1 - t, x + side + 1, y + r + 1, c);
				g.fill(x - r, y - side, x - r + t, y + side + 1, c);
				g.fill(x + r + 1 - t, y - side, x + r + 1, y + side + 1, c);
				g.fill(x, y, x + 1, y + 1, c);
			}
		}
	}
}
