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

		LocalPlayer player = mc.player;
		if (player == null) return;

		boolean isDead = player.isDeadOrDying();
		if (isDead && !dead && Module.DEATH_COORDS.enabled) {
			BlockPos p = player.blockPosition();
			player.displayClientMessage(Component.literal(
					"§d[Eclipse]§r Zginąłeś na: " + p.getX() + " " + p.getY() + " " + p.getZ()), false);
		}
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
