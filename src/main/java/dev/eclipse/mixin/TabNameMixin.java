package dev.eclipse.mixin;

import dev.eclipse.Draw;
import dev.eclipse.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;

/** Puts the logo next to your name on the Tab list. */
@Mixin(PlayerTabOverlay.class)
public class TabNameMixin {
	@Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
	private void eclipse$badge(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
		var player = Minecraft.getInstance().player;
		if (Module.NICK_LOGO.enabled && player != null && info.getProfile().id().equals(player.getUUID())) {
			cir.setReturnValue(Component.empty().append(Draw.badge()).append(" ").append(cir.getReturnValue()));
		}
	}
}
