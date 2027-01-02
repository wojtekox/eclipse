package dev.eclipse;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class Hud {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter TIME_SECONDS = DateTimeFormatter.ofPattern("HH:mm:ss");
	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
	private static final String[] MOONS = {"Pełnia", "Ubywający", "Ostatnia kwadra", "Ubywający sierp",
			"Nów", "Rosnący sierp", "Pierwsza kwadra", "Rosnący"};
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
		if (mc.player == null || mc.options.hideGui || mc.debugEntries.isOverlayVisible()) return;
		if (mc.screen instanceof HudEditorScreen) return; // the editor draws them itself
		for (Module m : Module.values()) {
			if (!m.hud) continue;
			if (!m.enabled) APPEARED[m.ordinal()] = 0;
			else if (m != Module.ARMOR || wearsArmor(mc.player)) render(g, m);
		}
		if (Module.HIT_MARKER.enabled) hitMarker(g);
	}

	private static boolean wearsArmor(LocalPlayer player) {
		for (EquipmentSlot slot : ARMOR) {
			if (!player.getItemBySlot(slot).isEmpty()) return true;
		}
		return false;
	}

	/** Saved position, clamped so that nothing ends up outside the screen. */
	public static int left(Module m) {
		return Math.max(0, Math.min(m.x, Minecraft.getInstance().getWindow().getGuiScaledWidth() - scaledWidth(m) - 4));
	}

	public static int scaledWidth(Module m) {
		return (int) Math.ceil(width(m) * Style.scale(m));
	}

	public static int scaledHeight(Module m) {
		return (int) Math.ceil(height(m) * Style.scale(m));
	}

	public static int top(Module m) {
		return Math.max(0, Math.min(m.y, Minecraft.getInstance().getWindow().getGuiScaledHeight() - scaledHeight(m) - 4));
	}

	public static void render(GuiGraphics g, Module m) {
		if (Minecraft.getInstance().player == null) return;
		long now = System.currentTimeMillis();
		if (APPEARED[m.ordinal()] == 0) APPEARED[m.ordinal()] = now;
		float grow = 1;
		if (Module.HUD_ANIMATION.enabled) grow = 0.4F + 0.6F * Anim.progress(APPEARED[m.ordinal()]);
		renderAt(g, m, left(m), top(m), Style.scale(m) * grow);
	}

	public static void renderAt(GuiGraphics g, Module m, float x, float y, float scale) {
		if (Minecraft.getInstance().player == null) return;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		draw(g, m);
		g.pose().popMatrix();
	}

	/** Draws one element with its top left corner at the origin. */
	private static void draw(GuiGraphics g, Module m) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (m == Module.KEYSTROKES) {
			keystrokes(g, m);
			return;
		}

		int w = width(m);
		int h = height(m);
		int color = Style.text(m);
		Draw.round(g, 0, 0, w, h, 5, Style.background(m));
		if (Style.bar(m)) Draw.round(g, 0, 3, 1.5F, h - 6, 0.75F, Settings.accent());

		if (m == Module.WATERMARK) {
			Draw.logo(g, 3, 2, 14);
			text(g, "Eclipse", 21, 5, Settings.accent());
		} else if (m == Module.SPOTIFY) {
			spotify(g, w, color);
		} else if (m == Module.COMPASS) {
			compass(g, player, w, color);
		} else if (m == Module.ARMOR) {
			int row = 2;
			for (EquipmentSlot slot : ARMOR) {
				item(g, player.getItemBySlot(slot), 3, row, color);
				row += 17;
			}
		} else if (m == Module.ITEM) {
			item(g, player.getMainHandItem(), 3, 2, color);
		} else {
			int row = 3;
			for (String line : lines(m)) {
				text(g, line, 5, row, color);
				row += 10;
			}
		}
	}

	private static void spotify(GuiGraphics g, int w, int color) {
		Draw.round(g, 6, 9, 8, 8, 4, Spotify.playing() ? 0xFF1ED760 : 0xFF6E6A80);
		text(g, Draw.fit(Spotify.title(), spotifyWidth()), 19, 4, color);
		text(g, Draw.fit(Spotify.artist(), spotifyWidth()), 19, 15, 0xFF9C95B5);
		long duration = Spotify.duration();
		if (Settings.SPOTIFY_BAR.index == 2 || duration <= 0) return;
		long position = Spotify.position();
		float bar = w - 12;
		float done = bar * position / duration;
		Draw.round(g, 6, 27, bar, 3, 1.5F, 0xFF3A3452);
		if (done >= 1) Draw.round(g, 6, 27, done, 3, 1.5F, Settings.accent());
		Draw.round(g, 4 + done, 26, 5, 5, 2.5F, 0xFFFFFFFF);
		if (Settings.SPOTIFY_BAR.index == 0) {
			String end = time(duration);
			text(g, time(position), 6, 32, 0xFF9C95B5);
			text(g, end, w - 6 - Draw.width(end), 32, 0xFF9C95B5);
		}
	}

	private static String time(long millis) {
		long s = millis / 1000;
		return String.format("%d:%02d", s / 60, s % 60);
	}

	private static int spotifyWidth() {
		return new int[] {100, 130, 180}[Settings.SPOTIFY_WIDTH.index];
	}

	private static final String[] DIRECTIONS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

	private static void compass(GuiGraphics g, LocalPlayer player, int w, int color) {
		for (int i = 0; i < 8; i++) {
			float off = Mth.wrapDegrees(i * 45 - player.getYRot());
			if (Math.abs(off) > 75) continue;
			int x = w / 2 + Math.round(off * 0.75F);
			Draw.centered(g, DIRECTIONS[i], x, 7, i % 2 == 0 ? color : 0xFF9C95B5);
		}
		Draw.round(g, w / 2 - 1, 1, 2, 5, 1, Settings.accent());
	}

	private static void hitMarker(GuiGraphics g) {
		if (System.currentTimeMillis() - Combat.lastHit > 220) return;
		int x = g.guiWidth() / 2;
		int y = g.guiHeight() / 2;
		for (int i = 3; i < 7; i++) {
			g.fill(x - i, y - i, x - i + 1, y - i + 1, 0xFFFFFFFF);
			g.fill(x + i, y - i, x + i + 1, y - i + 1, 0xFFFFFFFF);
			g.fill(x - i, y + i, x - i + 1, y + i + 1, 0xFFFFFFFF);
			g.fill(x + i, y + i, x + i + 1, y + i + 1, 0xFFFFFFFF);
		}
	}

	private static void item(GuiGraphics g, ItemStack stack, int x, int y, int color) {
		if (stack.isEmpty()) return;
		g.renderItem(stack, x, y);
		if (stack.isDamageableItem()) {
			int left = stack.getMaxDamage() - stack.getDamageValue();
			text(g, String.valueOf(left), x + 20, y + 4, left * 10 < stack.getMaxDamage() ? 0xFFFF5C6C : color);
		}
	}

	private static void text(GuiGraphics g, String text, int x, int y, int color) {
		Draw.text(g, text, x, y, color);
	}

	private static void keystrokes(GuiGraphics g, Module m) {
		var o = Minecraft.getInstance().options;
		key(g, m, o.keyUp, "W", 21, 0, 19);
		key(g, m, o.keyLeft, "A", 0, 21, 19);
		key(g, m, o.keyDown, "S", 21, 21, 19);
		key(g, m, o.keyRight, "D", 42, 21, 19);
		int y = 42;
		if (Settings.KEYS_MOUSE.index == 0) {
			key(g, m, o.keyAttack, "L " + Clicks.LEFT.perSecond(), 0, y, 30);
			key(g, m, o.keyUse, "P " + Clicks.RIGHT.perSecond(), 31, y, 30);
			y += 21;
		}
		if (Settings.KEYS_SPACE.index == 0) {
			key(g, m, o.keyJump, "", 0, y, 61);
			Draw.round(g, 18, y + 9, 25, 2, 1, Style.text(m));
		}
	}

	private static void key(GuiGraphics g, Module m, KeyMapping key, String label, int x, int y, int w) {
		boolean down = key.isDown();
		Draw.round(g, x, y, w, 19, 5, down ? Settings.accent() : Style.background(m));
		Draw.centered(g, label, x + w / 2, y + 6, down ? 0xFFFFFFFF : Style.text(m));
	}

	public static int width(Module m) {
		return switch (m) {
			case KEYSTROKES -> 61;
			case WATERMARK -> 27 + Draw.width("Eclipse");
			case ARMOR, ITEM -> 52;
			case SPOTIFY -> 25 + (Spotify.duration() > 0 && Settings.SPOTIFY_BAR.index != 2 ? spotifyWidth()
					: Math.max(Draw.width(Draw.fit(Spotify.title(), spotifyWidth())),
							Draw.width(Draw.fit(Spotify.artist(), spotifyWidth()))));
			case COMPASS -> 132;
			default -> {
				int w = 0;
				for (String line : lines(m)) w = Math.max(w, Draw.width(line));
				yield w + 10;
			}
		};
	}

	public static int height(Module m) {
		return switch (m) {
			case KEYSTROKES -> 40 + (Settings.KEYS_MOUSE.index == 0 ? 21 : 0) + (Settings.KEYS_SPACE.index == 0 ? 21 : 0);
			case COMPASS -> 18;
			case WATERMARK -> 18;
			case ARMOR -> 70;
			case SPOTIFY -> Spotify.duration() <= 0 || Settings.SPOTIFY_BAR.index == 2 ? 27
					: Settings.SPOTIFY_BAR.index == 1 ? 34 : 43;
			case ITEM -> 20;
			default -> lines(m).size() * 10 + 4;
		};
	}

	private static final List<List<String>> CACHE = new ArrayList<>(java.util.Collections.nCopies(Module.values().length, null));
	private static final long[] BUILT = new long[Module.values().length];
	private static final long[] APPEARED = new long[Module.values().length];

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
			case COORDS -> Settings.COORDS_LINES.index == 0
					? List.of("XYZ: " + pos.getX() + " " + pos.getY() + " " + pos.getZ()
							+ " (" + player.getDirection().getName() + ")")
					: List.of("X: " + pos.getX(), "Y: " + pos.getY(),
							"Z: " + pos.getZ() + " (" + player.getDirection().getName() + ")");
			case PING -> {
				PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(player.getUUID());
				yield List.of("Ping: " + (info == null ? "-" : info.getLatency() + " ms"));
			}
			case CLOCK -> List.of(LocalTime.now().format(Settings.SECONDS.index == 0 ? TIME_SECONDS : TIME));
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
			case TOTEMS -> List.of("Totemy: " + count(player, s -> s.is(Items.TOTEM_OF_UNDYING)));
			case ARROWS -> List.of("Strzały: " + count(player, s -> s.is(ItemTags.ARROWS)));
			case SERVER -> List.of(mc.getCurrentServer() == null ? "Singleplayer" : mc.getCurrentServer().ip);
			case SESSION -> {
				long s = (System.currentTimeMillis() - START) / 1000;
				yield List.of(String.format("Gra: %d:%02d:%02d", s / 3600, s / 60 % 60, s % 60));
			}
			case MEMORY -> {
				Runtime r = Runtime.getRuntime();
				yield List.of("RAM: " + (r.totalMemory() - r.freeMemory()) / 1048576 + " / " + r.maxMemory() / 1048576 + " MB");
			}
			case ANGLE -> List.of(String.format("Kąt: %.1f / %.1f", Mth.wrapDegrees(player.getYRot()), player.getXRot()));
			case BLOCK -> List.of("Blok: " + (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
					? level.getBlockState(hit.getBlockPos()).getBlock().getName().getString() : "-"));
			case HEALTH -> List.of(String.format("Życie: %.1f / %.0f", player.getHealth(), player.getMaxHealth())
					+ (player.getAbsorptionAmount() > 0 ? String.format(" (+%.0f)", player.getAbsorptionAmount()) : ""));
			case FOOD -> List.of(String.format("Głód: %d  Sytość: %.1f",
					player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel()));
			case XP -> List.of("Poziom " + player.experienceLevel + " (" + (int) (player.experienceProgress * 100) + "%)");
			case ELYTRA -> {
				ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
				yield List.of(!chest.is(Items.ELYTRA) ? "Brak elytry" : String.format("Elytra: %d  %.0f bl/s",
						chest.getMaxDamage() - chest.getDamageValue(), player.getDeltaMovement().length() * 20));
			}
			case HELD_COUNT -> {
				ItemStack held = player.getMainHandItem();
				yield List.of("W sumie: " + (held.isEmpty() ? 0 : count(player, s -> s.is(held.getItem()))));
			}
			case PEARLS -> List.of("Perły: " + count(player, s -> s.is(Items.ENDER_PEARL)));
			case APPLES -> List.of("Jabłka: " + count(player, s -> s.is(Items.GOLDEN_APPLE))
					+ " | zaklęte: " + count(player, s -> s.is(Items.ENCHANTED_GOLDEN_APPLE)));
			case DATE -> List.of(LocalDate.now().format(DATE));
			case STOPWATCH -> {
				long ms = Features.stopwatch();
				yield List.of(String.format("Stoper: %d:%02d.%d", ms / 60000, ms / 1000 % 60, ms / 100 % 10));
			}
			case CHUNK -> List.of("Chunk: " + (pos.getX() >> 4) + " " + (pos.getZ() >> 4)
					+ " (" + (pos.getX() & 15) + " " + (pos.getZ() & 15) + ")");
			case DEATHS -> List.of("Śmierci: " + Features.deaths);
			case ENTITIES -> {
				int n = 0;
				for (var ignored : mc.level.entitiesForRendering()) n++;
				yield List.of("Byty: " + n);
			}
			case WEATHER -> List.of("Pogoda: " + Features.weather(mc));
			case MOON -> List.of("Księżyc: " + MOONS[(int) Math.floorMod(level.getDayTime() / 24000L, 8L)]);
			default -> List.of(m.label);
		};
	}

	private static int count(LocalPlayer player, Predicate<ItemStack> wanted) {
		int total = 0;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (!stack.isEmpty() && wanted.test(stack)) total += stack.getCount();
		}
		return total;
	}
}
