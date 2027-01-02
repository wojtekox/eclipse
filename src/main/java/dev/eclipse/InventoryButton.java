package dev.eclipse;

import dev.eclipse.mixin.ContainerScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The Eclipse logo next to the inventory; a click opens the menu. */
public class InventoryButton extends AbstractWidget {
	private final AbstractContainerScreen<?> screen;

	public InventoryButton(AbstractContainerScreen<?> screen) {
		super(-100, -100, 20, 20, Component.literal("Eclipse"));
		this.screen = screen;
		visible = Module.INVENTORY_BUTTON.enabled;
		place();
	}

	/** Follows the window, which moves when the recipe book opens. */
	private void place() {
		ContainerScreenAccessor window = (ContainerScreenAccessor) screen;
		if (screen instanceof CreativeModeInventoryScreen) {
			// Tabs sit above the creative window, so the button goes to its side.
			setX(window.eclipse$leftPos() + window.eclipse$imageWidth() + 3);
			setY(window.eclipse$topPos() + 2);
		} else {
			setX(window.eclipse$leftPos() + window.eclipse$imageWidth() - 20);
			setY(window.eclipse$topPos() - 22);
		}
	}

	@Override
	protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		place();
		Draw.round(g, getX(), getY(), width, height, 6, isHovered() ? Settings.accent() : 0xF0100D1C);
		Draw.logo(g, getX() + 2, getY() + 2, 16);
	}

	@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		mc.player.closeContainer();
		mc.setScreen(new MenuScreen());
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
