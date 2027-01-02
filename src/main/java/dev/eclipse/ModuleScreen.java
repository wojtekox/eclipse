package dev.eclipse;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** Everything that can be changed about one module, with a live preview. */
public class ModuleScreen extends Screen {
	private static final int ROW = 18;
	private static final int LIST = 230;
	private final Screen parent;
	private final Module module;
	private final List<Row> rows = new ArrayList<>();
	private final long born = System.currentTimeMillis();

	/** The step is +1 for a left click and -1 for a right click. */
	private record Row(String label, Supplier<String> value, IntConsumer click) {
	}

	public ModuleScreen(Screen parent, Module module) {
		super(Component.literal(module.label));
		this.parent = parent;
		this.module = module;

		rows.add(new Row("Włączone", () -> module.enabled ? "Tak" : "Nie", step -> module.enabled = !module.enabled));
		if (module.hud) {
			rows.add(new Row("Rozmiar", () -> Style.SCALE_NAMES[module.scale],
					step -> module.scale = cycle(module.scale, step, Style.SCALES.length)));
			if (module != Module.WATERMARK) {
				rows.add(new Row("Kolor tekstu", () -> Style.COLOR_NAMES[module.color],
						step -> module.color = cycle(module.color, step, Style.COLOR_NAMES.length)));
			}
			rows.add(new Row("Tło", () -> Style.BACKGROUND_NAMES[module.background],
					step -> module.background = cycle(module.background, step, Style.BACKGROUND_NAMES.length)));
			if (module != Module.KEYSTROKES) {
				rows.add(new Row("Kolorowy pasek", () -> Style.BAR_NAMES[module.bar],
						step -> module.bar = cycle(module.bar, step, Style.BAR_NAMES.length)));
			}
		}
		for (Settings s : own(module)) {
			rows.add(new Row(s.label, s::value, step -> {
				if (step > 0) s.next();
				else s.previous();
			}));
		}
		if (module == Module.ITEM_POSITION) {
			rows.add(new Row("Suwaki", () -> "Otwórz",
					step -> minecraft.setScreen(new PositionScreen(this))));
		}
		if (module.hud) {
			rows.add(new Row("Pozycja", () -> "Resetuj", step -> module.resetPosition()));
		}
	}

	private static Settings[] own(Module m) {
		return switch (m) {
			case SPOTIFY -> new Settings[] {Settings.SPOTIFY_BAR, Settings.SPOTIFY_WIDTH};
			case CLOCK -> new Settings[] {Settings.SECONDS};
			case COORDS -> new Settings[] {Settings.COORDS_LINES};
			case KEYSTROKES -> new Settings[] {Settings.KEYS_MOUSE, Settings.KEYS_SPACE};
			case ZOOM -> new Settings[] {Settings.ZOOM};
			case CROSSHAIR -> new Settings[] {Settings.CROSSHAIR, Settings.CROSS_COLOR, Settings.CROSS_SIZE,
					Settings.CROSS_GAP, Settings.CROSS_THICK};
			case CUSTOM_SKY -> new Settings[] {Settings.SKY};
			case LOW_FIRE -> new Settings[] {Settings.FIRE};
			case MENU, SCREEN_ANIMATION, HUD_ANIMATION -> new Settings[] {Settings.MENU_ANIMATION, Settings.ANIMATION_SPEED};
			case CAPE -> new Settings[] {Settings.CAPE_STYLE};
			case PARTICLES -> new Settings[] {Settings.PARTICLE_STYLE};
			case SWORD_SKIN -> new Settings[] {Settings.SWORD_STYLE};
			case ITEM_POSITION -> new Settings[] {Settings.POSITION_TARGET};
			default -> new Settings[0];
		};
	}

	private static int cycle(int value, int step, int size) {
		return Math.floorMod(value + step, size);
	}

	private int panelW() {
		return Math.min(module.hud ? LIST + 150 : LIST + 20, width - 12);
	}

	private int panelH() {
		return 52 + rows.size() * ROW;
	}

	private int left() {
		return (width - panelW()) / 2;
	}

	private int top() {
		return (height - panelH()) / 2;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		g.fill(0, 0, width, height, 0x90050310);
		Anim.push(g, width, height, born);
		Draw.round(g, left(), top(), panelW(), panelH(), 12, 0xFC0E0B19);
		Anim.pop(g);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		Anim.push(g, width, height, born);
		super.render(g, mouseX, mouseY, partialTick);
		int x = left();
		int y = top();
		Draw.icon(g, module, x + 12, y + 8, 18, Settings.accent());
		Draw.text(g, module.label, x + 36, y + 8, 0xFFF4F1FF);
		Draw.text(g, Draw.fit(module.description, panelW() - 48), x + 36, y + 18, 0xFF9C95B5);
		for (int i = 0; i < rows.size(); i++) {
			Row row = rows.get(i);
			int ry = y + 34 + i * ROW;
			boolean hover = Draw.inside(mouseX, mouseY, x + 10, ry, LIST, ROW - 2);
			Draw.round(g, x + 10, ry, LIST, ROW - 2, 6, hover ? 0xFF2B2548 : 0xFF17132A);
			Draw.text(g, row.label(), x + 18, ry + 4, 0xFFF4F1FF);
			String value = row.value().get();
			Draw.text(g, value, x + 2 + LIST - Draw.width(value), ry + 4, Settings.accent());
		}
		Draw.centered(g, "Lewy: dalej · Prawy: wstecz · Esc: powrót", x + panelW() / 2, y + panelH() - 13, 0xFF9C95B5);
		if (module.hud && panelW() > LIST + 60) preview(g, x + LIST + 18, y + 34, panelW() - LIST - 28, panelH() - 52);
		Anim.pop(g);
	}

	private void preview(GuiGraphics g, int x, int y, int w, int h) {
		Draw.round(g, x, y, w, h, 8, 0xFF262040);
		if (minecraft.player == null) {
			Draw.centered(g, "Podgląd w grze", x + w / 2, y + h / 2 - 4, 0xFF9C95B5);
			return;
		}
		// Shrink large elements so that the whole of them is visible.
		float scale = Math.min(Style.scale(module),
				Math.min((w - 8F) / Hud.width(module), (h - 8F) / Hud.height(module)));
		Hud.renderAt(g, module, x + (w - Hud.width(module) * scale) / 2, y + (h - Hud.height(module) * scale) / 2, scale);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		for (int i = 0; i < rows.size(); i++) {
			if (!Draw.inside(event.x(), event.y(), left() + 10, top() + 34 + i * ROW, LIST, ROW - 2)) continue;
			rows.get(i).click().accept(event.button() == 1 ? -1 : 1);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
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
