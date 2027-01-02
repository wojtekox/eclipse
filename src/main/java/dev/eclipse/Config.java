package dev.eclipse;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Saves settings to config/eclipse.json. */
public final class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("eclipse.json");
	/** Vanilla option values from before a module overrode them. */
	public static JsonObject vanilla = new JsonObject();

	private Config() {
	}

	private static JsonObject profiles = new JsonObject();

	public static void load() {
		if (!Files.exists(FILE)) return;
		try {
			JsonObject root = GSON.fromJson(Files.readString(FILE), JsonObject.class);
			apply(root);
			if (root.has("vanilla")) vanilla = root.getAsJsonObject("vanilla");
			if (root.has("profiles")) profiles = root.getAsJsonObject("profiles");
		} catch (IOException | RuntimeException e) {
			EclipseClient.LOGGER.warn("Nie udalo sie wczytac konfiguracji", e);
		}
	}

	private static void apply(JsonObject root) {
		for (Module m : Module.values()) {
			JsonObject o = root.getAsJsonObject(m.name());
			if (o == null) continue;
			m.enabled = o.get("enabled").getAsBoolean();
			m.x = o.get("x").getAsInt();
			m.y = o.get("y").getAsInt();
			m.scale = choice(o, "scale", Style.NORMAL_SCALE, Style.SCALES.length);
			m.color = choice(o, "color", 0, Style.COLOR_NAMES.length);
			m.background = choice(o, "background", 0, Style.BACKGROUND_NAMES.length);
			m.bar = choice(o, "bar", 0, Style.BAR_NAMES.length);
		}
		JsonObject settings = root.getAsJsonObject("settings");
		if (settings != null) {
			for (Settings s : Settings.values()) {
				if (settings.has(s.name())) s.index = Math.floorMod(settings.get(s.name()).getAsInt(), s.values.length);
			}
		}
		var position = root.getAsJsonArray("position");
		if (position != null) {
			for (int i = 0; i < Math.min(position.size(), Cosmetics.POSITION.length); i++) {
				Cosmetics.POSITION[i] = position.get(i).getAsInt();
			}
		}
		if (root.has("custom")) Settings.custom = 0xFF000000 | root.get("custom").getAsInt();
	}

	private static int choice(JsonObject o, String key, int fallback, int size) {
		return o.has(key) ? Math.floorMod(o.get(key).getAsInt(), size) : fallback;
	}

	private static JsonObject snapshot() {
		JsonObject root = new JsonObject();
		for (Module m : Module.values()) {
			JsonObject o = new JsonObject();
			o.addProperty("enabled", m.enabled);
			o.addProperty("x", m.x);
			o.addProperty("y", m.y);
			o.addProperty("scale", m.scale);
			o.addProperty("color", m.color);
			o.addProperty("background", m.background);
			o.addProperty("bar", m.bar);
			root.add(m.name(), o);
		}
		JsonObject settings = new JsonObject();
		for (Settings s : Settings.values()) settings.addProperty(s.name(), s.index);
		root.add("settings", settings);
		var position = new com.google.gson.JsonArray();
		for (int value : Cosmetics.POSITION) position.add(value);
		root.add("position", position);
		root.addProperty("custom", Settings.custom);
		return root;
	}

	public static boolean hasProfile(int slot) {
		return profiles.has("p" + slot);
	}

	public static void saveProfile(int slot) {
		profiles.add("p" + slot, snapshot());
		save();
	}

	public static void loadProfile(int slot) {
		if (!hasProfile(slot)) return;
		apply(profiles.getAsJsonObject("p" + slot));
		save();
	}

	public static void save() {
		JsonObject root = snapshot();
		root.add("vanilla", vanilla);
		root.add("profiles", profiles);
		try {
			Files.writeString(FILE, GSON.toJson(root));
		} catch (IOException e) {
			EclipseClient.LOGGER.warn("Nie udalo sie zapisac konfiguracji", e);
		}
	}
}
