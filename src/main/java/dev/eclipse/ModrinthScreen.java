package dev.eclipse;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** In-game browser for mods, resource packs and shaders from Modrinth. */
public class ModrinthScreen extends Screen {
	private static final int ROW = 34;
	private static final int TEXT = 0xFFF4F1FF;
	private static final int MUTED = 0xFF9C95B5;

	private final Screen parent;
	private Modrinth.Type type = Modrinth.Type.MOD;
	private List<Modrinth.Project> results = List.of();
	private String status = "";
	private String query = "";
	private int request;
	private boolean busy;
	private boolean loaded;
	private double scroll;
	private int px, py, pw, ph;

	public ModrinthScreen(Screen parent) {
		super(Component.literal("Modrinth"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		pw = Math.min(460, width - 16);
		ph = height - 16;
		px = (width - pw) / 2;
		py = 8;
		EditBox box = new EditBox(font, px + 10, py + 30, pw - 90, 18, Component.literal("Szukaj"));
		box.setMaxLength(60);
		box.setValue(query);
		box.setResponder(value -> query = value);
		addRenderableWidget(box);
		setInitialFocus(box);
		if (!loaded) {
			loaded = true;
			search();
		}
	}

	private void search() {
		int id = ++request;
		String text = query;
		Modrinth.Type wanted = type;
		results = List.of();
		scroll = 0;
		status = "Szukam…";
		CompletableFuture.runAsync(() -> {
			try {
				List<Modrinth.Project> found = Modrinth.search(text, wanted);
				minecraft.execute(() -> {
					if (id != request) return; // an older answer
					results = found;
					status = found.isEmpty() ? "Nic nie znaleziono" : "";
				});
			} catch (Exception e) {
				EclipseClient.LOGGER.warn("Modrinth", e);
				minecraft.execute(() -> status = "Brak połączenia z Modrinth");
			}
		});
	}

	private void toggle(Modrinth.Project project) {
		if (busy) return;
		busy = true;
		Modrinth.Type wanted = type;
		boolean remove = Modrinth.installed(project.id(), wanted) != null;
		status = (remove ? "Usuwam " : "Pobieram ") + project.title() + "…";
		CompletableFuture.runAsync(() -> {
			String message;
			try {
				if (remove) {
					Modrinth.remove(project.id(), wanted);
					message = "Usunięto " + project.title();
				} else {
					int count = Modrinth.install(project.id(), wanted);
					message = count == 0 ? "To już jest zainstalowane" : switch (wanted) {
						case MOD -> "Pobrano pliki: " + count + ". Uruchom grę ponownie";
						case RESOURCEPACK -> "Pobrano. Włącz w Opcje > Paczki zasobów";
						case SHADER -> "Pobrano. Shadery wymagają moda Iris";
					};
				}
			} catch (Exception e) {
				EclipseClient.LOGGER.warn("Modrinth", e);
				message = remove ? "Nie da się usunąć działającego moda. Zamknij grę i usuń go z folderu"
						: "Nie udało się: " + e.getMessage();
			}
			String result = message;
			minecraft.execute(() -> {
				status = result;
				busy = false;
			});
		});
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		if (minecraft.level == null) Background.render(g, width, height);
		else g.fill(0, 0, width, height, 0x80050310);
		Draw.round(g, px, py, pw, ph, 12, 0xF0100D1C);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.render(g, mouseX, mouseY, partialTick);
		Draw.logo(g, px + 10, py + 7, 18);
		Draw.text(g, "Modrinth", px + 34, py + 13, TEXT);
		button(g, mouseX, mouseY, px + pw - 74, py + 29, 64, 20, "Szukaj", true);

		int x = px + 10;
		for (Modrinth.Type t : Modrinth.Type.values()) {
			int w = Draw.width(t.label) + 18;
			button(g, mouseX, mouseY, x, py + 53, w, 18, t.label, t == type);
			x += w + 5;
		}
		button(g, mouseX, mouseY, px + pw - 94, py + 53, 84, 18, "Otwórz folder", false);

		int top = py + 76;
		int bottom = py + ph - 18;
		g.enableScissor(px + 8, top, px + pw - 8, bottom);
		int y = top - (int) scroll;
		for (Modrinth.Project project : results) {
			if (y + ROW > top && y < bottom) {
				Draw.round(g, px + 10, y, pw - 20, ROW - 4, 8, 0xFF1A1630);
				Draw.text(g, Draw.fit(project.title() + "  ·  " + project.author(), pw - 110), px + 18, y + 5, TEXT);
				Draw.text(g, Draw.fit(downloads(project.downloads()) + "  " + project.description(), pw - 110),
						px + 18, y + 17, MUTED);
				boolean installed = Modrinth.installed(project.id(), type) != null;
				button(g, mouseX, mouseY, px + pw - 82, y + 6, 66, 18, installed ? "Usuń" : "Pobierz", !installed);
			}
			y += ROW;
		}
		g.disableScissor();
		Draw.text(g, Draw.fit(status, pw - 20), px + 10, py + ph - 13, Settings.accent());
	}

	private static String downloads(long n) {
		if (n >= 1_000_000) return String.format("%.1f mln", n / 1e6);
		return n >= 1000 ? n / 1000 + " tys." : String.valueOf(n);
	}

	private void button(GuiGraphics g, int mouseX, int mouseY, int x, int y, int w, int h, String label, boolean main) {
		boolean over = Draw.inside(mouseX, mouseY, x, y, w, h);
		int color = main ? Settings.accent() : over ? 0xFF342C55 : 0xFF262040;
		Draw.round(g, x, y, w, h, 7, color);
		Draw.centered(g, label, x + w / 2, y + h / 2 - 4, 0xFFFFFFFF);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) return true;
		if (event.button() != 0) return false;
		double mx = event.x();
		double my = event.y();
		if (Draw.inside(mx, my, px + pw - 74, py + 29, 64, 20)) {
			search();
			return true;
		}
		int x = px + 10;
		for (Modrinth.Type t : Modrinth.Type.values()) {
			int w = Draw.width(t.label) + 18;
			if (Draw.inside(mx, my, x, py + 53, w, 18)) {
				type = t;
				search();
				return true;
			}
			x += w + 5;
		}
		if (Draw.inside(mx, my, px + pw - 94, py + 53, 84, 18)) {
			type.directory().toFile().mkdirs();
			Util.getPlatform().openPath(type.directory());
			return true;
		}
		int top = py + 76;
		if (my < top || my >= py + ph - 18) return false;
		int index = (int) ((my - top + scroll) / ROW);
		if (index >= 0 && index < results.size()
				&& Draw.inside(mx, my, px + pw - 82, top - (int) scroll + index * ROW + 6, 66, 18)) {
			toggle(results.get(index));
			return true;
		}
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
			search();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		scroll = Math.max(0, Math.min(scroll - scrollY * 20, Math.max(0, results.size() * ROW - (ph - 94))));
		return true;
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
