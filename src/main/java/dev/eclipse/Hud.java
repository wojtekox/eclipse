package dev.eclipse;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class Hud {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final EquipmentSlot[] ARMOR = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};
	private static final int BACKGROUND = 0x90000000;
	private static final int TEXT = 0xFFFFFFFF;

	private Hud() {
	}

	public static void renderAll(GuiGraphics graphics) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
		if (mc.screen instanceof MenuScreen) return; // the menu draws them itself
		for (Module m : Module.values()) {
			if (m.hud && m.enabled) render(graphics, m);
		}
	}

	public static void render(GuiGraphics graphics, Module m) {
		Minecraft mc = Minecraft.getInstance();
		graphics.fill(m.x, m.y, m.x + width(m), m.y + height(m), BACKGROUND);
		if (m != Module.ARMOR) {
			graphics.drawString(mc.font, text(m), m.x + 3, m.y + 2, TEXT);
			return;
		}
		LocalPlayer player = mc.player;
		if (player == null) return;
		int y = m.y + 2;
		for (EquipmentSlot slot : ARMOR) {
			ItemStack stack = player.getItemBySlot(slot);
			if (!stack.isEmpty()) {
				graphics.renderItem(stack, m.x + 2, y);
				if (stack.isDamageableItem()) {
					int left = stack.getMaxDamage() - stack.getDamageValue();
					graphics.drawString(mc.font, String.valueOf(left), m.x + 22, y + 4, TEXT);
				}
			}
			y += 17;
		}
	}

	public static int width(Module m) {
		if (m == Module.ARMOR) return 48;
		return Minecraft.getInstance().font.width(text(m)) + 6;
	}

	public static int height(Module m) {
		return m == Module.ARMOR ? 71 : 12;
	}

	private static String text(Module m) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null) return m.label;
		return switch (m) {
			case FPS -> mc.getFps() + " FPS";
			case COORDS -> "XYZ: " + player.getBlockX() + " " + player.getBlockY() + " " + player.getBlockZ()
					+ " (" + player.getDirection().getName() + ")";
			case PING -> {
				PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(player.getUUID());
				yield "Ping: " + (info == null ? "-" : info.getLatency() + " ms");
			}
			case CLOCK -> LocalTime.now().format(TIME);
			default -> m.label;
		};
	}
}
