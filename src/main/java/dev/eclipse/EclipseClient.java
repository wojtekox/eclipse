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
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.TitleScreen;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EclipseClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("eclipse");
	public static KeyMapping zoomKey;

	@Override
	public void onInitializeClient() {
		Config.load();

		// Buttons, hotbar, hearts and font. Can be turned off under Options > Resource Packs.
		FabricLoader.getInstance().getModContainer("eclipse").ifPresent(container -> ResourceLoader.registerBuiltinPack(
				Identifier.fromNamespaceAndPath("eclipse", "theme"), container,
				Component.literal("Wygląd Eclipse"), PackActivationType.DEFAULT_ENABLED));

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

		hideable(VanillaHudElements.SCOREBOARD, Module.HIDE_SCOREBOARD);
		hideable(VanillaHudElements.BOSS_BAR, Module.HIDE_BOSSBAR);
		hideable(VanillaHudElements.STATUS_EFFECTS, Module.HIDE_EFFECTS);
		KeyMapping stopwatch = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.eclipse.stopwatch",
				InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));

		// Unbound by default, can be set under Options > Controls.
		KeyMapping[] toggles = new KeyMapping[Module.values().length];
		for (Module m : Module.values()) {
			toggles[m.ordinal()] = KeyBindingHelper.registerKeyBinding(new KeyMapping(
					"key.eclipse.toggle." + m.name().toLowerCase(), InputConstants.Type.KEYSYM,
					InputConstants.UNKNOWN.getValue(), category));
		}
		KeyMapping play = spotifyKey("play", category);
		KeyMapping next = spotifyKey("next", category);
		KeyMapping previous = spotifyKey("previous", category);
		Combat.register();

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			for (Module m : Module.values()) {
				while (toggles[m.ordinal()].consumeClick()) {
					m.enabled = !m.enabled;
					Config.save();
					if (mc.player != null) {
						mc.player.displayClientMessage(Component.literal(m.label + (m.enabled ? ": §aON" : ": §cOFF")), true);
					}
				}
			}
			while (play.consumeClick()) Spotify.press(Spotify.PLAY_PAUSE);
			while (next.consumeClick()) Spotify.press(Spotify.NEXT);
			while (previous.consumeClick()) Spotify.press(Spotify.PREVIOUS);
			while (stopwatch.consumeClick()) Features.pressStopwatch();
			Combat.tick(mc);
			Theme.tick(mc);
			while (menuKey.consumeClick()) {
				if (mc.screen == null) mc.setScreen(new MenuScreen());
			}
			Features.tick(mc);
			Cosmetics.tick(mc);
			if (Module.MENU.enabled && !EclipseTitleScreen.classic && mc.screen != null
					&& mc.screen.getClass() == TitleScreen.class) {
				mc.setScreen(new EclipseTitleScreen());
			}
		});

		ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
			if (screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen) {
				Screens.getButtons(screen).add(new InventoryButton((AbstractContainerScreen<?>) screen));
			}
		});

		// Never leave the unlocked brightness in options.txt.
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
			Restart.onStopping();
			if (mc.options.gamma().get() > 1.0) {
				Features.setGamma(mc, 1.0);
				mc.options.save();
			}
		});
	}

	private static void hideable(Identifier element, Module hidden) {
		HudElementRegistry.replaceElement(element, vanilla -> (graphics, delta) -> {
			if (!hidden.enabled) vanilla.render(graphics, delta);
		});
	}

	private static KeyMapping spotifyKey(String name, KeyMapping.Category category) {
		return KeyBindingHelper.registerKeyBinding(new KeyMapping("key.eclipse.spotify." + name,
				InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));
	}
}
