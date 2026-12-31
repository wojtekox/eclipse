package dev.eclipse;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EclipseClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("eclipse");
	public static KeyMapping zoomKey;

	@Override
	public void onInitializeClient() {
		Config.load();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("eclipse", "main"));
		KeyMapping menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.eclipse.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
		zoomKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.eclipse.zoom", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, category));

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("eclipse", "hud"),
				(graphics, delta) -> Hud.renderAll(graphics));
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (graphics, delta) -> {
			if (Module.CROSSHAIR.enabled) Crosshair.render(graphics);
			else vanilla.render(graphics, delta);
		});

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (menuKey.consumeClick()) {
				if (mc.screen == null) mc.setScreen(new MenuScreen());
			}
			Features.tick(mc);
		});

		// Never leave the unlocked brightness in options.txt.
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
			if (mc.options.gamma().get() > 1.0) {
				Features.setGamma(mc, 1.0);
				mc.options.save();
			}
		});
	}
}
