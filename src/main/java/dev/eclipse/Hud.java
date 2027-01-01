package dev.eclipse;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class Hud {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final EquipmentSlot[] ARMOR = {
			EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};
	private static final long START = System.currentTimeMillis();
	private static final int TEXT = 0xFFF4F1FF;

	private Hud() {
	}

	public static void renderAll(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		Clicks.update(mc);
		if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
		if (mc.screen instanceof HudEditorScreen) return; // the editor draws them itself
		for (Module m : Module.values()) {
			if (m.hud && m.enabled) render(g, m);
		}
	}

	/** Saved position, clamped so that nothing ends up outside the screen. */
	public static int left(Module m) {
		return Math.max(0, Math.min(m.x, Minecraft.getInstance().getWindow().getGuiScaledWidth() - width(m) - 4));
	}

	public static int top(Module m) {
		return Math.max(0, Math.min(m.y, Minecraft.getInstance().getWindow().getGuiScaledHeight() - height(m) - 4));
	}

	public static void render(GuiGraphics g, Module m) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null) return;
		int x = left(m);
		int y = top(m);

		if (m == Module.KEYSTROKES) {
			keystrokes(g, x, y);
			return;
		}

		int w = width(m);
		int h = height(m);
		Draw.round(g, x, y, w, h, 5, Settings.hudBackground());
		if (Settings.BAR.index == 0) Draw.round(g, x, y + 3, 1.5F, h - 6, 0.75F, Settings.accent());

		if (m == Module.WATERMARK) {
			Draw.logo(g, x + 3, y + 2, 14);
			text(g, "Eclipse", x + 21, y + 5, Settings.accent());
		} else if (m == Module.SPOTIFY) {
			Draw.round(g, x + 6, y + 9, 8, 8, 4, Spotify.playing() ? 0xFF1ED760 : 0xFF6E6A80);
			text(g, Draw.fit(Spotify.title(), 130), x + 19, y + 4, TEXT);
			text(g, Draw.fit(Spotify.artist(), 130), x + 19, y + 15, 0xFF9C95B5);
		} else if (m == Module.ARMOR) {
			int row = y + 2;
			for (EquipmentSlot slot : ARMOR) {
				item(g, player.getItemBySlot(slot), x + 3, row);
				row += 17;
			}
		} else if (m == Module.ITEM) {
			item(g, player.getMainHandItem(), x + 3, y + 2);
		} else {
			int row = y + 3;
			for (String line : lines(m)) {
				text(g, line, x + 5, row, TEXT);
				row += 10;
			}
		}
	}

	private static void item(GuiGraphics g, ItemStack stack, int x, int y) {
		if (stack.isEmpty()) return;
		g.renderItem(stack, x, y);
		if (stack.isDamageableItem()) {
			int left = stack.getMaxDamage() - stack.getDamageValue();
			int color = left * 10 < stack.getMaxDamage() ? 0xFFFF5C6C : TEXT;
			text(g, String.valueOf(left), x + 20, y + 4, color);
		}
	}

	private static void text(GuiGraphics g, String text, int x, int y, int color) {
		Draw.text(g, text, x, y, color);
	}

	private static void keystrokes(GuiGraphics g, int x, int y) {
		var o = Minecraft.getInstance().options;
		key(g, o.keyUp, "W", x + 21, y, 19);
		key(g, o.keyLeft, "A", x, y + 21, 19);
		key(g, o.keyDown, "S", x + 21, y + 21, 19);
		key(g, o.keyRight, "D", x + 42, y + 21, 19);
		key(g, o.keyAttack, "L " + Clicks.LEFT.perSecond(), x, y + 42, 30);
		key(g, o.keyUse, "P " + Clicks.RIGHT.perSecond(), x + 31, y + 42, 30);
		key(g, o.keyJump, "", x, y + 63, 61);
		Draw.round(g, x + 18, y + 72, 25, 2, 1, TEXT);
	}

	private static void key(GuiGraphics g, KeyMapping key, String label, int x, int y, int w) {
		boolean down = key.isDown();
		Draw.round(g, x, y, w, 19, 5, down ? Settings.accent() : Settings.hudBackground());
		Draw.centered(g, label, x + w / 2, y + 6, TEXT);
	}

	public static int width(Module m) {
		return switch (m) {
			case KEYSTROKES -> 61;
			case WATERMARK -> 27 + Draw.width("Eclipse");
			case ARMOR, ITEM -> 52;
			case SPOTIFY -> 25 + Math.max(Draw.width(Draw.fit(Spotify.title(), 130)),
					Draw.width(Draw.fit(Spotify.artist(), 130)));
			default -> {
				int w = 0;
				for (String line : lines(m)) w = Math.max(w, Draw.width(line));
				yield w + 10;
			}
		};
	}

	public static int height(Module m) {
		return switch (m) {
			case KEYSTROKES -> 82;
			case WATERMARK -> 18;
			case ARMOR -> 70;
			case SPOTIFY -> 27;
			case ITEM -> 20;
			default -> lines(m).size() * 10 + 4;
		};
	}

	private static final List<List<String>> CACHE = new ArrayList<>(java.util.Collections.nCopies(Module.values().length, null));
	private static final long[] BUILT = new long[Module.values().length];

	private static List<String> lines(Module m) {
		int i = m.ordinal();
		long now = System.currentTimeMillis();
		if (CACHE.get(i) == null || now - BUILT[i] > 100 || Minecraft.getInstance().player == null) {
			CACHE.set(i, build(m));
			BUILT[i] = now;
		}
		return CACHE.get(i);
	}

	private static List<String> build(Module m) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		Level level = mc.level;
		if (player == null || level == null) return List.of(m.label);
		BlockPos pos = player.blockPosition();
		return switch (m) {
			case FPS -> List.of(mc.getFps() + " FPS");
			case COORDS -> List.of("XYZ: " + pos.getX() + " " + pos.getY() + " " + pos.getZ()
					+ " (" + player.getDirection().getName() + ")");
			case PING -> {
				PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(player.getUUID());
				yield List.of("Ping: " + (info == null ? "-" : info.getLatency() + " ms"));
			}
			case CLOCK -> List.of(LocalTime.now().format(TIME));
			case CPS -> List.of("CPS: " + Clicks.LEFT.perSecond() + " | " + Clicks.RIGHT.perSecond());
			case SPEED -> List.of(String.format("%.1f bl/s",
					Math.hypot(player.getX() - player.xo, player.getZ() - player.zo) * 20));
			case BIOME -> List.of("Biom: " + level.getBiome(pos).unwrapKey()
					.map(k -> k.identifier().getPath().replace('_', ' ')).orElse("?"));
			case NETHER -> List.of(level.dimension() == Level.NETHER
					? "Overworld: " + pos.getX() * 8 + " " + pos.getZ() * 8
					: "Nether: " + Math.floorDiv(pos.getX(), 8) + " " + Math.floorDiv(pos.getZ(), 8));
			case DAY -> {
				long time = level.getDayTime();
				long ticks = Math.floorMod(time, 24000L);
				yield List.of("Dzień " + (time / 24000L + 1) + (ticks < 13000 ? " (jasno)" : " (noc)"));
			}
			case LIGHT -> List.of("Światło: " + level.getMaxLocalRawBrightness(pos));
			case EFFECTS -> {
				List<String> out = new ArrayList<>();
				for (MobEffectInstance e : player.getActiveEffects()) {
					int s = e.getDuration() / 20;
					String left = e.isInfiniteDuration() ? "∞" : String.format("%d:%02d", s / 60, s % 60);
					out.add(e.getEffect().value().getDisplayName().getString() + " "
							+ (e.getAmplifier() + 1) + "  " + left);
				}
				if (out.isEmpty()) out.add("Brak efektów");
				yield out;
			}
			case REACH -> List.of("Zasięg: " + (Combat.reach < 0 ? "-" : String.format("%.2f", Combat.reach)));
			case COMBO -> List.of("Combo: " + Combat.combo);
			case TOTEMS -> List.of("Totemy: " + count(player, false));
			case ARROWS -> List.of("Strzały: " + count(player, true));
			case SERVER -> List.of(mc.getCurrentServer() == null ? "Singleplayer" : mc.getCurrentServer().ip);
			case SESSION -> {
				long s = (System.currentTimeMillis() - START) / 1000;
				yield List.of(String.format("Gra: %d:%02d:%02d", s / 3600, s / 60 % 60, s % 60));
			}
			case MEMORY -> {
				Runtime r = Runtime.getRuntime();
				yield List.of("RAM: " + (r.totalMemory() - r.freeMemory()) / 1048576 + " / " + r.maxMemory() / 1048576 + " MB");
			}
			default -> List.of(m.label);
		};
	}

	private static int count(LocalPlayer player, boolean arrows) {
		int total = 0;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (arrows ? stack.is(ItemTags.ARROWS) : stack.is(Items.TOTEM_OF_UNDYING)) total += stack.getCount();
		}
		return total;
	}
}
