package dev.eclipse.mixin;

import dev.eclipse.Cosmetics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Swaps the model of swords that you hold or have in your inventory. */
@Mixin(ItemModelResolver.class)
public class SwordSkinMixin {
	@Redirect(method = "appendItemLayers", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
	private Object eclipse$skin(ItemStack stack, DataComponentType<?> type, ItemStackRenderState state,
			ItemStack same, ItemDisplayContext context, Level level, ItemOwner owner, int seed) {
		if (owner != null && owner == Minecraft.getInstance().player) {
			Object skin = Cosmetics.swordModel(stack);
			if (skin != null) return skin;
		}
		return stack.get(type);
	}
}
