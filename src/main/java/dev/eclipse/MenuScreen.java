package dev.eclipse;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Right Shift menu: toggle modules and drag HUD elements with the mouse. */
public class MenuScreen extends Screen {
	private static final int BUTTON_WIDTH = 140;
	private Module dragged;
	private int offsetX;
	private int offsetY;

	public MenuScreen() {
		super(Component.literal("Eclipse"));
	}

	@Override
	protected void init() {
		int x = (width - BUTTON_WIDTH) / 2;
		int y = height / 2 - Module.values().length * 11;
		for (Module m : Module.values()) {
			addRenderableWidget(Button.builder(label(m), button -> {
				m.enabled = !m.enabled;
				button.setMessage(label(m));
			}).bounds(x, y, BUTTON_WIDTH, 20).build());
			y += 22;
		}
	}

	private static Component label(Module m) {
		return Component.literal(m.label + ": " + (m.enabled ? "§aON" : "§cOFF"));
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, 0x70000000);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(font, "ECLIPSE", width / 2, height / 2 - Module.values().length * 11 - 14, 0xFFC9A0FF);
		for (Module m : Module.values()) {
			if (m.hud && m.enabled) Hud.render(graphics, m);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) return true;
		if (event.button() != 0) return false;
		for (Module m : Module.values()) {
			if (!m.hud || !m.enabled) continue;
			if (event.x() >= m.x && event.x() < m.x + Hud.width(m) && event.y() >= m.y && event.y() < m.y + Hud.height(m)) {
				dragged = m;
				offsetX = (int) event.x() - m.x;
				offsetY = (int) event.y() - m.y;
				return true;
			}
		}
		return false;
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
	public void removed() {
		Config.save();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
