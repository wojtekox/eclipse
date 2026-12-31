package dev.eclipse;

/** Look and behaviour options, each one a list to cycle through. */
public enum Settings {
	ACCENT("Kolor akcentu", 0, "Fiolet", "Niebieski", "Turkus", "Zielony", "Różowy", "Pomarańcz", "Czerwony"),
	BACKGROUND("Tło HUD", 2, "Brak", "Lekkie", "Średnie", "Mocne"),
	SHADOW("Cień tekstu", 0, "Tak", "Nie"),
	BAR("Kolorowy pasek HUD", 0, "Tak", "Nie"),
	ZOOM("Siła zoomu", 1, "2x", "4x", "6x", "10x"),
	CROSSHAIR("Kształt celownika", 0, "Krzyż", "Kropka", "Krąg");

	private static final int[] COLORS = {
			0xFF9B6BFF, 0xFF4D8DFF, 0xFF2FD6C3, 0xFF4FD675, 0xFFFF6FB5, 0xFFFF9F43, 0xFFFF5C6C
	};
	private static final int[] ALPHAS = {0x00, 0x50, 0x90, 0xD0};
	private static final float[] ZOOMS = {2, 4, 6, 10};

	public final String label;
	public final String[] values;
	public int index;

	Settings(String label, int index, String... values) {
		this.label = label;
		this.index = index;
		this.values = values;
	}

	public String value() {
		return values[index];
	}

	public void next() {
		index = (index + 1) % values.length;
	}

	public static int accent() {
		return COLORS[ACCENT.index];
	}

	public static int hudBackground() {
		return ALPHAS[BACKGROUND.index] << 24 | 0x0E0B18;
	}

	public static float zoomFactor() {
		return ZOOMS[ZOOM.index];
	}
}
