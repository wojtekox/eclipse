package dev.eclipse;

import net.minecraft.client.gui.GuiGraphics;

import java.util.Random;

/** Animated night sky used behind the main menu and other menus. */
public final class Background {
	private static final float[][] STARS = new float[90][4];

	static {
		Random random = new Random(7);
		for (float[] star : STARS) {
			for (int i = 0; i < star.length; i++) star[i] = random.nextFloat();
		}
	}

	private Background() {
	}

	public static void render(GuiGraphics g, int width, int height) {
		int accent = Settings.accent() & 0xFFFFFF;
		double time = System.currentTimeMillis() / 1000.0;
		g.fillGradient(0, 0, width, height, 0xFF07050F, 0xFF140E2A);
		g.fillGradient(0, height / 2, width, height, accent, 0x50000000 | accent);

		for (float[] star : STARS) {
			float x = (float) ((star[0] * width + time * (1 + star[2] * 4)) % width);
			float y = star[1] * height;
			int alpha = (int) (60 + 150 * (0.5 + 0.5 * Math.sin(time * (0.5 + star[3] * 2) + star[2] * 20)));
			float size = 0.5F + star[3];
			g.fill((int) x, (int) y, (int) x + (size > 1 ? 2 : 1), (int) y + (size > 1 ? 2 : 1), alpha << 24 | 0xE8E0FF);
		}
	}
}
