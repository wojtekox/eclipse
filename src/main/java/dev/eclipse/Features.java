package dev.eclipse;

import dev.eclipse.mixin.OptionInstanceAccessor;
import net.minecraft.client.Minecraft;

/** Fullbright and toggle sprint, updated every tick. */
public final class Features {
	private static final double BRIGHT = 15.0;
	private static boolean sprinting;

	private Features() {
	}

	public static void tick(Minecraft mc) {
		double gamma = mc.options.gamma().get();
		if (Module.FULLBRIGHT.enabled && gamma != BRIGHT) {
			setGamma(mc, BRIGHT);
		} else if (!Module.FULLBRIGHT.enabled && gamma > 1.0) {
			setGamma(mc, 1.0);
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
	}

	/** Bypasses the 0..1 limit of the brightness slider. */
	@SuppressWarnings("unchecked")
	public static void setGamma(Minecraft mc, double value) {
		((OptionInstanceAccessor<Double>) (Object) mc.options.gamma()).eclipse$setValue(value);
	}
}
