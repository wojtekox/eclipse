package dev.eclipse;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Separate process: waits for the game to exit, deletes replaced mod files and
 * optionally starts the game again. The command arrives on stdin so that the
 * login token is never written to disk. Must not use any Minecraft classes.
 */
public final class Restarter {
	private Restarter() {
	}

	public static void main(String[] args) throws Exception {
		BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
		List<String> delete = new ArrayList<>();
		for (int i = Integer.parseInt(in.readLine()); i > 0; i--) delete.add(in.readLine());
		List<String> command = new ArrayList<>();
		for (String line = in.readLine(); line != null; line = in.readLine()) command.add(line);

		var parent = ProcessHandle.of(Long.parseLong(args[0]));
		if (parent.isPresent()) parent.get().onExit().get();

		for (String file : delete) {
			for (int attempt = 0; attempt < 20; attempt++) {
				try {
					Files.deleteIfExists(Path.of(file));
					break;
				} catch (IOException e) {
					Thread.sleep(250);
				}
			}
		}
		if (!command.isEmpty()) {
			new ProcessBuilder(command)
					.redirectOutput(ProcessBuilder.Redirect.DISCARD)
					.redirectError(ProcessBuilder.Redirect.DISCARD)
					.start();
		}
	}
}
