package dev.eclipse.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.eclipse.Cosmetics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves the item in the main hand right before it is drawn. */
@Mixin(ItemInHandRenderer.class)
public class HeldItemMixin {
	@Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"))
	private void eclipse$move(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand,
			float swing, ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector collector, int light,
			CallbackInfo ci) {
		if (hand != InteractionHand.MAIN_HAND || !Cosmetics.moves(stack)) return;
		int[] p = Cosmetics.POSITION;
		pose.translate(p[0] / 100.0F, p[1] / 100.0F, p[2] / 100.0F);
		pose.mulPose(Axis.XP.rotationDegrees(p[4]));
		pose.mulPose(Axis.YP.rotationDegrees(p[5]));
		pose.mulPose(Axis.ZP.rotationDegrees(p[6]));
		float size = p[3] / 100.0F;
		pose.scale(size, size, size);
	}
}
