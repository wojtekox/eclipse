package dev.eclipse;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Restarts the game and cleans up files that are locked while it runs. */
public final class Restart {
	/** Old files to delete once the game has closed. */
	public static final Set<Path> PENDING = new LinkedHashSet<>();
	private static boolean helperStarted;

	private Restart() {
	}

	private static String java() {
		String windows = System.getProperty("os.name").toLowerCase().contains("win") ? "javaw.exe" : "java";
		return System.getProperty("java.home") + File.separator + "bin" + File.separator + windows;
	}

	private static List<String> gameCommand() {
		List<String> command = new ArrayList<>();
		command.add(java());
		command.addAll(ManagementFactory.getRuntimeMXBean().getInputArguments());
		command.add("-cp");
		command.add(System.getProperty("java.class.path"));
		command.add("net.fabricmc.loader.impl.launch.knot.KnotClient");
		command.addAll(List.of(FabricLoader.getInstance().getLaunchArguments(false)));
		return command;
	}

	private static void startHelper(List<String> command) throws IOException {
		Path jar = FabricLoader.getInstance().getModContainer("eclipse").orElseThrow().getOrigin().getPaths().get(0);
		// Run from a copy, so that the mod file itself stays free to be replaced.
		Path copy = Files.createTempFile("eclipse-restart", ".jar");
		Files.copy(jar, copy, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
		Process process = new ProcessBuilder(java(), "-cp", copy.toString(), "dev.eclipse.Restarter",
				String.valueOf(ProcessHandle.current().pid()))
				.redirectOutput(ProcessBuilder.Redirect.DISCARD)
				.redirectError(ProcessBuilder.Redirect.DISCARD)
				.start();
		try (PrintWriter out = new PrintWriter(process.getOutputStream(), false, StandardCharsets.UTF_8)) {
			out.println(PENDING.size());
			for (Path file : PENDING) out.println(file.toAbsolutePath());
			for (String argument : command) out.println(argument);
		}
		helperStarted = true;
	}

	/** Returns false if the restart could not be prepared; the game then stays open. */
	public static boolean now() {
		try {
			Config.save();
			startHelper(gameCommand());
		} catch (IOException | RuntimeException e) {
			EclipseClient.LOGGER.warn("Nie udalo sie przygotowac restartu", e);
			return false;
		}
		Minecraft.getInstance().stop();
		return true;
	}

	public static void onStopping() {
		if (helperStarted || PENDING.isEmpty()) return;
		try {
			startHelper(List.of());
		} catch (IOException | RuntimeException e) {
			EclipseClient.LOGGER.warn("Nie udalo sie posprzatac starych plikow", e);
		}
	}
}
