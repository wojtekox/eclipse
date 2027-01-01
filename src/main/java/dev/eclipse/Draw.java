package dev.eclipse;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/** Smooth shapes and text, drawn at the real screen resolution. */
public final class Draw {
	private static final Identifier LOGO = Identifier.fromNamespaceAndPath("eclipse", "textures/logo.png");
	private static final Identifier LOGO_SMALL = Identifier.fromNamespaceAndPath("eclipse", "textures/logo_small.png");

	private static final Identifier CIRCLE = Identifier.fromNamespaceAndPath("eclipse", "textures/circle.png");
	private static final Identifier ICONS = Identifier.fromNamespaceAndPath("eclipse", "textures/icons.png");
	private static final Map<String, Component> TEXTS = new HashMap<>();
	private static final Map<String, Integer> WIDTHS = new HashMap<>();
	private static final Map<String, String> FITS = new HashMap<>();

	private Draw() {
	}

	private static int scale() {
		return Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
	}

	/** Anti-aliased rounded rectangle: three fills and four corners cut from one circle texture. */
	public static void round(GuiGraphics g, float x, float y, float w, float h, float radius, int color) {
		int s = scale();
		int left = Math.round(x * s);
		int top = Math.round(y * s);
		int right = Math.round((x + w) * s);
		int bottom = Math.round((y + h) * s);
		int r = Math.min(Math.round(radius * s), Math.min(right - left, bottom - top) / 2);

		g.pose().pushMatrix();
		g.pose().scale(1.0F / s, 1.0F / s);
		if (r <= 0) {
			g.fill(left, top, right, bottom, color);
		} else {
			g.fill(left, top + r, right, bottom - r, color);
			g.fill(left + r, top, right - r, top + r, color);
			g.fill(left + r, bottom - r, right - r, bottom, color);
			corner(g, left, top, 0, 0, r, color);
			corner(g, right - r, top, 32, 0, r, color);
			corner(g, left, bottom - r, 0, 32, r, color);
			corner(g, right - r, bottom - r, 32, 32, r, color);
		}
		g.pose().popMatrix();
	}

	private static void corner(GuiGraphics g, int x, int y, int u, int v, int size, int color) {
		g.blit(RenderPipelines.GUI_TEXTURED, CIRCLE, x, y, u, v, size, size, 32, 32, 64, 64, color);
	}

	/** One icon from the atlas; positions may be fractional for smooth movement. */
	public static void icon(GuiGraphics g, Module module, float x, float y, float size, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(size / 64.0F, size / 64.0F);
		int index = module.ordinal();
		g.blit(RenderPipelines.GUI_TEXTURED, ICONS, 0, 0, index % 8 * 64, index / 8 * 64, 64, 64, 64, 64, 512, 1024, color);
		g.pose().popMatrix();
	}

	/** Text in the Eclipse font, sharp at every GUI scale. Cached, as it is needed every frame. */
	public static Component ui(String text) {
		int font = Math.min(6, scale());
		if (TEXTS.size() > 800) TEXTS.clear();
		return TEXTS.computeIfAbsent(font + text, key -> Component.literal(text).withStyle(Style.EMPTY.withFont(
				new FontDescription.Resource(Identifier.fromNamespaceAndPath("eclipse", "ui" + font)))));
	}

	public static int width(String text) {
		if (WIDTHS.size() > 800) WIDTHS.clear();
		return WIDTHS.computeIfAbsent(scale() + text, key -> Minecraft.getInstance().font.width(ui(text)));
	}

	public static void text(GuiGraphics g, String text, int x, int y, int color) {
		g.drawString(Minecraft.getInstance().font, ui(text), x, y, color, Settings.SHADOW.index == 0);
	}

	public static void centered(GuiGraphics g, String text, int x, int y, int color) {
		text(g, text, x - width(text) / 2, y, color);
	}

	/** Shortens text with an ellipsis so that it fits. */
	public static String fit(String text, int max) {
		if (FITS.size() > 800) FITS.clear();
		return FITS.computeIfAbsent(scale() + ":" + max + ":" + text, key -> {
			if (width(text) <= max) return text;
			String cut = text;
			while (!cut.isEmpty() && width(cut + "…") > max) cut = cut.substring(0, cut.length() - 1);
			return cut + "…";
		});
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
