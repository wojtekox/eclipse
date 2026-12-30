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

	private Config() {
	}

	public static void load() {
		if (!Files.exists(FILE)) return;
		try {
			JsonObject root = GSON.fromJson(Files.readString(FILE), JsonObject.class);
			for (Module m : Module.values()) {
				JsonObject o = root.getAsJsonObject(m.name());
				if (o == null) continue;
				m.enabled = o.get("enabled").getAsBoolean();
				m.x = o.get("x").getAsInt();
				m.y = o.get("y").getAsInt();
			}
		} catch (IOException | RuntimeException e) {
			EclipseClient.LOGGER.warn("Nie udalo sie wczytac konfiguracji", e);
		}
	}

	public static void save() {
		JsonObject root = new JsonObject();
		for (Module m : Module.values()) {
			JsonObject o = new JsonObject();
			o.addProperty("enabled", m.enabled);
			o.addProperty("x", m.x);
			o.addProperty("y", m.y);
			root.add(m.name(), o);
		}
		try {
			Files.writeString(FILE, GSON.toJson(root));
		} catch (IOException e) {
			EclipseClient.LOGGER.warn("Nie udalo sie zapisac konfiguracji", e);
		}
	}
}
