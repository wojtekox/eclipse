package dev.eclipse;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Colours the (neutral) theme textures with the client's accent colour. */
public final class Theme {
	private static final Identifier MARKER = Identifier.fromNamespaceAndPath("eclipse", "theme.marker");
	/** True while the "Wygląd Eclipse" resource pack is enabled. */
	private static boolean active;
	private static int ticks;

	private Theme() {
	}

	public static void tick(Minecraft mc) {
		if (ticks++ % 20 == 0) active = mc.getResourceManager().getResource(MARKER).isPresent();
	}

	public static int tint(Identifier id, int color) {
		if (!active || !id.getNamespace().equals("minecraft")) return color;
		String path = id.getPath();
		boolean themed = path.startsWith("widget/") || path.startsWith("tooltip/") || path.startsWith("hud/hotbar")
				|| path.startsWith("hud/experience_bar") || path.startsWith("container/creative_inventory/")
				|| path.startsWith("textures/gui/container/");
		if (!themed) return color;
		int accent = Settings.accent();
		int r = (color >> 16 & 0xFF) * (accent >> 16 & 0xFF) / 255;
		int g = (color >> 8 & 0xFF) * (accent >> 8 & 0xFF) / 255;
		int b = (color & 0xFF) * (accent & 0xFF) / 255;
		return color & 0xFF000000 | r << 16 | g << 8 | b;
	}

	/** Vanilla's dark grey container labels are unreadable on dark panels. */
	public static int text(int color) {
		return active && color == 0xFF404040 ? 0xFFEDEAF8 : color;
	}
}
