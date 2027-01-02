package dev.eclipse;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag HUD elements around. Right click resets one element. */
public class HudEditorScreen extends Screen {
	private Module dragged;
	private int offsetX;
	private int offsetY;
	private static final int SNAP = 5;
	private int guideX = -1;
	private int guideY = -1;

	public HudEditorScreen() {
		super(Component.literal("Edytor HUD"));
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		g.fill(0, 0, width, height, 0x50050310);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.render(g, mouseX, mouseY, partialTick);
		int line = Settings.accent() & 0x90FFFFFF;
		if (guideX >= 0) g.fill(guideX, 0, guideX + 1, height, line);
		if (guideY >= 0) g.fill(0, guideY, width, guideY + 1, line);
		Draw.centered(g, "Przeciągnij elementy. Kółko: rozmiar. Prawy: reset. Esc: powrót", width / 2, height / 2 - 24, 0xFFF4F1FF);
		for (Module m : Module.values()) {
			if (!m.hud || !m.enabled) continue;
			Draw.round(g, Hud.left(m) - 2, Hud.top(m) - 2, Hud.scaledWidth(m) + 4, Hud.scaledHeight(m) + 4, 6,
					Settings.accent() & 0x60FFFFFF);
			Hud.render(g, m);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		for (Module m : Module.values()) {
			if (!m.hud || !m.enabled) continue;
			if (!Draw.inside(event.x(), event.y(), Hud.left(m), Hud.top(m), Hud.scaledWidth(m), Hud.scaledHeight(m))) continue;
			if (event.button() == 1) {
				m.resetPosition();
			} else {
				dragged = m;
				offsetX = (int) event.x() - Hud.left(m);
				offsetY = (int) event.y() - Hud.top(m);
			}
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		for (Module m : Module.values()) {
			if (!m.hud || !m.enabled) continue;
			if (!Draw.inside(mouseX, mouseY, Hud.left(m), Hud.top(m), Hud.scaledWidth(m), Hud.scaledHeight(m))) continue;
			m.scale = Math.max(0, Math.min(Style.SCALES.length - 1, m.scale + (scrollY > 0 ? 1 : -1)));
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (dragged == null) return super.mouseDragged(event, deltaX, deltaY);
		int w = Hud.scaledWidth(dragged);
		int h = Hud.scaledHeight(dragged);
		int x = (int) event.x() - offsetX;
		int y = (int) event.y() - offsetY;
		guideX = -1;
		guideY = -1;
		// Snap to the margins and the middle of the screen, and to the other elements.
		if (Math.abs(x - 4) < SNAP) x = 4;
		if (Math.abs(x - (width - w - 4)) < SNAP) x = width - w - 4;
		if (Math.abs(x + w / 2 - width / 2) < SNAP) {
			x = width / 2 - w / 2;
			guideX = width / 2;
		}
		if (Math.abs(y - 4) < SNAP) y = 4;
		if (Math.abs(y - (height - h - 4)) < SNAP) y = height - h - 4;
		if (Math.abs(y + h / 2 - height / 2) < SNAP) {
			y = height / 2 - h / 2;
			guideY = height / 2;
		}
		for (Module other : Module.values()) {
			if (other == dragged || !other.hud || !other.enabled) continue;
			if (Math.abs(x - Hud.left(other)) < SNAP) {
				x = Hud.left(other);
				guideX = x;
			}
			if (Math.abs(y - Hud.top(other)) < SNAP) {
				y = Hud.top(other);
				guideY = y;
			}
		}
		dragged.x = Math.max(0, Math.min(x, width - w));
		dragged.y = Math.max(0, Math.min(y, height - h));
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragged = null;
		guideX = -1;
		guideY = -1;
		return super.mouseReleased(event);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(new MenuScreen());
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
