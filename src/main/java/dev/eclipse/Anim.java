package dev.eclipse;

import net.minecraft.client.gui.GuiGraphics;

/** Opening animations. Every push() must be followed by pop() in the same frame. */
public final class Anim {
	private static final float[] MILLIS = {450, 260, 140};

	private Anim() {
	}

	/** 0 when just opened, 1 when finished, slowing down towards the end. */
	public static float progress(long since) {
		if (Settings.MENU_ANIMATION.index == 2) return 1;
		float t = Math.min(1, (System.currentTimeMillis() - since) / MILLIS[Settings.ANIMATION_SPEED.index]);
		float left = 1 - t;
		return 1 - left * left * left;
	}

	public static void push(GuiGraphics g, int width, int height, long since) {
		float t = progress(since);
		g.pose().pushMatrix();
		if (t >= 1) return;
		if (Settings.MENU_ANIMATION.index == 0) {
			float scale = 0.82F + 0.18F * t;
			g.pose().translate(width / 2.0F * (1 - scale), height / 2.0F * (1 - scale));
			g.pose().scale(scale, scale);
		} else {
			g.pose().translate(0, (1 - t) * height * 0.25F);
		}
	}

	public static void pop(GuiGraphics g) {
		g.pose().popMatrix();
	}
}
