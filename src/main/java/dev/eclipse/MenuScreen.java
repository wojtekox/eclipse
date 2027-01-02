package dev.eclipse;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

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
	private final long born = System.currentTimeMillis();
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
		Anim.push(g, width, height, born);
		Draw.round(g, px - 3, py - 3, pw + 6, ph + 6, 17, 0x28000000 | accent);
		Draw.round(g, px - 1, py - 1, pw + 2, ph + 2, 15, 0x90000000 | accent);
		Draw.round(g, px, py, pw, ph, 14, 0xFC0E0B19);
		Draw.round(g, px + 5, py + HEADER, SIDEBAR - 8, ph - HEADER - 5, 10, 0xFF16122A);
		g.fillGradient(px + 14, py + HEADER - 3, px + pw / 2, py + HEADER - 2, 0x70000000 | accent, 0x70000000 | accent);
		Anim.pop(g);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		Anim.push(g, width, height, born);
		content(g, mouseX, mouseY, partialTick);
		Anim.pop(g);
	}

	private void content(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.render(g, mouseX, mouseY, partialTick);
		int accent = Settings.accent();

		Draw.logo(g, px + 10, py + 6, 28);
		Draw.text(g, "ECLIPSE", px + 44, py + 11, TEXT);
		String version = FabricLoader.getInstance().getModContainer("eclipse")
				.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
		long enabled = java.util.Arrays.stream(Module.values()).filter(m -> m.enabled).count();
		Draw.text(g, "v" + version + "  ·  włączone: " + enabled + "  ·  PPM: dostosuj", px + 44, py + 23, MUTED);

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

		if (!settingsView() && category != Module.Category.COSMETICS) viewButton(g, mouseX, mouseY);
		if (sphereView()) {
			drawSphere(g, mouseX, mouseY);
			if (count() == 0) Draw.centered(g, "Nic nie znaleziono", areaX() + areaW() / 2, areaY() + 20, MUTED);
			return;
		}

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
		Draw.icon(g, m, x + 10, y + 11, 16, m.enabled ? 0xFFFFFFFF : 0xFFB9B2D4);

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

	// ---- the sphere

	private static boolean sphere = true;
	private static float yaw = 0.4F;
	private static float pitch = -0.25F;
	private float spin;
	private float tilt;
	private boolean dragging;
	private double dragged;
	private long lastFrame = System.nanoTime();
	private Module focused;

	private boolean sphereView() {
		return sphere && !settingsView() && !(search.isBlank() && category == Module.Category.COSMETICS);
	}

	private record Node(Module module, float x, float y, float depth) {
	}

	private float centreX() {
		return areaX() + areaW() / 2.0F;
	}

	private float centreY() {
		return areaY() + (areaH() - 38) / 2.0F;
	}

	private float radius() {
		return Math.max(40, Math.min(areaW() - 50, areaH() - 70) / 2.0F);
	}

	/** Rotates and projects a point of the unit sphere; depth is 1 at the front and -1 at the back. */
	private Node project(Module m, double x, double y, double z) {
		double x1 = x * Math.cos(yaw) + z * Math.sin(yaw);
		double z1 = z * Math.cos(yaw) - x * Math.sin(yaw);
		double y1 = y * Math.cos(pitch) - z1 * Math.sin(pitch);
		double z2 = z1 * Math.cos(pitch) + y * Math.sin(pitch);
		// The sphere bursts out from its centre when the menu opens.
		double perspective = 2.8 / (3.8 - z2) * Anim.progress(born);
		return new Node(m, (float) (centreX() + x1 * radius() * perspective * 1.15),
				(float) (centreY() + y1 * radius() * perspective * 1.15), (float) z2);
	}

	/** Modules spread evenly with a golden spiral, sorted back to front. */
	private List<Node> nodes() {
		List<Module> shown = modules();
		List<Node> out = new ArrayList<>();
		int n = shown.size();
		for (int i = 0; i < n; i++) {
			double y = n == 1 ? 0 : (1 - 2 * (i + 0.5) / n) * 0.92;
			double ring = Math.sqrt(1 - y * y);
			double angle = i * 2.399963;
			out.add(project(shown.get(i), Math.cos(angle) * ring, y, Math.sin(angle) * ring));
		}
		out.sort((a, b) -> Float.compare(a.depth(), b.depth()));
		return out;
	}

	private static float chip(Node node) {
		return 16 + 16 * (node.depth() + 1) / 2;
	}

	private Module nodeAt(double mx, double my) {
		List<Node> nodes = nodes();
		for (int i = nodes.size() - 1; i >= 0; i--) {
			Node node = nodes.get(i);
			if (node.depth() < -0.25F) break;
			if (Math.hypot(mx - node.x(), my - node.y()) <= chip(node) / 2 + 1) return node.module();
		}
		return null;
	}

	private void drawSphere(GuiGraphics g, int mouseX, int mouseY) {
		long now = System.nanoTime();
		float seconds = Math.min(0.05F, (now - lastFrame) / 1.0e9F);
		lastFrame = now;
		Module hovered = dragging ? null : nodeAt(mouseX, mouseY);
		if (!dragging) {
			// Momentum after a throw, then a slow spin; it stops while you aim at an icon.
			yaw += spin * seconds;
			pitch += tilt * seconds;
			float decay = (float) Math.exp(-2.5 * seconds);
			spin *= decay;
			tilt *= decay;
			if (hovered == null) yaw += (0.18F + 5 * (1 - Anim.progress(born))) * seconds;
			else {
				spin = 0;
				tilt = 0;
			}
		}
		pitch = Math.max(-1.3F, Math.min(1.3F, pitch));

		int accent = Settings.accent() & 0xFFFFFF;
		float r = radius();
		Draw.round(g, centreX() - r * 0.85F, centreY() - r * 0.85F, r * 1.7F, r * 1.7F, r * 0.85F, 0x14000000 | accent);
		// wireframe: three great circles made of dots
		for (int i = 0; i < 48; i++) {
			double a = i * Math.PI / 24;
			wire(g, project(null, Math.cos(a), 0, Math.sin(a)), accent);
			wire(g, project(null, Math.cos(a), Math.sin(a), 0), accent);
			wire(g, project(null, 0, Math.sin(a), Math.cos(a)), accent);
		}

		List<Node> nodes = nodes();
		for (Node node : nodes) {
			Module m = node.module();
			float front = (node.depth() + 1) / 2;
			float size = chip(node) * (nodes.size() > 24 ? 0.8F : 1) * (m == hovered ? 1.25F : 1);
			int alpha = (int) (70 + 185 * front);
			float x = node.x() - size / 2;
			float y = node.y() - size / 2;
			if (m == hovered) Draw.round(g, x - 3, y - 3, size + 6, size + 6, size / 2 + 3, 0x70000000 | accent);
			Draw.round(g, x, y, size, size, size / 2, alpha << 24 | (m.enabled ? accent : 0x2A2446));
			Draw.icon(g, m, x + size * 0.2F, y + size * 0.2F, size * 0.6F, alpha << 24 | (m.enabled ? 0xFFFFFF : 0xB9B2D4));
		}

		// Info card for the icon under the mouse, or else the one nearest to you.
		focused = hovered != null ? hovered : nodes.isEmpty() ? null : nodes.get(nodes.size() - 1).module();
		if (focused == null) return;
		int y = areaY() + areaH() - 34;
		Draw.round(g, areaX(), y, areaW(), 34, 10, 0xFF17132A);
		Draw.icon(g, focused, areaX() + 10, y + 7, 20, Settings.accent());
		Draw.text(g, Draw.fit(focused.label, areaW() - 100), areaX() + 38, y + 7, TEXT);
		Draw.text(g, Draw.fit(focused.description, areaW() - 100), areaX() + 38, y + 19, MUTED);
		String state = focused.enabled ? "WŁĄCZONE" : "WYŁĄCZONE";
		Draw.text(g, state, areaX() + areaW() - Draw.width(state) - 12, y + 13,
				focused.enabled ? Settings.accent() : MUTED);
	}

	private void wire(GuiGraphics g, Node point, int accent) {
		int alpha = (int) (25 + 60 * (point.depth() + 1) / 2);
		int x = Math.round(point.x());
		int y = Math.round(point.y());
		g.fill(x, y, x + 1, y + 1, alpha << 24 | accent);
	}

	private void viewButton(GuiGraphics g, int mouseX, int mouseY) {
		boolean hover = Draw.inside(mouseX, mouseY, px + pw - 196, py + 11, 52, 18);
		Draw.round(g, px + pw - 196, py + 11, 52, 18, 8, hover ? Settings.accent() : 0xFF262040);
		Draw.centered(g, sphere ? "Lista" : "Kula 3D", px + pw - 170, py + 16, TEXT);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (!dragging) return super.mouseDragged(event, deltaX, deltaY);
		yaw += (float) deltaX * 0.012F;
		pitch -= (float) deltaY * 0.012F;
		spin = (float) deltaX * 0.5F;
		tilt = (float) -deltaY * 0.5F;
		dragged += Math.abs(deltaX) + Math.abs(deltaY);
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (!dragging) return super.mouseReleased(event);
		if (event.button() == 1) {
			dragging = false;
			return true;
		}
		dragging = false;
		// A click without a drag toggles the icon under the mouse.
		if (dragged < 4) {
			Module m = nodeAt(event.x(), event.y());
			if (m != null) activate(m);
		}
		return true;
	}

	// ---- input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) return true;
		double mx = event.x();
		double my = event.y();
		if (event.button() == 1) return customise(mx, my);
		if (event.button() != 0) return false;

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
		if (!settingsView() && category != Module.Category.COSMETICS && Draw.inside(mx, my, px + pw - 196, py + 11, 52, 18)) {
			sphere = !sphere;
			scroll = 0;
			return true;
		}
		if (!Draw.inside(mx, my, areaX(), areaY(), areaW(), areaH())) return false;
		if (sphereView()) {
			if (my < areaY() + areaH() - 36) {
				dragging = true;
				dragged = 0;
				spin = 0;
				tilt = 0;
			} else if (focused != null) {
				activate(focused);
			}
			return true;
		}
		for (int n = 0; n < count(); n++) {
			if (!Draw.inside(mx, my, cardX(n), cardY(n), cardW(), CARD)) continue;
			if (!settingsView()) {
				activate(modules().get(n));
			} else if (n < Settings.values().length) {
				Settings.values()[n].next();
			} else {
				minecraft.setScreen(new ProfilesScreen(this));
			}
			return true;
		}
		return false;
	}

	/** Left click: cosmetics open their picker, everything else is switched. */
	private void activate(Module m) {
		if (PickerScreen.handles(m)) minecraft.setScreen(new PickerScreen(this, m));
		else if (m == Module.ITEM_POSITION) minecraft.setScreen(new PositionScreen(this));
		else m.enabled = !m.enabled;
	}

	/** Right click on a module opens its own options. */
	private boolean customise(double mx, double my) {
		if (settingsView()) {
			for (int n = 0; n < Settings.values().length; n++) {
				if (!Draw.inside(mx, my, cardX(n), cardY(n), cardW(), CARD)) continue;
				if (!Draw.inside(mx, my, areaX(), areaY(), areaW(), areaH())) return false;
				Settings.values()[n].previous();
				return true;
			}
			return false;
		}
		if (!Draw.inside(mx, my, areaX(), areaY(), areaW(), areaH())) return false;
		Module target = null;
		if (sphereView()) {
			target = my < areaY() + areaH() - 36 ? nodeAt(mx, my) : focused;
		} else {
			List<Module> shown = modules();
			for (int n = 0; n < shown.size(); n++) {
				if (Draw.inside(mx, my, cardX(n), cardY(n), cardW(), CARD)) target = shown.get(n);
			}
		}
		if (target == null) return false;
		minecraft.setScreen(PickerScreen.handles(target) ? new PickerScreen(this, target) : new ModuleScreen(this, target));
		return true;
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
