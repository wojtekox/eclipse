package dev.eclipse;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The Eclipse main menu. */
public class EclipseTitleScreen extends Screen {
	/** Set by the "classic menu" link, lasts until the game is closed. */
	public static boolean classic;
	private static final int BUTTON_W = 200;
	private static final int BUTTON_H = 22;

	private record Entry(String label, Runnable action) {
	}

	private final List<Entry> entries = List.of(
			new Entry("Tryb jednoosobowy", () -> minecraft.setScreen(new SelectWorldScreen(this))),
			new Entry("Tryb wieloosobowy", () -> {
				if (minecraft.allowsMultiplayer()) minecraft.setScreen(new JoinMultiplayerScreen(this));
			}),
			new Entry("Opcje", () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options))),
			new Entry("Modrinth", () -> minecraft.setScreen(new ModrinthScreen(this))),
			new Entry("Eclipse", () -> minecraft.setScreen(new MenuScreen())),
			new Entry("Wyjdź z gry", () -> minecraft.stop()));
	private final float[] hover = new float[entries.size()];
	private final long opened = System.currentTimeMillis();

	public EclipseTitleScreen() {
		super(Component.literal("Eclipse"));
	}

	private int buttonY(int index) {
		return height / 2 - 40 + index * (BUTTON_H + 4);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		Background.render(g, width, height);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.render(g, mouseX, mouseY, partialTick);
		float t = Math.min(1F, (System.currentTimeMillis() - opened) / 450F);
		int slide = (int) (24 * Math.pow(1 - t, 3));
		int accent = Settings.accent();

		int logo = Math.max(32, Math.min(72, height / 2 - 80));
		Draw.logo(g, width / 2 - logo / 2, buttonY(0) - logo - 26 - slide, logo);
		Draw.centered(g, "E C L I P S E", width / 2, buttonY(0) - 20 - slide, 0xFFF4F1FF);

		for (int i = 0; i < entries.size(); i++) {
			int x = width / 2 - BUTTON_W / 2;
			int y = buttonY(i) + slide * (i + 1) / 2;
			boolean over = Draw.inside(mouseX, mouseY, x, buttonY(i), BUTTON_W, BUTTON_H);
			hover[i] += ((over ? 1 : 0) - hover[i]) * 0.25F;
			float grow = hover[i] * 4;
			Draw.round(g, x - grow - 1, y - 1, BUTTON_W + grow * 2 + 2, BUTTON_H + 2, 10,
					over ? accent : 0x60766AA8);
			Draw.round(g, x - grow, y, BUTTON_W + grow * 2, BUTTON_H, 9, over ? 0xF02E2454 : 0xD8100D1C);
			Draw.centered(g, entries.get(i).label(), width / 2, y + 7, over ? 0xFFFFFFFF : 0xFFCFC9E4);
		}

		Draw.text(g, "Minecraft 1.21.11 · Eclipse", 6, height - 12, 0xFF8A83A6);
		Draw.text(g, "Klasyczne menu", width - Draw.width("Klasyczne menu") - 6, height - 12, 0xFF8A83A6);
		Draw.text(g, "Copyright Mojang AB. Do not distribute!", 6, height - 23, 0xFF8A83A6);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() != 0) return false;
		for (int i = 0; i < entries.size(); i++) {
			if (Draw.inside(event.x(), event.y(), width / 2 - BUTTON_W / 2, buttonY(i), BUTTON_W, BUTTON_H)) {
				entries.get(i).action().run();
				return true;
			}
		}
		int w = Draw.width("Klasyczne menu");
		if (Draw.inside(event.x(), event.y(), width - w - 6, height - 14, w, 12)) {
			classic = true;
			minecraft.setScreen(new TitleScreen());
			return true;
		}
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}
}
