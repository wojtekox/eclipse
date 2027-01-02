package dev.eclipse;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

/** Capes, particles, sword skins and the place of the held item. Only this client sees them. */
public final class Cosmetics {
	private static final String[] CAPES = {"eclipse", "galaxy", "aurora", "flame"};
	private static final String[] SWORDS = {"eclipse", "amethyst", "fire", "ice"};
	/** x, y, z, size in percent, then the three rotations in degrees. */
	public static final int[] POSITION = {0, 0, 0, 100, 0, 0, 0};
	private static int ticks;

	private Cosmetics() {
	}

	public static ClientAsset.Texture cape() {
		String name = CAPES[Settings.CAPE_STYLE.index];
		return new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath("eclipse", "cape/" + name),
				Identifier.fromNamespaceAndPath("eclipse", "textures/cape/" + name + ".png"));
	}

	/** The model to draw instead of the normal one, or null. */
	public static Identifier swordModel(ItemStack stack) {
		if (!Module.SWORD_SKIN.enabled || !stack.is(ItemTags.SWORDS) || stack.get(DataComponents.ITEM_MODEL) == null) {
			return null;
		}
		return Identifier.fromNamespaceAndPath("eclipse", "sword_" + SWORDS[Settings.SWORD_STYLE.index]);
	}

	public static boolean moves(ItemStack stack) {
		return Module.ITEM_POSITION.enabled && !stack.isEmpty()
				&& (Settings.POSITION_TARGET.index == 1 || stack.is(ItemTags.SWORDS));
	}

	public static void tick(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (!Module.PARTICLES.enabled || player == null || mc.level == null || mc.isPaused()
				|| player.isInvisible() || player.isSpectator()) {
			return;
		}
		ticks++;
		var random = player.getRandom();
		boolean firstPerson = mc.options.getCameraType().isFirstPerson();
		double x = player.getX();
		double y = player.getY();
		double z = player.getZ();
		if (Settings.PARTICLE_STYLE.index == 1) {
			// A ring above the head; in first person it would only be in the way.
			if (firstPerson) return;
			if (ticks % 3 != 0) return;
			double a = ticks * 0.25;
			mc.level.addParticle(ParticleTypes.END_ROD, x + Math.cos(a) * 0.4,
					y + player.getBbHeight() + 0.1, z + Math.sin(a) * 0.4, 0, 0, 0);
			return;
		}
		if (ticks % 3 != 0) return;
		ParticleOptions type = switch (Settings.PARTICLE_STYLE.index) {
			case 2 -> ParticleTypes.SOUL_FIRE_FLAME;
			case 3 -> ParticleTypes.HEART;
			case 4 -> ParticleTypes.PORTAL;
			default -> ParticleTypes.END_ROD;
		};
		double spread = firstPerson ? 1.4 : 0.9;
		mc.level.addParticle(type, x + (random.nextDouble() - 0.5) * spread,
				y + random.nextDouble() * (firstPerson ? 0.3 : 1.8),
				z + (random.nextDouble() - 0.5) * spread, 0, 0.01, 0);
	}
}
