package dev.eclipse;

import com.google.gson.JsonPrimitive;
import dev.eclipse.mixin.OptionInstanceAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Everything that is updated once per tick. */
public final class Features {
	private static final double BRIGHT = 15.0;
	private static final EquipmentSlot[] WATCHED = {
			EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD,
			EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};
	private static boolean sprinting;
	private static boolean dead;
	private static boolean hitboxes;
	private static int warningCooldown;
	public static int deaths;
	private static int alertCooldown;
	private static boolean wasFull;
	private static long nextBreak = System.currentTimeMillis() + 3_600_000;
	private static long watchStart;
	private static long watchTotal;
	private static boolean overridingWeather;
	private static float realRain;
	private static float realThunder;

	/** Start, stop, reset with one key. */
	public static void pressStopwatch() {
		if (watchStart != 0) {
			watchTotal += System.currentTimeMillis() - watchStart;
			watchStart = 0;
		} else if (watchTotal != 0) {
			watchTotal = 0;
		} else {
			watchStart = System.currentTimeMillis();
		}
	}

	public static long stopwatch() {
		return watchTotal + (watchStart == 0 ? 0 : System.currentTimeMillis() - watchStart);
	}

	public static String weather(Minecraft mc) {
		float rain = overridingWeather ? realRain : mc.level.getRainLevel(1);
		float thunder = overridingWeather ? realThunder : mc.level.getThunderLevel(1);
		return thunder > 0.5F ? "burza" : rain > 0.2F ? "deszcz" : "czysto";
	}

	private static void weatherOverride(Minecraft mc) {
		if (mc.level == null) {
			overridingWeather = false;
			return;
		}
		if (Module.CLEAR_WEATHER.enabled) {
			float rain = mc.level.getRainLevel(1);
			float thunder = mc.level.getThunderLevel(1);
			// A value other than zero means that the server has sent new weather.
			if (!overridingWeather || rain > 0) realRain = rain;
			if (!overridingWeather || thunder > 0) realThunder = thunder;
			overridingWeather = true;
			mc.level.setRainLevel(0);
			mc.level.setThunderLevel(0);
		} else if (overridingWeather) {
			overridingWeather = false;
			mc.level.setRainLevel(realRain);
			mc.level.setThunderLevel(realThunder);
		}
	}

	private static void alerts(LocalPlayer player) {
		boolean full = player.getInventory().getFreeSlot() == -1;
		if (Module.FULL_INVENTORY.enabled && full && !wasFull) alert(player, "§eEkwipunek jest pełny");
		wasFull = full;
		if (Module.BREAK_REMINDER.enabled && System.currentTimeMillis() > nextBreak) {
			player.displayClientMessage(Component.literal("§d[Eclipse]§r Grasz już długo, zrób krótką przerwę."), false);
			nextBreak = System.currentTimeMillis() + 3_600_000;
		}
		if (alertCooldown > 0) {
			alertCooldown--;
		} else if (Module.HEALTH_WARNING.enabled && !player.isDeadOrDying() && player.getHealth() <= 6) {
			alert(player, "§cMało życia!");
		} else if (Module.HUNGER_WARNING.enabled && player.getFoodData().getFoodLevel() <= 6) {
			alert(player, "§6Zjedz coś");
		}
	}

	private static void alert(LocalPlayer player, String text) {
		player.displayClientMessage(Component.literal(text), true);
		alertCooldown = 100;
	}

	private Features() {
	}

	public static void tick(Minecraft mc) {
		double gamma = mc.options.gamma().get();
		if (Module.FULLBRIGHT.enabled && gamma != BRIGHT) {
			setGamma(mc, BRIGHT);
		} else if (!Module.FULLBRIGHT.enabled && gamma > 1.0) {
			setGamma(mc, 1.0);
		}

		override(Module.NO_HURTCAM, mc.options.damageTiltStrength(), 0.0);
		override(Module.STATIC_FOV, mc.options.fovEffectScale(), 0.0);
		overrideBobbing(mc);

		// Only react when the switch changes, so F3+B keeps working.
		if (Module.HITBOXES.enabled != hitboxes) {
			hitboxes = Module.HITBOXES.enabled;
			if (mc.debugEntries.isCurrentlyEnabled(DebugScreenEntries.ENTITY_HITBOXES) != hitboxes) {
				mc.debugEntries.toggleStatus(DebugScreenEntries.ENTITY_HITBOXES);
			}
		}

		// If the vanilla option is set to "toggle", leave the sprint key alone.
		boolean want = Module.SPRINT.enabled && mc.player != null && mc.screen == null
				&& !mc.options.toggleSprint().get() && mc.options.keyUp.isDown();
		if (want) {
			mc.options.keySprint.setDown(true);
		} else if (sprinting) {
			mc.options.keySprint.setDown(false);
		}
		sprinting = want;

		weatherOverride(mc);

		LocalPlayer player = mc.player;
		if (player == null) return;
		alerts(player);

		boolean isDead = player.isDeadOrDying();
		if (isDead && !dead && Module.DEATH_COORDS.enabled) {
			BlockPos p = player.blockPosition();
			player.displayClientMessage(Component.literal(
					"§d[Eclipse]§r Zginąłeś na: " + p.getX() + " " + p.getY() + " " + p.getZ()), false);
		}
		if (isDead && !dead) deaths++;
		dead = isDead;

		if (warningCooldown > 0) warningCooldown--;
		if (Module.DURABILITY_WARNING.enabled && warningCooldown == 0) {
			for (EquipmentSlot slot : WATCHED) {
				ItemStack stack = player.getItemBySlot(slot);
				if (stack.isDamageableItem() && (stack.getMaxDamage() - stack.getDamageValue()) * 20 < stack.getMaxDamage()) {
					player.displayClientMessage(Component.literal("§cUwaga, zaraz pęknie: ").append(stack.getHoverName()), true);
					warningCooldown = 100;
					break;
				}
			}
		}
	}

	/** Forces a slider to a value while the module is on, then puts the old one back. */
	private static void override(Module module, OptionInstance<Double> option, double forced) {
		String key = module.name();
		if (module.enabled) {
			if (!Config.vanilla.has(key)) {
				Config.vanilla.add(key, new JsonPrimitive(option.get()));
				Config.save();
			}
			if (option.get() != forced) option.set(forced);
		} else if (Config.vanilla.has(key)) {
			option.set(Config.vanilla.remove(key).getAsDouble());
			Config.save();
		}
	}

	private static void overrideBobbing(Minecraft mc) {
		String key = Module.NO_BOBBING.name();
		OptionInstance<Boolean> option = mc.options.bobView();
		if (Module.NO_BOBBING.enabled) {
			if (!Config.vanilla.has(key)) {
				Config.vanilla.add(key, new JsonPrimitive(option.get()));
				Config.save();
			}
			if (option.get()) option.set(false);
		} else if (Config.vanilla.has(key)) {
			option.set(Config.vanilla.remove(key).getAsBoolean());
			Config.save();
		}
	}

	/** Bypasses the 0..1 limit of the brightness slider. */
	@SuppressWarnings("unchecked")
	public static void setGamma(Minecraft mc, double value) {
		((OptionInstanceAccessor<Double>) (Object) mc.options.gamma()).eclipse$setValue(value);
	}
}
