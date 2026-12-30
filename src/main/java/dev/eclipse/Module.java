package dev.eclipse;

/** Every feature of the client. HUD modules also have a position on screen. */
public enum Module {
	FPS("FPS", true, 4, 4),
	COORDS("Koordynaty", true, 4, 18),
	PING("Ping", true, 4, 32),
	CLOCK("Zegar", true, 4, 46),
	ARMOR("Zbroja", true, 4, 60),
	ZOOM("Zoom", false, 0, 0),
	FULLBRIGHT("Fullbright", false, 0, 0),
	SPRINT("Toggle Sprint", false, 0, 0);

	public final String label;
	public final boolean hud;
	public boolean enabled;
	public int x;
	public int y;

	Module(String label, boolean hud, int x, int y) {
		this.label = label;
		this.hud = hud;
		this.x = x;
		this.y = y;
		this.enabled = hud || this.name().equals("ZOOM");
	}
}
