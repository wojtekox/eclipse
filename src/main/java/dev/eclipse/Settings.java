package dev.eclipse;

/** Look and behaviour options, each one a list to cycle through. */
public enum Settings {
	ACCENT("Kolor akcentu", 0, "Fiolet", "Niebieski", "Turkus", "Zielony", "Różowy", "Pomarańcz", "Czerwony", "Własny"),
	BACKGROUND("Tło HUD", 2, "Brak", "Lekkie", "Średnie", "Mocne"),
	SHADOW("Cień tekstu", 0, "Tak", "Nie"),
	BAR("Kolorowy pasek HUD", 0, "Tak", "Nie"),
	ZOOM("Siła zoomu", 1, "2x", "4x", "6x", "10x"),
	CROSSHAIR("Kształt celownika", 0, "Krzyż", "Kropka", "Krąg"),
	SKY("Styl nieba", 1, "Gradient", "Galaktyka", "Zorza", "Zaćmienie"),
	HIT("Kolor trafienia", 0, "Zwykły", "Akcent", "Biały", "Zielony", "Niebieski"),
	MENU_ANIMATION("Animacja otwierania", 0, "Powiększenie", "Wysunięcie", "Brak"),
	ANIMATION_SPEED("Szybkość animacji", 1, "Wolna", "Normalna", "Szybka"),
	CROSS_SIZE("Celownik: długość", 1, "Krótki", "Średni", "Długi", "Ogromny"),
	CROSS_GAP("Celownik: przerwa", 2, "0", "1", "2", "3", "5"),
	CROSS_THICK("Celownik: grubość", 0, "1", "2", "3"),
	CROSS_COLOR("Celownik: kolor", 0, "Akcent", "Biały", "Zielony", "Czerwony", "Żółty"),
	SECONDS("Sekundy na zegarze", 1, "Tak", "Nie"),
	COORDS_LINES("Układ koordynatów", 0, "Jedna linia", "Trzy linie"),
	KEYS_MOUSE("Keystrokes: mysz", 0, "Tak", "Nie"),
	KEYS_SPACE("Keystrokes: spacja", 0, "Tak", "Nie"),
	SPOTIFY_BAR("Postęp utworu", 0, "Pasek i czas", "Sam pasek", "Brak"),
	SPOTIFY_WIDTH("Szerokość Spotify", 1, "Wąski", "Średni", "Szeroki"),
	FIRE("Wysokość ognia", 1, "Trochę niżej", "Nisko", "Bardzo nisko"),
	CAPE_STYLE("Wzór pelerynki", 0, "Zaćmienie", "Galaktyka", "Zorza", "Płomień"),
	PARTICLE_STYLE("Rodzaj cząsteczek", 0, "Gwiazdy", "Aureola", "Skrzydła", "Spirala", "Płatki", "Śnieg", "Serca"),
	SWORD_STYLE("Wzór miecza", 0, "Kolekcja", "Zaćmienie", "Ametyst", "Ogień", "Lód"),
	POSITION_TARGET("Przesuwaj", 0, "Tylko miecz", "Wszystko w ręce");

	/** Used when the accent is set to "Własny". */
	public static int custom = 0xFF9B6BFF;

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

	public void previous() {
		index = (index + values.length - 1) % values.length;
	}

	public static int accent() {
		return ACCENT.index < COLORS.length ? COLORS[ACCENT.index] : custom;
	}

	public static int hudBackground() {
		return ALPHAS[BACKGROUND.index] << 24 | 0x0E0B18;
	}

	/** RGB of the damage flash on entities. */
	public static int hitColor() {
		return switch (HIT.index) {
			case 1 -> accent() & 0xFFFFFF;
			case 2 -> 0xFFFFFF;
			case 3 -> 0x30FF60;
			case 4 -> 0x3080FF;
			default -> 0xFF0000;
		};
	}

	public static float zoomFactor() {
		return ZOOMS[ZOOM.index];
	}
}
