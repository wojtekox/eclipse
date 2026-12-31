package dev.eclipse.mixin;

import dev.eclipse.Draw;
import dev.eclipse.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.player.Player;

/** Puts the logo above your own head. */
@Mixin(Player.class)
public class PlayerNameMixin {
	@Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
	private void eclipse$badge(CallbackInfoReturnable<Component> cir) {
		if (Module.NICK_LOGO.enabled && (Object) this == Minecraft.getInstance().player) {
			cir.setReturnValue(Component.empty().append(Draw.badge()).append(" ").append(cir.getReturnValue()));
		}
	}
}
