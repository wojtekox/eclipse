package dev.eclipse;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

/** Our own glowing particles; only this client creates them. */
public final class Particles {
	private static int ticks;

	private Particles() {
	}

	/** Where a particle is at a given age, relative to nothing: world coordinates. */
	private interface Path {
		double[] at(int age);
	}

	private static final class Glow extends SingleQuadParticle {
		private final Path path;
		private final float size;
		private final float turn;
		private final boolean twinkle;

		Glow(ClientLevel level, Path path, TextureAtlasSprite sprite, int life, float size, int color,
				float turn, boolean twinkle) {
			super(level, path.at(0)[0], path.at(0)[1], path.at(0)[2], sprite);
			this.path = path;
			this.size = size;
			this.turn = turn;
			this.twinkle = twinkle;
			this.lifetime = life;
			this.hasPhysics = false;
			this.quadSize = 0;
			this.alpha = 0;
			setColor((color >> 16 & 0xFF) / 255F, (color >> 8 & 0xFF) / 255F, (color & 0xFF) / 255F);
		}

		@Override
		public void tick() {
			xo = x;
			yo = y;
			zo = z;
			oRoll = roll;
			if (++age >= lifetime) {
				remove();
				return;
			}
			double[] p = path.at(age);
			setPos(p[0], p[1], p[2]);
			roll += turn;
			// Grow and appear quickly, then fade away.
			float life = age / (float) lifetime;
			float fade = Math.min(1, Math.min(life * 5, (1 - life) * 2.5F));
			alpha = fade;
			float pulse = twinkle ? 0.75F + 0.35F * (float) Math.sin(age * 0.9) : 1;
			quadSize = size * (0.4F + 0.6F * fade) * pulse;
		}

		@Override
		protected int getLightColor(float partialTick) {
			return 0xF000F0;
		}

		@Override
		protected SingleQuadParticle.Layer getLayer() {
			return SingleQuadParticle.Layer.TRANSLUCENT;
		}
	}

	private static void add(Minecraft mc, Path path, String sprite, int life, float size, int color,
			float turn, boolean twinkle) {
		TextureAtlasSprite texture = mc.getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES)
				.getSprite(Identifier.fromNamespaceAndPath("eclipse", sprite));
		mc.particleEngine.add(new Glow(mc.level, path, texture, life, size * 1.35F, color, turn, twinkle));
	}

	/** Mixes the accent colour with white. */
	private static int tint(float white) {
		int c = Settings.accent();
		int r = (int) ((c >> 16 & 0xFF) * (1 - white) + 255 * white);
		int g = (int) ((c >> 8 & 0xFF) * (1 - white) + 255 * white);
		int b = (int) ((c & 0xFF) * (1 - white) + 255 * white);
		return r << 16 | g << 8 | b;
	}

	public static void tick(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (!Module.PARTICLES.enabled || player == null || mc.level == null || mc.isPaused()
				|| player.isInvisible() || player.isSpectator()) {
			return;
		}
		ticks++;
		RandomSource random = player.getRandom();
		// These shapes sit on the body and would only block the view in first person.
		boolean firstPerson = mc.options.getCameraType().isFirstPerson();
		switch (Settings.PARTICLE_STYLE.index) {
			case 1 -> {
				if (!firstPerson) halo(mc, player);
			}
			case 2 -> {
				if (!firstPerson && ticks % 2 == 0) wings(mc, player);
			}
			case 3 -> {
				if (!firstPerson) spiral(mc, player);
			}
			default -> ambient(mc, player, random, firstPerson);
		}
	}

	private static void halo(Minecraft mc, LocalPlayer player) {
		for (int i = 0; i < 3; i++) {
			double start = ticks * 0.16 + i * Math.PI * 2 / 3;
			add(mc, age -> {
				double a = start + age * 0.02;
				return new double[] {player.getX() + Math.cos(a) * 0.38,
						player.getY() + player.getBbHeight() + 0.16, player.getZ() + Math.sin(a) * 0.38};
			}, "glow", 12, 0.055F, tint(0.35F), 0, false);
		}
		if (ticks % 7 == 0) {
			double a = ticks * 0.16;
			add(mc, age -> new double[] {player.getX() + Math.cos(a) * 0.38,
					player.getY() + player.getBbHeight() + 0.16 + age * 0.012, player.getZ() + Math.sin(a) * 0.38},
					"star", 14, 0.08F, 0xFFFFFF, 0.1F, true);
		}
	}

	private static void wings(Minecraft mc, LocalPlayer player) {
		for (int side = -1; side <= 1; side += 2) {
			for (int row = 0; row < 3; row++) {
				for (int i = 0; i < 9 - row * 2; i++) {
					double u = (i + row * 0.5) / 8.0;
					double out = 0.18 + u * (1.15 - row * 0.15);
					double up = 1.25 + 0.55 * Math.sin(u * 2.3) - row * (0.2 + u * 0.12) - u * u * 0.15;
					int s = side;
					float white = (float) (0.75 * (1 - u));
					add(mc, age -> wingPoint(player, s, u, out, up), "glow", 5, 0.075F - row * 0.012F,
							tint(white), 0, false);
				}
			}
		}
	}

	private static double[] wingPoint(LocalPlayer player, int side, double u, double out, double up) {
		double yaw = Math.toRadians(player.yBodyRot);
		double flap = Math.sin(player.tickCount * 0.14) * 0.3;
		double back = 0.24 + u * (0.25 + flap);
		// Forward is (-sin, cos), to the side is (cos, sin).
		double x = player.getX() + Math.cos(yaw) * out * side + Math.sin(yaw) * back;
		double z = player.getZ() + Math.sin(yaw) * out * side - Math.cos(yaw) * back;
		return new double[] {x, player.getY() + up - (player.isCrouching() ? 0.2 : 0), z};
	}

	private static void spiral(Minecraft mc, LocalPlayer player) {
		for (int i = 0; i < 2; i++) {
			double start = ticks * 0.3 + i * Math.PI;
			double x = player.getX();
			double y = player.getY();
			double z = player.getZ();
			add(mc, age -> {
				double a = start + age * 0.13;
				double r = 0.75 - age * 0.012;
				return new double[] {x + Math.cos(a) * r, y + 0.05 + age * 0.085, z + Math.sin(a) * r};
			}, i == 0 ? "glow" : "star", 24, 0.085F, tint(i == 0 ? 0.1F : 0.6F), 0.12F, i == 1);
		}
	}

	private static void ambient(Minecraft mc, LocalPlayer player, RandomSource random, boolean firstPerson) {
		int style = Settings.PARTICLE_STYLE.index;
		int every = style == 6 ? 5 : 2;
		if (ticks % every != 0) return;
		// In first person they start further away so that the view stays clear.
		double angle = random.nextDouble() * Math.PI * 2;
		double r = (firstPerson ? 1.6 : 0.5) + random.nextDouble() * 1.1;
		double x = player.getX() + Math.cos(angle) * r;
		double z = player.getZ() + Math.sin(angle) * r;
		boolean falls = style == 4 || style == 5;
		double y = player.getY() + (falls ? 1.6 + random.nextDouble() * 1.2 : random.nextDouble() * 2.0);
		double phase = random.nextDouble() * 6;
		double speed = falls ? -0.028 : style == 6 ? 0.022 : 0.006;
		double sway = style == 4 ? 0.22 : 0.07;
		Path path = age -> new double[] {x + Math.sin(phase + age * 0.11) * sway, y + age * speed,
				z + Math.cos(phase + age * 0.09) * sway};
		float turn = style == 4 ? 0.14F : style == 5 ? 0.04F : 0;
		switch (style) {
			case 4 -> add(mc, path, "petal", 55, 0.09F, random.nextBoolean() ? 0xFFB3D4 : 0xFF8CBE, turn, false);
			case 5 -> add(mc, path, "flake", 55, 0.08F, 0xEAF6FF, turn, false);
			case 6 -> add(mc, path, "heart", 35, 0.11F, random.nextBoolean() ? 0xFF5C8A : 0xFF9BC0, 0, false);
			default -> add(mc, path, "star", 30, 0.08F + random.nextFloat() * 0.06F,
					tint(random.nextFloat()), 0.03F, true);
		}
	}
}
