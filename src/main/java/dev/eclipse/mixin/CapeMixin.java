package dev.eclipse.mixin;

import dev.eclipse.Cosmetics;
import dev.eclipse.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives your own player the chosen cape (and matching elytra). */
@Mixin(AbstractClientPlayer.class)
public class CapeMixin {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void eclipse$cape(CallbackInfoReturnable<PlayerSkin> cir) {
		if (!Module.CAPE.enabled || (Object) this != Minecraft.getInstance().player) return;
		PlayerSkin skin = cir.getReturnValue();
		ClientAsset.Texture cape = Cosmetics.cape();
		cir.setReturnValue(new PlayerSkin(skin.body(), cape, cape, skin.model(), skin.secure()));
	}
}
