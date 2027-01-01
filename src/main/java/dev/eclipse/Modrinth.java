package dev.eclipse;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Talks to the public Modrinth API. All methods block, call them off the game thread. */
public final class Modrinth {
	public static final String GAME_VERSION = "1.21.11";
	private static final String API = "https://api.modrinth.com/v2/";
	private static final HttpClient HTTP = HttpClient.newBuilder()
			.followRedirects(HttpClient.Redirect.NORMAL)
			.connectTimeout(Duration.ofSeconds(15))
			.build();
	private static final Path RECORD = FabricLoader.getInstance().getConfigDir().resolve("eclipse-modrinth.json");

	public enum Type {
		MOD("Mody", "mod", "mods", ".jar"),
		RESOURCEPACK("Paczki zasobów", "resourcepack", "resourcepacks", ".zip"),
		SHADER("Shadery", "shader", "shaderpacks", ".zip");

		public final String label;
		private final String id;
		private final String folder;
		private final String extension;

		Type(String label, String id, String folder, String extension) {
			this.label = label;
			this.id = id;
			this.folder = folder;
			this.extension = extension;
		}

		public Path directory() {
			return FabricLoader.getInstance().getGameDir().resolve(folder);
		}
	}

	public record Project(String id, String title, String author, String description, long downloads, String icon) {
	}

	private Modrinth() {
	}

	private static <T> T send(String url, HttpResponse.BodyHandler<T> handler) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(URI.create(url))
				.header("User-Agent", "wojtekox/eclipse")
				.timeout(Duration.ofSeconds(60))
				.build();
		HttpResponse<T> response = HTTP.send(request, handler);
		if (response.statusCode() != 200) throw new IOException("Modrinth: błąd " + response.statusCode());
		return response.body();
	}

	private static JsonElement get(String path) throws IOException, InterruptedException {
		return JsonParser.parseString(send(API + path, HttpResponse.BodyHandlers.ofString()));
	}

	private static String encode(String text) {
		return URLEncoder.encode(text, StandardCharsets.UTF_8);
	}

	private static String string(JsonObject o, String key) {
		return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : null;
	}

	public static byte[] bytes(String url) throws IOException, InterruptedException {
		return send(url, HttpResponse.BodyHandlers.ofByteArray());
	}

	/** Everything of this type that was installed through the browser. */
	public static List<Project> installedProjects(Type type) {
		List<Project> out = new ArrayList<>();
		JsonObject record = record();
		for (String id : record.keySet()) {
			if (installed(id, type) == null) continue;
			JsonObject entry = record.getAsJsonObject(id);
			String title = string(entry, "title");
			out.add(new Project(id, title != null ? title : entry.get("file").getAsString(), "",
					entry.get("file").getAsString(), -1, string(entry, "icon")));
		}
		return out;
	}

	/** Ids of installed projects that have a newer version. */
	public static Set<String> updates(Type type) throws IOException, InterruptedException {
		Set<String> out = new HashSet<>();
		for (Project project : installedProjects(type)) {
			JsonObject latest = latest(project.id(), type);
			JsonObject entry = record().getAsJsonObject(project.id());
			if (latest == null || entry == null) continue;
			if (!primaryFile(latest).get("filename").getAsString().equals(entry.get("file").getAsString())) {
				out.add(project.id());
			}
		}
		return out;
	}

	public static void update(Project project, Type type) throws Exception {
		JsonObject latest = latest(project.id(), type);
		Path old = installed(project.id(), type);
		if (latest == null || old == null) return;
		download(project.id(), latest, type, project, true);
		Path current = installed(project.id(), type);
		if (current != null && !current.equals(old)) delete(old);
	}

	/** Deletes now, or after the game closes if the file is in use. Returns true if deleted now. */
	private static boolean delete(Path file) {
		try {
			Files.delete(file);
			return true;
		} catch (IOException e) {
			synchronized (Restart.PENDING) {
				Restart.PENDING.add(file);
			}
			return false;
		}
	}

	private static JsonObject latest(String projectId, Type type) throws IOException, InterruptedException {
		String filter = "?game_versions=" + encode("[\"" + GAME_VERSION + "\"]")
				+ (type == Type.MOD ? "&loaders=" + encode("[\"fabric\"]") : "");
		JsonArray versions = get("project/" + encode(projectId) + "/version" + filter).getAsJsonArray();
		for (JsonElement v : versions) {
			if (v.getAsJsonObject().get("version_type").getAsString().equals("release")) return v.getAsJsonObject();
		}
		return versions.isEmpty() ? null : versions.get(0).getAsJsonObject();
	}

	private static JsonObject primaryFile(JsonObject version) {
		JsonArray files = version.getAsJsonArray("files");
		for (JsonElement f : files) {
			if (f.getAsJsonObject().get("primary").getAsBoolean()) return f.getAsJsonObject();
		}
		return files.get(0).getAsJsonObject();
	}

	public static List<Project> search(String query, Type type) throws IOException, InterruptedException {
		String facets = "[[\"project_type:" + type.id + "\"],[\"versions:" + GAME_VERSION + "\"]"
				+ (type == Type.MOD ? ",[\"categories:fabric\"]" : "") + "]";
		JsonObject result = get("search?limit=40&index=" + (query.isBlank() ? "downloads" : "relevance")
				+ "&query=" + encode(query) + "&facets=" + encode(facets)).getAsJsonObject();
		List<Project> out = new ArrayList<>();
		for (JsonElement element : result.getAsJsonArray("hits")) {
			JsonObject hit = element.getAsJsonObject();
			out.add(new Project(hit.get("project_id").getAsString(), hit.get("title").getAsString(),
					hit.get("author").getAsString(), hit.get("description").getAsString(),
					hit.get("downloads").getAsLong(), string(hit, "icon_url")));
		}
		return out;
	}

	private static JsonObject cache;

	/** Read only: copy before changing, then pass to write(). */
	private static synchronized JsonObject record() {
		if (cache != null) return cache;
		cache = new JsonObject();
		try {
			if (Files.exists(RECORD)) cache = JsonParser.parseString(Files.readString(RECORD)).getAsJsonObject();
		} catch (IOException | RuntimeException e) {
			EclipseClient.LOGGER.warn("Nie udalo sie wczytac listy z Modrinth", e);
		}
		return cache;
	}

	private static synchronized void write(JsonObject record) throws IOException {
		Files.writeString(RECORD, record.toString());
		cache = record;
	}

	/** The installed file of a project, or null. */
	public static Path installed(String projectId, Type type) {
		JsonObject entry = record().getAsJsonObject(projectId);
		if (entry == null) return null;
		Path file = type.directory().resolve(entry.get("file").getAsString());
		return Files.exists(file) ? file : null;
	}

	/** Returns false when the file will only disappear after the game closes. */
	public static boolean remove(String projectId, Type type) throws IOException {
		Path file = installed(projectId, type);
		boolean now = file == null || delete(file);
		synchronized (Modrinth.class) {
			JsonObject record = record().deepCopy();
			record.remove(projectId);
			write(record);
		}
		return now;
	}

	/** Downloads a project and, for mods, everything it requires. Returns the number of new files. */
	public static int install(Project project, Type type) throws Exception {
		return install(project.id(), null, type, new HashSet<>(), project);
	}

	private static int install(String projectId, String versionId, Type type, Set<String> seen, Project info)
			throws Exception {
		JsonObject version;
		if (versionId != null) {
			version = get("version/" + encode(versionId)).getAsJsonObject();
			projectId = version.get("project_id").getAsString();
		} else {
			version = latest(projectId, type);
			if (version == null) throw new IOException("Brak wersji dla " + GAME_VERSION);
		}
		if (!seen.add(projectId) || installed(projectId, type) != null) return 0;

		int count = 0;
		if (type == Type.MOD) {
			for (JsonElement element : version.getAsJsonArray("dependencies")) {
				JsonObject dependency = element.getAsJsonObject();
				if (!dependency.get("dependency_type").getAsString().equals("required")) continue;
				String id = string(dependency, "project_id");
				String pinned = string(dependency, "version_id");
				if (id == null && pinned == null) continue;
				// Prefer the newest compatible version over a pinned one.
				count += install(id, id == null ? pinned : null, type, seen, null);
			}
		}
		return count + download(projectId, version, type, info, false);
	}

	private static int download(String projectId, JsonObject version, Type type, Project info, boolean update)
			throws Exception {
		JsonObject file = primaryFile(version);
		String url = file.get("url").getAsString();
		String name = file.get("filename").getAsString();
		// Never let a server choose where the file ends up.
		if (!url.startsWith("https://cdn.modrinth.com/") || name.contains("/") || name.contains("\\")
				|| !name.toLowerCase().endsWith(type.extension)) {
			throw new IOException("Odrzucono podejrzany plik");
		}
		if (info == null) {
			// A dependency: fetch its name and icon for the installed list.
			JsonObject project = get("project/" + encode(projectId)).getAsJsonObject();
			info = new Project(projectId, project.get("title").getAsString(), "", "", 0, string(project, "icon_url"));
		}
		Files.createDirectories(type.directory());
		Path target = type.directory().resolve(name);
		Path temp = Files.createTempFile(type.directory(), "eclipse", ".part");
		try {
			send(url, HttpResponse.BodyHandlers.ofFile(temp));
			String hash = HexFormat.of().formatHex(sha512(temp));
			if (!hash.equals(file.getAsJsonObject("hashes").get("sha512").getAsString())) {
				throw new IOException("Plik uszkodzony, spróbuj ponownie");
			}
			// A mod that already runs (e.g. Fabric API added by hand) must not be added twice.
			if (!update && type == Type.MOD && alreadyLoaded(temp)) return 0;
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
		} finally {
			Files.deleteIfExists(temp);
		}
		synchronized (Modrinth.class) {
			JsonObject record = record().deepCopy();
			JsonObject entry = new JsonObject();
			entry.addProperty("file", name);
			entry.addProperty("title", info.title());
			if (info.icon() != null) entry.addProperty("icon", info.icon());
			record.add(projectId, entry);
			write(record);
		}
		return 1;
	}

	private static boolean alreadyLoaded(Path jar) throws IOException {
		try (ZipFile zip = new ZipFile(jar.toFile())) {
			ZipEntry entry = zip.getEntry("fabric.mod.json");
			if (entry == null) return false;
			try (Reader reader = new InputStreamReader(zip.getInputStream(entry), StandardCharsets.UTF_8)) {
				return FabricLoader.getInstance().isModLoaded(
						JsonParser.parseReader(reader).getAsJsonObject().get("id").getAsString());
			}
		}
	}

	private static byte[] sha512(Path file) throws IOException, NoSuchAlgorithmException {
		return MessageDigest.getInstance("SHA-512").digest(Files.readAllBytes(file));
	}
}
