package dev.eclipse;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Sliders for the held item. The game stays visible, so the sword moves as you drag. */
public class PositionScreen extends Screen {
	private static final String[] NAMES = {"Lewo / prawo", "Dół / góra", "Dalej / bliżej", "Rozmiar",
			"Obrót X", "Obrót Y", "Obrót Z"};
	private static final int[] MIN = {-100, -100, -100, 30, -180, -180, -180};
	private static final int[] MAX = {100, 100, 100, 200, 180, 180, 180};
	private static final int W = 176;
	private static final int ROW = 24;
	private final Screen parent;
	private int dragged = -1;

	public PositionScreen(Screen parent) {
		super(Component.literal("Pozycja miecza"));
		this.parent = parent;
		Module.ITEM_POSITION.enabled = true;
	}

	// On the left, because the sword is on the right.
	private int top() {
		return Math.max(4, (height - (NAMES.length * ROW + 52)) / 2);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		Draw.round(g, 6, top(), W, NAMES.length * ROW + 52, 10, 0xD80E0B19);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.render(g, mouseX, mouseY, partialTick);
		int y = top();
		Draw.text(g, "Pozycja miecza", 16, y + 8, 0xFFF4F1FF);
		Draw.round(g, W - 30, y + 4, 30, 16, 7, Module.ITEM_POSITION.enabled ? Settings.accent() : 0xFF262040);
		Draw.centered(g, Module.ITEM_POSITION.enabled ? "WŁ" : "WYŁ", W - 15, y + 8, 0xFFFFFFFF);
		for (int i = 0; i < NAMES.length; i++) {
			int row = y + 24 + i * ROW;
			String value = String.valueOf(Cosmetics.POSITION[i]);
			Draw.text(g, NAMES[i], 16, row, 0xFFCFC9E4);
			Draw.text(g, value, 6 + W - 10 - Draw.width(value), row, Settings.accent());
			float done = (Cosmetics.POSITION[i] - MIN[i]) / (float) (MAX[i] - MIN[i]) * (W - 24);
			Draw.round(g, 18, row + 12, W - 24, 4, 2, 0xFF2E2750);
			Draw.round(g, 14 + done, row + 10, 8, 8, 4, 0xFFFFFFFF);
		}
		int reset = y + 24 + NAMES.length * ROW;
		Draw.round(g, 16, reset, W - 20, 18, 7, Draw.inside(mouseX, mouseY, 16, reset, W - 20, 18)
				? Settings.accent() : 0xFF262040);
		Draw.centered(g, "Resetuj", 6 + W / 2, reset + 5, 0xFFFFFFFF);
		if (minecraft.player == null) {
			Draw.centered(g, "Miecz zobaczysz po wejściu do świata", width / 2, height - 14, 0xFF9C95B5);
		}
	}

	private void drag(double mouseX) {
		double part = Math.max(0, Math.min(1, (mouseX - 18) / (W - 24)));
		Cosmetics.POSITION[dragged] = (int) Math.round(MIN[dragged] + part * (MAX[dragged] - MIN[dragged]));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int y = top();
		if (Draw.inside(event.x(), event.y(), W - 30, y + 4, 30, 16)) {
			Module.ITEM_POSITION.enabled = !Module.ITEM_POSITION.enabled;
			return true;
		}
		for (int i = 0; i < NAMES.length; i++) {
			if (Draw.inside(event.x(), event.y(), 12, y + 32 + i * ROW, W - 12, 14)) {
				dragged = i;
				drag(event.x());
				return true;
			}
		}
		if (Draw.inside(event.x(), event.y(), 16, y + 24 + NAMES.length * ROW, W - 20, 18)) {
			for (int i = 0; i < NAMES.length; i++) Cosmetics.POSITION[i] = i == 3 ? 100 : 0;
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (dragged < 0) return super.mouseDragged(event, deltaX, deltaY);
		drag(event.x());
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragged = -1;
		return super.mouseReleased(event);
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
