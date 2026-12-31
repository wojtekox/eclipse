package dev.eclipse;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Right Shift menu: sidebar with categories, scrollable cards with switches. */
public class MenuScreen extends Screen {
	private static final int SIDEBAR = 92;
	private static final int ROW = 32;
	private static final int MUTED = 0xFF9C95B5;
	private static final int TEXT = 0xFFF4F1FF;

	private static Module.Category category = Module.Category.HUD;
	private final float[] switches = new float[Module.values().length];
	private final long opened = System.currentTimeMillis();
	private double scroll;
	private int px, py, pw, ph;

	public MenuScreen() {
		super(Component.literal("Eclipse"));
		for (Module m : Module.values()) switches[m.ordinal()] = m.enabled ? 1 : 0;
	}

	@Override
	protected void init() {
		pw = Math.min(420, width - 20);
		ph = Math.min(260, height - 20);
		px = (width - pw) / 2;
		py = (height - ph) / 2;
	}

	private List<Module> modules() {
		List<Module> out = new ArrayList<>();
		for (Module m : Module.values()) if (m.category == category) out.add(m);
		return out;
	}

	private int rows() {
		return category == Module.Category.SETTINGS ? Settings.values().length + 1 : modules().size();
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		g.fill(0, 0, width, height, 0x80050310);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.render(g, mouseX, mouseY, partialTick);
		int slide = (int) (12 * Math.pow(1 - Math.min(1f, (System.currentTimeMillis() - opened) / 180f), 3));
		int top = py + slide;
		int accent = Settings.accent();

		Draw.round(g, px - 1, top - 1, pw + 2, ph + 2, 13, accent & 0x50FFFFFF);
		Draw.round(g, px, top, pw, ph, 12, 0xF8100D1C);
		Draw.round(g, px + 4, top + 4, SIDEBAR - 8, ph - 8, 9, 0xFF17132A);

		Draw.logo(g, px + (SIDEBAR - 40) / 2, top + 10, 40);
		Draw.centered(g, "ECLIPSE", px + SIDEBAR / 2, top + 54, TEXT);

		int tabY = top + 72;
		for (Module.Category c : Module.Category.values()) {
			boolean active = c == category;
			boolean hover = Draw.inside(mouseX, mouseY, px + 10, tabY, SIDEBAR - 20, 20);
			if (active || hover) Draw.round(g, px + 10, tabY, SIDEBAR - 20, 20, 7, active ? accent : 0xFF262040);
			Draw.text(g, c.label, px + 17, tabY + 6, active ? 0xFFFFFFFF : MUTED);
			tabY += 23;
		}

		Draw.round(g, px + 10, top + ph - 54, SIDEBAR - 20, 20, 7,
				Draw.inside(mouseX, mouseY, px + 10, top + ph - 54, SIDEBAR - 20, 20) ? 0xFF342C55 : 0xFF262040);
		Draw.centered(g, "Modrinth", px + SIDEBAR / 2, top + ph - 48, TEXT);

		Draw.round(g, px + 10, top + ph - 30, SIDEBAR - 20, 20, 7,
				Draw.inside(mouseX, mouseY, px + 10, top + ph - 30, SIDEBAR - 20, 20) ? 0xFF342C55 : 0xFF262040);
		Draw.centered(g, "Edytuj HUD", px + SIDEBAR / 2, top + ph - 24, TEXT);

		Draw.text(g, category.label, px + SIDEBAR + 8, top + 11, TEXT);
		g.fill(px + SIDEBAR + 8, top + 22, px + SIDEBAR + 28, top + 24, accent);

		int cardX = px + SIDEBAR + 4;
		int cardW = pw - SIDEBAR - 12;
		g.enableScissor(cardX, top + 30, cardX + cardW, top + ph - 6);
		int y = top + 30 - (int) scroll;
		if (category == Module.Category.SETTINGS) {
			for (Settings s : Settings.values()) {
				card(g, mouseX, mouseY, cardX, y, cardW);
				Draw.text(g, s.label, cardX + 9, y + 10, TEXT);
				Draw.text(g, "< " + s.value() + " >", cardX + cardW - 9 - Draw.width("< " + s.value() + " >"), y + 10, accent);
				y += ROW;
			}
			card(g, mouseX, mouseY, cardX, y, cardW);
			Draw.text(g, "Profile i własny kolor", cardX + 9, y + 10, TEXT);
			Draw.text(g, ">", cardX + cardW - 14, y + 10, accent);
		} else {
			for (Module m : modules()) {
				card(g, mouseX, mouseY, cardX, y, cardW);
				Draw.text(g, m.label, cardX + 9, y + 5, TEXT);
				Draw.text(g, Draw.fit(m.description, cardW - 46), cardX + 9, y + 16, MUTED);
				toggle(g, m, cardX + cardW - 32, y + 8);
				y += ROW;
			}
		}
		g.disableScissor();

		int view = ph - 36;
		int content = rows() * ROW;
		if (content > view) {
			int bar = Math.max(16, view * view / content);
			int barY = top + 30 + (int) ((view - bar) * scroll / (content - view));
			Draw.round(g, px + pw - 6, barY, 3, bar, 1, accent);
		}
	}

	private void card(GuiGraphics g, int mouseX, int mouseY, int x, int y, int w) {
		boolean hover = Draw.inside(mouseX, mouseY, x, y, w, ROW - 4);
		Draw.round(g, x, y, w, ROW - 4, 8, hover ? 0xFF241E3D : 0xFF1A1630);
	}

	private void toggle(GuiGraphics g, Module m, int x, int y) {
		float target = m.enabled ? 1 : 0;
		float value = switches[m.ordinal()] += (target - switches[m.ordinal()]) * 0.3f;
		Draw.round(g, x, y, 24, 12, 6, m.enabled ? Settings.accent() : 0xFF3A3452);
		Draw.round(g, x + 2 + 12 * value, y + 2, 8, 8, 4, 0xFFFFFFFF);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		if (event.button() != 0) return super.mouseClicked(event, doubleClick);

		int tabY = py + 72;
		for (Module.Category c : Module.Category.values()) {
			if (Draw.inside(mx, my, px + 10, tabY, SIDEBAR - 20, 20)) {
				category = c;
				scroll = 0;
				return true;
			}
			tabY += 23;
		}
		if (Draw.inside(mx, my, px + 10, py + ph - 54, SIDEBAR - 20, 20)) {
			minecraft.setScreen(new ModrinthScreen(this));
			return true;
		}
		if (Draw.inside(mx, my, px + 10, py + ph - 30, SIDEBAR - 20, 20)) {
			minecraft.setScreen(new HudEditorScreen());
			return true;
		}

		int cardX = px + SIDEBAR + 4;
		int cardW = pw - SIDEBAR - 12;
		if (!Draw.inside(mx, my, cardX, py + 30, cardW, ph - 36)) return false;
		int index = (int) ((my - (py + 30) + scroll) / ROW);
		if (index < 0 || index >= rows()) return false;
		if (category == Module.Category.SETTINGS) {
			if (index < Settings.values().length) Settings.values()[index].next();
			else minecraft.setScreen(new ProfilesScreen(this));
		} else {
			Module m = modules().get(index);
			m.enabled = !m.enabled;
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		scroll = Math.max(0, Math.min(scroll - scrollY * 16, Math.max(0, rows() * ROW - (ph - 36))));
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
