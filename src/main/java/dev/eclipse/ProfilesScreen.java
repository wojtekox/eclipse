package dev.eclipse;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Three setting profiles and an RGB picker for the accent colour. */
public class ProfilesScreen extends Screen {
	private static final int W = 260;
	private static final int H = 210;
	private final Screen parent;
	private int channel = -1;

	public ProfilesScreen(Screen parent) {
		super(Component.literal("Profile"));
		this.parent = parent;
	}

	private int left() {
		return (width - W) / 2;
	}

	private int top() {
		return (height - H) / 2;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		if (minecraft.level == null) Background.render(g, width, height);
		else g.fill(0, 0, width, height, 0x80050310);
		Draw.round(g, left(), top(), W, H, 12, 0xF5100D1C);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.render(g, mouseX, mouseY, partialTick);
		int x = left();
		int y = top();
		Draw.text(g, "Profile", x + 14, y + 12, 0xFFF4F1FF);
		for (int slot = 0; slot < 3; slot++) {
			int row = y + 28 + slot * 24;
			Draw.text(g, "Profil " + (slot + 1) + (Config.hasProfile(slot) ? "" : " (pusty)"), x + 14, row + 6, 0xFFCFC9E4);
			button(g, x + W - 134, row, "Zapisz", false, mouseX, mouseY);
			button(g, x + W - 72, row, "Wczytaj", Config.hasProfile(slot), mouseX, mouseY);
		}
		Draw.text(g, "Własny kolor", x + 14, y + 110, 0xFFF4F1FF);
		Draw.round(g, x + W - 34, y + 106, 20, 14, 5, Settings.custom);
		String[] names = {"R", "G", "B"};
		int[] colors = {0xFFFF5C6C, 0xFF4FD675, 0xFF4D8DFF};
		for (int i = 0; i < 3; i++) {
			int row = y + 128 + i * 18;
			int value = Settings.custom >> (16 - i * 8) & 0xFF;
			Draw.text(g, names[i], x + 14, row, 0xFFCFC9E4);
			Draw.round(g, x + 30, row + 2, 180, 5, 2, 0xFF2E2750);
			Draw.round(g, x + 30, row + 2, 180 * value / 255F, 5, 2, colors[i]);
			Draw.round(g, x + 26 + 180 * value / 255F, row, 9, 9, 4.5F, 0xFFFFFFFF);
			Draw.text(g, String.valueOf(value), x + 220, row, 0xFF9C95B5);
		}
		Draw.centered(g, "Esc: powrót", x + W / 2, y + H - 16, 0xFF9C95B5);
	}

	private void button(GuiGraphics g, int x, int y, String label, boolean main, int mouseX, int mouseY) {
		boolean over = Draw.inside(mouseX, mouseY, x, y, 58, 20);
		Draw.round(g, x, y, 58, 20, 7, main ? Settings.accent() : over ? 0xFF342C55 : 0xFF262040);
		Draw.centered(g, label, x + 29, y + 6, 0xFFFFFFFF);
	}

	private void pick(double mouseX) {
		int value = (int) Math.round(Math.max(0, Math.min(1, (mouseX - left() - 30) / 180)) * 255);
		int shift = 16 - channel * 8;
		Settings.custom = Settings.custom & ~(0xFF << shift) | value << shift;
		Settings.ACCENT.index = Settings.ACCENT.values.length - 1;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int x = left();
		int y = top();
		for (int slot = 0; slot < 3; slot++) {
			int row = y + 28 + slot * 24;
			if (Draw.inside(event.x(), event.y(), x + W - 134, row, 58, 20)) {
				Config.saveProfile(slot);
				return true;
			}
			if (Draw.inside(event.x(), event.y(), x + W - 72, row, 58, 20)) {
				Config.loadProfile(slot);
				return true;
			}
		}
		for (int i = 0; i < 3; i++) {
			if (Draw.inside(event.x(), event.y(), x + 24, y + 126 + i * 18, 192, 14)) {
				channel = i;
				pick(event.x());
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (channel < 0) return super.mouseDragged(event, deltaX, deltaY);
		pick(event.x());
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		channel = -1;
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
