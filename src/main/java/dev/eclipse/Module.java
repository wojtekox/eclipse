package dev.eclipse;

/** Every feature of the client. HUD modules also have a position on screen. */
public enum Module {
	// HUD
	WATERMARK(Category.HUD, "Logo", "Znak wodny Eclipse", true, 10000, 4),
	FPS(Category.HUD, "FPS", "Klatki na sekundę", true, 4, 4),
	COORDS(Category.HUD, "Koordynaty", "Pozycja i kierunek", true, 4, 20),
	PING(Category.HUD, "Ping", "Opóźnienie do serwera", true, 4, 36),
	CLOCK(Category.HUD, "Zegar", "Prawdziwa godzina", true, 4, 52),
	ARMOR(Category.HUD, "Zbroja", "Zbroja i wytrzymałość", true, 4, 68),
	KEYSTROKES(Category.HUD, "Keystrokes", "WASD, spacja i przyciski myszy z CPS", true, 10000, 60),
	CPS(Category.HUD, "CPS", "Kliknięcia na sekundę", false, 4, 145),
	SPEED(Category.HUD, "Prędkość", "Bloki na sekundę", false, 4, 161),
	BIOME(Category.HUD, "Biom", "Gdzie jesteś", false, 4, 177),
	NETHER(Category.HUD, "Kalkulator Netheru", "Przelicza koordynaty między wymiarami", false, 4, 193),
	DAY(Category.HUD, "Dzień świata", "Numer dnia i pora", false, 4, 209),
	LIGHT(Category.HUD, "Poziom światła", "Światło w miejscu, gdzie stoisz", false, 4, 225),
	EFFECTS(Category.HUD, "Efekty", "Mikstury z czasem trwania", false, 10000, 150),
	ITEM(Category.HUD, "Przedmiot w ręce", "Ikona i wytrzymałość", false, 90, 68),
	TOTEMS(Category.HUD, "Totemy", "Liczba totemów w ekwipunku", false, 90, 4),
	ARROWS(Category.HUD, "Strzały", "Liczba strzał w ekwipunku", false, 90, 20),
	SERVER(Category.HUD, "Adres serwera", "Wyłącz przed nagrywaniem prywatnych serwerów", false, 90, 36),
	SESSION(Category.HUD, "Czas gry", "Ile trwa ta sesja", false, 90, 52),
	MEMORY(Category.HUD, "Pamięć RAM", "Zużycie pamięci przez grę", false, 90, 100),

	REACH(Category.HUD, "Zasięg", "Odległość ostatniego ciosu", false, 90, 116),
	COMBO(Category.HUD, "Combo", "Ciosy z rzędu bez otrzymania obrażeń", false, 90, 132),

	SPOTIFY(Category.HUD, "Spotify", "Aktualna piosenka (Windows)", true, 4, 250),

	// Visuals
	ZOOM(Category.VISUAL, "Zoom", "Przytrzymaj C", true),
	SMOOTH_ZOOM(Category.VISUAL, "Płynny zoom", "Animacja przybliżania", true),
	FULLBRIGHT(Category.VISUAL, "Fullbright", "Jasno w jaskiniach", false),
	CROSSHAIR(Category.VISUAL, "Własny celownik", "Kolor i kształt w Ustawieniach", false),
	NO_HURTCAM(Category.VISUAL, "Bez trzęsienia", "Kamera nie drga po obrażeniach", false),
	STATIC_FOV(Category.VISUAL, "Stały FOV", "Sprint i efekty nie zmieniają FOV", false),
	NO_BOBBING(Category.VISUAL, "Bez kołysania", "Wyłącza view bobbing", false),

	NICK_LOGO(Category.VISUAL, "Logo przy nicku", "Widoczne tylko u Ciebie (F5 i lista Tab)", true),
	HITBOXES(Category.VISUAL, "Hitboxy", "To samo co F3+B", false),

	MENU(Category.VISUAL, "Menu Eclipse", "Nowe menu główne i tło menu", true),

	CUSTOM_SKY(Category.VISUAL, "Własne niebo", "Styl wybierzesz w Ustawieniach", false),

	// Utility
	SPRINT(Category.UTILITY, "Toggle Sprint", "Automatyczny sprint", false),
	DEATH_COORDS(Category.UTILITY, "Miejsce śmierci", "Wypisuje koordynaty na czacie", true),
	DURABILITY_WARNING(Category.UTILITY, "Alarm wytrzymałości", "Ostrzega, gdy coś zaraz pęknie", true);

	public enum Category {
		HUD("HUD"), VISUAL("Wygląd"), UTILITY("Wygoda"), SETTINGS("Ustawienia");

		public final String label;

		Category(String label) {
			this.label = label;
		}
	}

	public final Category category;
	public final String label;
	public final String description;
	public final boolean hud;
	private final int defaultX;
	private final int defaultY;
	public boolean enabled;
	public int x;
	public int y;

	Module(Category category, String label, String description, boolean enabled, int x, int y) {
		this.category = category;
		this.label = label;
		this.description = description;
		this.hud = category == Category.HUD;
		this.enabled = enabled;
		this.defaultX = this.x = x;
		this.defaultY = this.y = y;
	}

	Module(Category category, String label, String description, boolean enabled) {
		this(category, label, description, enabled, 0, 0);
	}

	public void resetPosition() {
		x = defaultX;
		y = defaultY;
	}
}
