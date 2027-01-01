package dev.eclipse;

/** Choices for customising a single HUD element. */
public final class Style {
	public static final int NORMAL_SCALE = 1;
	public static final float[] SCALES = {0.75F, 1.0F, 1.25F, 1.5F, 2.0F};
	public static final String[] SCALE_NAMES = {"75%", "100%", "125%", "150%", "200%"};
	public static final String[] COLOR_NAMES = {"Biały", "Akcent", "Żółty", "Zielony", "Błękitny", "Różowy", "Czerwony"};
	public static final String[] BACKGROUND_NAMES = {"Jak wszędzie", "Brak", "Lekkie", "Średnie", "Mocne"};
	public static final String[] BAR_NAMES = {"Jak wszędzie", "Tak", "Nie"};
	private static final int[] COLORS = {0xFFF4F1FF, 0, 0xFFFFE066, 0xFF6CF08C, 0xFF6FD6FF, 0xFFFF8CC6, 0xFFFF6B7A};
	private static final int[] ALPHAS = {0x00, 0x50, 0x90, 0xD0};

	private Style() {
	}

	public static float scale(Module m) {
		return SCALES[m.scale];
	}

	public static int text(Module m) {
		return m.color == 1 ? Settings.accent() : COLORS[m.color];
	}

	public static int background(Module m) {
		return m.background == 0 ? Settings.hudBackground() : ALPHAS[m.background - 1] << 24 | 0x0E0B18;
	}

	public static boolean bar(Module m) {
		return m.bar == 0 ? Settings.BAR.index == 0 : m.bar == 1;
	}
}
