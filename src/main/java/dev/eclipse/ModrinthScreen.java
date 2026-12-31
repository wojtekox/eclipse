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
import java.util.Set;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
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
	private boolean showInstalled;
	private boolean restartNeeded;
	private Set<String> updates = Set.of();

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
		showInstalled = false;
		updates = Set.of();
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

	private interface Job {
		String run() throws Exception;
	}

	private void background(String waiting, Job job) {
		if (busy) return;
		busy = true;
		status = waiting;
		CompletableFuture.runAsync(() -> {
			String message;
			try {
				message = job.run();
			} catch (Exception e) {
				EclipseClient.LOGGER.warn("Modrinth", e);
				message = "Nie udało się: " + e.getMessage();
			}
			String result = message;
			minecraft.execute(() -> {
				status = result;
				busy = false;
				if (showInstalled) results = Modrinth.installedProjects(type);
			});
		});
	}

	private void act(Modrinth.Project project) {
		Modrinth.Type wanted = type;
		boolean installed = Modrinth.installed(project.id(), wanted) != null;
		if (installed && updates.contains(project.id())) {
			background("Aktualizuję " + project.title() + "…", () -> {
				Modrinth.update(project, wanted);
				updates.remove(project.id());
				if (wanted == Modrinth.Type.MOD) restartNeeded = true;
				return "Zaktualizowano " + project.title();
			});
		} else if (installed) {
			background("Usuwam " + project.title() + "…", () -> {
				boolean now = Modrinth.remove(project.id(), wanted);
				if (wanted == Modrinth.Type.MOD) restartNeeded = true;
				return now ? "Usunięto " + project.title() : "Zniknie po zamknięciu gry";
			});
		} else {
			background("Pobieram " + project.title() + "…", () -> {
				int count = Modrinth.install(project, wanted);
				if (count == 0) return "To już jest zainstalowane";
				if (wanted == Modrinth.Type.MOD) restartNeeded = true;
				return switch (wanted) {
					case MOD -> "Pobrano pliki: " + count + ". Uruchom grę ponownie";
					case RESOURCEPACK -> "Pobrano. Włącz w Opcje > Paczki zasobów";
					case SHADER -> "Pobrano. Shadery wymagają moda Iris";
				};
			});
		}
	}

	private void showInstalled() {
		showInstalled = true;
		request++;
		scroll = 0;
		updates = Set.of();
		results = Modrinth.installedProjects(type);
		status = results.isEmpty() ? "Nic tu jeszcze nie pobrano" : "";
		Modrinth.Type wanted = type;
		if (!results.isEmpty()) {
			background("Sprawdzam aktualizacje…", () -> {
				Set<String> found = Modrinth.updates(wanted);
				minecraft.execute(() -> updates = found);
				return found.isEmpty() ? "Wszystko aktualne" : "Dostępne aktualizacje: " + found.size();
			});
		}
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
		button(g, mouseX, mouseY, x, py + 53, Draw.width("Pobrane") + 18, 18, "Pobrane", showInstalled);
		button(g, mouseX, mouseY, px + pw - 84, py + 7, 74, 18, "Folder", false);
		if (restartNeeded) button(g, mouseX, mouseY, px + pw - 214, py + 7, 124, 18, "Uruchom ponownie", true);

		int top = py + 76;
		int bottom = py + ph - 18;
		g.enableScissor(px + 8, top, px + pw - 8, bottom);
		int y = top - (int) scroll;
		for (Modrinth.Project project : results) {
			if (y + ROW > top && y < bottom) {
				Draw.round(g, px + 10, y, pw - 20, ROW - 4, 8, 0xFF1A1630);
				Identifier icon = Icons.get(project.id(), project.icon());
				if (icon != null) {
					g.blit(RenderPipelines.GUI_TEXTURED, icon, px + 14, y + 3, 0, 0, 24, 24,
							Icons.SIZE, Icons.SIZE, Icons.SIZE, Icons.SIZE);
				} else {
					Draw.round(g, px + 14, y + 3, 24, 24, 6, 0xFF2E2750);
					Draw.centered(g, project.title().substring(0, 1).toUpperCase(), px + 26, y + 11, TEXT);
				}
				String title = project.author().isEmpty() ? project.title() : project.title() + "  ·  " + project.author();
				String detail = project.downloads() < 0 ? project.description()
						: downloads(project.downloads()) + "  " + project.description();
				Draw.text(g, Draw.fit(title, pw - 140), px + 44, y + 5, TEXT);
				Draw.text(g, Draw.fit(detail, pw - 140), px + 44, y + 17, MUTED);
				boolean installed = Modrinth.installed(project.id(), type) != null;
				String action = !installed ? "Pobierz" : updates.contains(project.id()) ? "Aktualizuj" : "Usuń";
				button(g, mouseX, mouseY, px + pw - 86, y + 6, 70, 18, action, !action.equals("Usuń"));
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
				if (showInstalled) showInstalled();
				else search();
				return true;
			}
			x += w + 5;
		}
		if (Draw.inside(mx, my, x, py + 53, Draw.width("Pobrane") + 18, 18)) {
			showInstalled();
			return true;
		}
		if (Draw.inside(mx, my, px + pw - 84, py + 7, 74, 18)) {
			type.directory().toFile().mkdirs();
			Util.getPlatform().openPath(type.directory());
			return true;
		}
		if (restartNeeded && !busy && Draw.inside(mx, my, px + pw - 214, py + 7, 124, 18)) {
			if (!Restart.now()) status = "Nie udało się. Zamknij grę i uruchom z launchera";
			return true;
		}
		int top = py + 76;
		if (my < top || my >= py + ph - 18) return false;
		int index = (int) ((my - top + scroll) / ROW);
		if (index >= 0 && index < results.size()
				&& Draw.inside(mx, my, px + pw - 86, top - (int) scroll + index * ROW + 6, 70, 18)) {
			act(results.get(index));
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
