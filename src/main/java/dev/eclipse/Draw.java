package dev.eclipse;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Smooth shapes and text, drawn at the real screen resolution. */
public final class Draw {
	private static final Identifier LOGO = Identifier.fromNamespaceAndPath("eclipse", "textures/logo.png");
	private static final Identifier LOGO_SMALL = Identifier.fromNamespaceAndPath("eclipse", "textures/logo_small.png");

	private Draw() {
	}

	private static int scale() {
		return Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
	}

	/** Anti-aliased rounded rectangle. */
	public static void round(GuiGraphics g, float x, float y, float w, float h, float radius, int color) {
		int s = scale();
		int left = Math.round(x * s);
		int top = Math.round(y * s);
		int right = Math.round((x + w) * s);
		int bottom = Math.round((y + h) * s);
		int r = Math.min(Math.round(radius * s), Math.min(right - left, bottom - top) / 2);
		int alpha = color >>> 24;

		g.pose().pushMatrix();
		g.pose().scale(1.0F / s, 1.0F / s);
		g.fill(left, top + r, right, bottom - r, color);
		for (int row = 0; row < r; row++) {
			double dy = r - row - 0.5;
			double inset = r - Math.sqrt(r * r - dy * dy);
			int full = (int) Math.ceil(inset);
			int soft = (int) (alpha * (full - inset)) << 24 | color & 0xFFFFFF;
			for (int line : new int[] {top + row, bottom - row - 1}) {
				g.fill(left + full, line, right - full, line + 1, color);
				if (full > 0) {
					g.fill(left + full - 1, line, left + full, line + 1, soft);
					g.fill(right - full, line, right - full + 1, line + 1, soft);
				}
			}
		}
		g.pose().popMatrix();
	}

	/** Text in the Eclipse font, sharp at every GUI scale. */
	public static Component ui(String text) {
		Identifier id = Identifier.fromNamespaceAndPath("eclipse", "ui" + Math.min(6, scale()));
		return Component.literal(text).withStyle(Style.EMPTY.withFont(new FontDescription.Resource(id)));
	}

	public static int width(String text) {
		return Minecraft.getInstance().font.width(ui(text));
	}

	public static void text(GuiGraphics g, String text, int x, int y, int color) {
		g.drawString(Minecraft.getInstance().font, ui(text), x, y, color, Settings.SHADOW.index == 0);
	}

	public static void centered(GuiGraphics g, String text, int x, int y, int color) {
		text(g, text, x - width(text) / 2, y, color);
	}

	/** Shortens text with an ellipsis so that it fits. */
	public static String fit(String text, int max) {
		if (width(text) <= max) return text;
		while (!text.isEmpty() && width(text + "…") > max) text = text.substring(0, text.length() - 1);
		return text + "…";
	}

	public static void logo(GuiGraphics g, int x, int y, int size) {
		boolean small = size < 24;
		int texture = small ? 64 : 128;
		g.blit(RenderPipelines.GUI_TEXTURED, small ? LOGO_SMALL : LOGO, x, y, 0, 0, size, size,
				texture, texture, texture, texture);
	}

	/** The logo as a character, for placing next to a nickname. */
	public static Component badge() {
		Identifier id = Identifier.fromNamespaceAndPath("eclipse", "icons");
		return Component.literal("\ue001").withStyle(Style.EMPTY.withFont(new FontDescription.Resource(id)).withColor(0xFFFFFF));
	}

	public static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
