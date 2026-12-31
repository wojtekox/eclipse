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
		g.drawCenteredString(font, "Przeciągnij elementy. Prawy przycisk: reset. Esc: powrót", width / 2, height / 2 - 24, 0xFFF4F1FF);
		for (Module m : Module.values()) {
			if (!m.hud || !m.enabled) continue;
			g.fill(Hud.left(m) - 1, Hud.top(m) - 1, Hud.left(m) + Hud.width(m) + 1, Hud.top(m) + Hud.height(m) + 1,
					Settings.accent() & 0x60FFFFFF);
			Hud.render(g, m);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		for (Module m : Module.values()) {
			if (!m.hud || !m.enabled) continue;
			if (!Draw.inside(event.x(), event.y(), Hud.left(m), Hud.top(m), Hud.width(m), Hud.height(m))) continue;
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
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (dragged == null) return super.mouseDragged(event, deltaX, deltaY);
		dragged.x = Math.max(0, Math.min((int) event.x() - offsetX, width - Hud.width(dragged)));
		dragged.y = Math.max(0, Math.min((int) event.y() - offsetY, height - Hud.height(dragged)));
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragged = null;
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
