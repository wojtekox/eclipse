package dev.eclipse.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eclipse.Module;
import dev.eclipse.Settings;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves the fire overlay down. */
@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectMixin {
	@Inject(method = "renderFire", at = @At("HEAD"))
	private static void eclipse$lower(PoseStack pose, MultiBufferSource source, TextureAtlasSprite sprite, CallbackInfo ci) {
		pose.pushPose();
		if (Module.LOW_FIRE.enabled) pose.translate(0.0F, -0.15F * (Settings.FIRE.index + 1), 0.0F);
	}

	@Inject(method = "renderFire", at = @At("RETURN"))
	private static void eclipse$restore(PoseStack pose, MultiBufferSource source, TextureAtlasSprite sprite, CallbackInfo ci) {
		pose.popPose();
	}
}
