package dev.eclipse;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Right Shift menu: sidebar, search and a grid of module cards. */
public class MenuScreen extends Screen {
	private static final int SIDEBAR = 100;
	private static final int HEADER = 40;
	private static final int CARD = 38;
	private static final int GAP = 5;
	private static final int MUTED = 0xFF9C95B5;
	private static final int TEXT = 0xFFF4F1FF;

	private static Module.Category category = Module.Category.HUD;
	private final float[] switches = new float[Module.values().length];
	private long opened = System.currentTimeMillis();
	private String search = "";
	private double scroll;
	private int px, py, pw, ph;

	public MenuScreen() {
		super(Component.literal("Eclipse"));
		for (Module m : Module.values()) switches[m.ordinal()] = m.enabled ? 1 : 0;
	}

	@Override
	protected void init() {
		pw = Math.min(500, width - 16);
		ph = Math.min(300, height - 16);
		px = (width - pw) / 2;
		py = (height - ph) / 2;
		EditBox box = new EditBox(font, px + pw - 138, py + 11, 126, 18, Component.literal("Szukaj"));
		box.setHint(Component.literal("Szukaj…"));
		box.setValue(search);
		box.setResponder(value -> {
			search = value;
			scroll = 0;
		});
		addRenderableWidget(box);
	}

	private boolean settingsView() {
		return search.isBlank() && category == Module.Category.SETTINGS;
	}

	private List<Module> modules() {
		List<Module> out = new ArrayList<>();
		String wanted = search.toLowerCase(Locale.ROOT).trim();
		for (Module m : Module.values()) {
			boolean match = wanted.isEmpty() ? m.category == category
					: (m.label + " " + m.description).toLowerCase(Locale.ROOT).contains(wanted);
			if (match) out.add(m);
		}
		return out;
	}

	// ---- layout of the content area

	private int areaX() {
		return px + SIDEBAR + 6;
	}

	private int areaY() {
		return py + HEADER + 4;
	}

	private int areaW() {
		return pw - SIDEBAR - 16;
	}

	private int areaH() {
		return ph - HEADER - 12;
	}

	private int columns() {
		return settingsView() || areaW() < 280 ? 1 : 2;
	}

	private int count() {
		return settingsView() ? Settings.values().length + 1 : modules().size();
	}

	private int cardW() {
		return (areaW() - GAP * (columns() - 1)) / columns();
	}

	private int cardX(int i) {
		return areaX() + (i % columns()) * (cardW() + GAP);
	}

	private int cardY(int i) {
		return areaY() + (i / columns()) * (CARD + GAP) - (int) scroll;
	}

	private int maxScroll() {
		int rows = (count() + columns() - 1) / columns();
		return Math.max(0, rows * (CARD + GAP) - GAP - areaH());
	}

	private int tabY(int i) {
		return py + HEADER + 6 + i * 24;
	}

	// ---- drawing

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		int accent = Settings.accent() & 0xFFFFFF;
		g.fill(0, 0, width, height, 0x90050310);
		Draw.round(g, px - 3, py - 3, pw + 6, ph + 6, 17, 0x28000000 | accent);
		Draw.round(g, px - 1, py - 1, pw + 2, ph + 2, 15, 0x90000000 | accent);
		Draw.round(g, px, py, pw, ph, 14, 0xFC0E0B19);
		Draw.round(g, px + 5, py + HEADER, SIDEBAR - 8, ph - HEADER - 5, 10, 0xFF16122A);
		g.fillGradient(px + 14, py + HEADER - 3, px + pw / 2, py + HEADER - 2, 0x70000000 | accent, 0x70000000 | accent);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.render(g, mouseX, mouseY, partialTick);
		int accent = Settings.accent();

		Draw.logo(g, px + 10, py + 6, 28);
		Draw.text(g, "ECLIPSE", px + 44, py + 11, TEXT);
		String version = FabricLoader.getInstance().getModContainer("eclipse")
				.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
		long enabled = java.util.Arrays.stream(Module.values()).filter(m -> m.enabled).count();
		Draw.text(g, "v" + version + "  ·  włączone: " + enabled, px + 44, py + 23, MUTED);

		int i = 0;
		for (Module.Category c : Module.Category.values()) {
			boolean active = c == category && search.isBlank();
			boolean hover = Draw.inside(mouseX, mouseY, px + 10, tabY(i), SIDEBAR - 18, 21);
			if (active || hover) Draw.round(g, px + 10, tabY(i), SIDEBAR - 18, 21, 8, active ? accent : 0xFF262040);
			Draw.round(g, px + 16, tabY(i) + 8, 5, 5, 2.5F, active ? 0xFFFFFFFF : accent);
			Draw.text(g, c.label, px + 26, tabY(i) + 6, active || hover ? 0xFFFFFFFF : MUTED);
			i++;
		}
		sideButton(g, mouseX, mouseY, py + ph - 56, "Modrinth");
		sideButton(g, mouseX, mouseY, py + ph - 31, "Edytuj HUD");

		g.enableScissor(areaX(), areaY(), areaX() + areaW(), areaY() + areaH());
		boolean inArea = Draw.inside(mouseX, mouseY, areaX(), areaY(), areaW(), areaH());
		List<Module> shown = modules();
		float time = (System.currentTimeMillis() - opened) / 220F;
		for (int n = 0; n < count(); n++) {
			int y = cardY(n);
			if (y + CARD < areaY() || y > areaY() + areaH()) continue;
			float t = Math.max(0, Math.min(1, time - n * 0.04F));
			int x = cardX(n) + (int) (18 * Math.pow(1 - t, 3));
			boolean hover = inArea && Draw.inside(mouseX, mouseY, cardX(n), y, cardW(), CARD);
			if (settingsView()) settingCard(g, n, x, y, hover);
			else moduleCard(g, shown.get(n), x, y, hover);
		}
		g.disableScissor();
		if (count() == 0) Draw.centered(g, "Nic nie znaleziono", areaX() + areaW() / 2, areaY() + 20, MUTED);

		if (maxScroll() > 0) {
			int bar = Math.max(18, areaH() * areaH() / (areaH() + maxScroll()));
			int barY = areaY() + (int) ((areaH() - bar) * scroll / maxScroll());
			Draw.round(g, px + pw - 7, barY, 3, bar, 1.5F, accent);
		}
	}

	private void sideButton(GuiGraphics g, int mouseX, int mouseY, int y, String label) {
		boolean hover = Draw.inside(mouseX, mouseY, px + 10, y, SIDEBAR - 18, 21);
		Draw.round(g, px + 10, y, SIDEBAR - 18, 21, 8, hover ? Settings.accent() : 0xFF262040);
		Draw.centered(g, label, px + 10 + (SIDEBAR - 18) / 2, y + 6, TEXT);
	}

	private void frame(GuiGraphics g, int x, int y, boolean hover, boolean on) {
		int accent = Settings.accent() & 0xFFFFFF;
		Draw.round(g, x, y, cardW(), CARD, 10, on ? 0xB0000000 | accent : hover ? 0xFF3A3360 : 0xFF221D38);
		Draw.round(g, x + 1, y + 1, cardW() - 2, CARD - 2, 9, hover ? 0xFF221C3C : 0xFF17132A);
		if (on) Draw.round(g, x + 1, y + 1, cardW() - 2, CARD - 2, 9, 0x18000000 | accent);
	}

	private void moduleCard(GuiGraphics g, Module m, int x, int y, boolean hover) {
		frame(g, x, y, hover, m.enabled);
		int accent = Settings.accent() & 0xFFFFFF;
		Draw.round(g, x + 6, y + 7, 24, 24, 8, m.enabled ? 0x50000000 | accent : 0xFF2A2446);
		// Item models only exist once a world is loaded.
		if (minecraft.level != null) g.renderItem(new ItemStack(icon(m)), x + 10, y + 11);
		else Draw.centered(g, m.label.substring(0, 1), x + 18, y + 15, TEXT);

		int textW = cardW() - 68;
		Draw.text(g, Draw.fit(m.label, textW), x + 36, y + 9, TEXT);
		Draw.text(g, Draw.fit(m.description, textW), x + 36, y + 21, MUTED);

		float target = m.enabled ? 1 : 0;
		float value = switches[m.ordinal()] += (target - switches[m.ordinal()]) * 0.3F;
		Draw.round(g, x + cardW() - 29, y + 13, 22, 12, 6, m.enabled ? Settings.accent() : 0xFF3A3452);
		Draw.round(g, x + cardW() - 27 + 10 * value, y + 15, 8, 8, 4, 0xFFFFFFFF);
	}

	private void settingCard(GuiGraphics g, int n, int x, int y, boolean hover) {
		frame(g, x, y, hover, false);
		if (n == Settings.values().length) {
			Draw.text(g, "Profile i własny kolor", x + 12, y + 15, TEXT);
			Draw.text(g, ">", x + cardW() - 16, y + 15, Settings.accent());
			return;
		}
		Settings s = Settings.values()[n];
		Draw.text(g, s.label, x + 12, y + 15, TEXT);
		String value = "‹  " + s.value() + "  ›";
		int w = Draw.width(value) + 16;
		Draw.round(g, x + cardW() - w - 8, y + 9, w, 20, 10, 0xFF2A2446);
		Draw.text(g, value, x + cardW() - w, y + 15, Settings.accent());
		if (s == Settings.ACCENT) Draw.round(g, x + cardW() - w - 26, y + 13, 12, 12, 6, Settings.accent());
	}

	private static Item icon(Module m) {
		return switch (m) {
			case WATERMARK -> Items.ENDER_EYE;
			case SPOTIFY -> Items.JUKEBOX;
			case CUSTOM_SKY -> Items.NETHER_STAR;
			case FPS -> Items.REDSTONE;
			case COORDS -> Items.COMPASS;
			case PING -> Items.ENDER_PEARL;
			case CLOCK, SESSION -> Items.CLOCK;
			case ARMOR -> Items.DIAMOND_CHESTPLATE;
			case KEYSTROKES -> Items.LEVER;
			case CPS -> Items.STONE_BUTTON;
			case SPEED, SPRINT -> Items.FEATHER;
			case BIOME -> Items.OAK_SAPLING;
			case NETHER -> Items.NETHERRACK;
			case DAY -> Items.SUNFLOWER;
			case LIGHT, FULLBRIGHT -> Items.TORCH;
			case EFFECTS -> Items.POTION;
			case ITEM -> Items.IRON_PICKAXE;
			case TOTEMS -> Items.TOTEM_OF_UNDYING;
			case ARROWS, CROSSHAIR -> Items.ARROW;
			case SERVER -> Items.OAK_SIGN;
			case MEMORY -> Items.COMPARATOR;
			case REACH -> Items.FISHING_ROD;
			case COMBO -> Items.DIAMOND_SWORD;
			case ZOOM, SMOOTH_ZOOM -> Items.SPYGLASS;
			case NO_HURTCAM -> Items.SHIELD;
			case STATIC_FOV -> Items.GLASS_PANE;
			case NO_BOBBING -> Items.LEATHER_BOOTS;
			case NICK_LOGO -> Items.NAME_TAG;
			case HITBOXES -> Items.GLASS;
			case MENU -> Items.PAINTING;
			case DEATH_COORDS -> Items.SKELETON_SKULL;
			case DURABILITY_WARNING -> Items.ANVIL;
		};
	}

	// ---- input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) return true;
		if (event.button() != 0) return false;
		double mx = event.x();
		double my = event.y();

		int i = 0;
		for (Module.Category c : Module.Category.values()) {
			if (Draw.inside(mx, my, px + 10, tabY(i++), SIDEBAR - 18, 21)) {
				category = c;
				search = "";
				scroll = 0;
				opened = System.currentTimeMillis();
				rebuildWidgets();
				return true;
			}
		}
		if (Draw.inside(mx, my, px + 10, py + ph - 56, SIDEBAR - 18, 21)) {
			minecraft.setScreen(new ModrinthScreen(this));
			return true;
		}
		if (Draw.inside(mx, my, px + 10, py + ph - 31, SIDEBAR - 18, 21)) {
			minecraft.setScreen(new HudEditorScreen());
			return true;
		}
		if (!Draw.inside(mx, my, areaX(), areaY(), areaW(), areaH())) return false;
		for (int n = 0; n < count(); n++) {
			if (!Draw.inside(mx, my, cardX(n), cardY(n), cardW(), CARD)) continue;
			if (!settingsView()) {
				Module m = modules().get(n);
				m.enabled = !m.enabled;
			} else if (n < Settings.values().length) {
				Settings.values()[n].next();
			} else {
				minecraft.setScreen(new ProfilesScreen(this));
			}
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		scroll = Math.max(0, Math.min(scroll - scrollY * 22, maxScroll()));
		return true;
	}

	@Override
	public void removed() {
		Config.save();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
