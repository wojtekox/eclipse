package dev.eclipse;

import dev.eclipse.mixin.OverlayTextureAccessor;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

/** Reach and combo counters, and the colour of the damage flash. */
public final class Combat {
	public static double reach = -1;
	public static int combo;
	private static long lastHit;
	private static int lastHurtTime;
	private static int appliedColor = 0xFF0000;

	private Combat() {
	}

	public static void register() {
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() && entity instanceof LivingEntity living && living.hurtTime == 0) {
				reach = Math.sqrt(living.getBoundingBox().distanceToSqr(player.getEyePosition()));
				combo++;
				lastHit = System.currentTimeMillis();
			}
			return InteractionResult.PASS;
		});
	}

	public static void tick(Minecraft mc) {
		if (Settings.hitColor() != appliedColor) recolor(mc, Settings.hitColor());
		if (mc.player == null) return;
		boolean hurt = mc.player.hurtTime > lastHurtTime;
		lastHurtTime = mc.player.hurtTime;
		if (hurt || System.currentTimeMillis() - lastHit > 3000) combo = 0;
	}

	/** The upper half of the overlay texture is what entities flash with. */
	private static void recolor(Minecraft mc, int rgb) {
		var texture = ((OverlayTextureAccessor) mc.gameRenderer.overlayTexture()).eclipse$texture();
		var pixels = texture.getPixels();
		if (pixels == null) return;
		for (int y = 0; y < 8; y++) {
			for (int x = 0; x < 16; x++) pixels.setPixel(x, y, 0xB2000000 | rgb);
		}
		texture.upload();
		appliedColor = rgb;
	}
}
