package dev.eclipse.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.eclipse.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GuiGraphics.class)
public class GuiGraphicsMixin {
	@ModifyVariable(method = "blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 4)
	private int eclipse$sprite(int color, RenderPipeline pipeline, Identifier id, int x, int y, int w, int h, int original) {
		return Theme.tint(id, color);
	}

	@ModifyVariable(method = "blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIIII)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 8)
	private int eclipse$spritePart(int color, RenderPipeline pipeline, Identifier id, int textureW, int textureH,
			int u, int v, int x, int y, int w, int h, int original) {
		return Theme.tint(id, color);
	}

	@ModifyVariable(method = "innerBlit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIFFFFI)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 4)
	private int eclipse$texture(int color, RenderPipeline pipeline, Identifier id, int x1, int x2, int y1, int y2,
			float u1, float u2, float v1, float v2, int original) {
		return Theme.tint(id, color);
	}

	@ModifyVariable(method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 2)
	private int eclipse$label(int color) {
		return Theme.text(color);
	}
}
