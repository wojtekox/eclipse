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
	COMPASS(Category.HUD, "Kompas", "Pasek z kierunkami świata", false, 160, 4),
	ANGLE(Category.HUD, "Kąt patrzenia", "Yaw i pitch", false, 190, 20),
	BLOCK(Category.HUD, "Nazwa bloku", "Na co patrzysz", false, 190, 36),
	HEALTH(Category.HUD, "Życie", "Dokładna liczba punktów życia", false, 190, 52),
	FOOD(Category.HUD, "Sytość", "Głód i ukryta sytość", false, 190, 68),
	XP(Category.HUD, "Doświadczenie", "Poziom i procent", false, 190, 84),
	ELYTRA(Category.HUD, "Elytra", "Wytrzymałość i prędkość lotu", false, 190, 100),
	HELD_COUNT(Category.HUD, "Suma przedmiotów", "Ile masz tego, co trzymasz", false, 190, 116),
	PEARLS(Category.HUD, "Perły Endu", "Liczba pereł", false, 190, 132),
	APPLES(Category.HUD, "Złote jabłka", "Zwykłe i zaklęte", false, 310, 4),
	DATE(Category.HUD, "Data", "Dzisiejsza data", false, 310, 20),
	STOPWATCH(Category.HUD, "Stoper", "Klawisz ustawisz w Sterowaniu", false, 310, 36),
	CHUNK(Category.HUD, "Chunk", "Numer chunka i pozycja w nim", false, 310, 52),
	DEATHS(Category.HUD, "Licznik śmierci", "Śmierci w tej sesji", false, 310, 68),
	ENTITIES(Category.HUD, "Byty w pobliżu", "Ile bytów widzi gra", false, 310, 84),
	WEATHER(Category.HUD, "Pogoda", "Deszcz, burza albo czysto", false, 310, 100),
	MOON(Category.HUD, "Faza księżyca", "Aktualna faza", false, 310, 116),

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
	LOW_FIRE(Category.VISUAL, "Niski ogień", "Ogień nie zasłania ekranu", false),
	CLEAR_WEATHER(Category.VISUAL, "Bez deszczu", "Pogoda zawsze czysta u Ciebie", false),
	HIDE_SCOREBOARD(Category.VISUAL, "Ukryj tablicę", "Chowa scoreboard z boku", false),
	HIDE_BOSSBAR(Category.VISUAL, "Ukryj pasek bossa", "Chowa paski na górze", false),
	HIDE_EFFECTS(Category.VISUAL, "Ukryj ikony efektów", "Chowa ikony w rogu", false),
	HIT_MARKER(Category.VISUAL, "Znacznik trafienia", "Krzyżyk po udanym ciosie", false),
	SCREEN_ANIMATION(Category.VISUAL, "Animacje ekranów", "Płynne otwieranie ekwipunku i skrzyń", true),
	HUD_ANIMATION(Category.VISUAL, "Animacje HUD", "Elementy wyskakują przy włączaniu", true),
	INVENTORY_BUTTON(Category.VISUAL, "Przycisk w ekwipunku", "Otwiera menu Eclipse z ekwipunku", true),

	// Cosmetics, visible only to you
	CAPE(Category.COSMETICS, "Pelerynka", "Widzisz ją tylko Ty (F5)", false),
	PARTICLES(Category.COSMETICS, "Cząsteczki", "Efekty wokół postaci, tylko u Ciebie", false),
	SWORD_SKIN(Category.COSMETICS, "Skin miecza", "Nowy wygląd mieczy, tylko u Ciebie", false),
	ITEM_POSITION(Category.COSMETICS, "Pozycja miecza", "Ustaw miecz w ręce, jak chcesz", false),

	// Utility
	SPRINT(Category.UTILITY, "Toggle Sprint", "Automatyczny sprint", false),
	DEATH_COORDS(Category.UTILITY, "Miejsce śmierci", "Wypisuje koordynaty na czacie", true),
	DURABILITY_WARNING(Category.UTILITY, "Alarm wytrzymałości", "Ostrzega, gdy coś zaraz pęknie", true),
	HEALTH_WARNING(Category.UTILITY, "Alarm życia", "Ostrzega przy 3 sercach", false),
	HUNGER_WARNING(Category.UTILITY, "Alarm głodu", "Przypomina o jedzeniu", false),
	FULL_INVENTORY(Category.UTILITY, "Pełny ekwipunek", "Daje znać, gdy brak miejsca", false),
	BREAK_REMINDER(Category.UTILITY, "Przypomnienie o przerwie", "Co godzinę gry", false);

	public enum Category {
		HUD("HUD"), VISUAL("Wygląd"), COSMETICS("Kosmetyki"), UTILITY("Wygoda"), SETTINGS("Ustawienia");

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
	/** Per element look: indexes into the lists in Style. */
	public int scale = Style.NORMAL_SCALE;
	public int color;
	public int background;
	public int bar;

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
