package dev.eclipse;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.win32.StdCallLibrary;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/**
 * Login-free Spotify support for Windows: the song comes from the title of the
 * Spotify window, and control uses the keyboard's media keys.
 */
public final class Spotify {
	public static final int NEXT = 0xB0;
	public static final int PREVIOUS = 0xB1;
	public static final int PLAY_PAUSE = 0xB3;
	private static final boolean WINDOWS = System.getProperty("os.name").toLowerCase().contains("win");

	private static volatile String title = "Spotify";
	private static volatile String artist = "Nie uruchomiono";
	private static volatile boolean playing;
	private static Thread thread;
	private static volatile long lastUsed;
	private static Process timeline;
	private static volatile long timelinePosition;
	private static volatile long timelineDuration;
	private static volatile long timelineStamp;
	private static volatile boolean timelinePlaying;

	private interface User32 extends StdCallLibrary {
		interface WindowCallback extends StdCallCallback {
			boolean callback(Pointer window, Pointer data);
		}

		boolean EnumWindows(WindowCallback callback, Pointer data);

		int GetWindowThreadProcessId(Pointer window, IntByReference processId);

		int GetWindowTextW(Pointer window, char[] text, int max);

		void keybd_event(byte key, byte scan, int flags, Pointer extra);
	}

	private static final class Api {
		static final User32 USER32 = Native.load("user32", User32.class);
	}

	private Spotify() {
	}

	public static String title() {
		watch();
		return title;
	}

	public static String artist() {
		watch();
		return artist;
	}

	public static boolean playing() {
		return playing;
	}

	/** Length of the song in milliseconds, 0 when Windows does not tell. */
	public static long duration() {
		watch();
		return timelineDuration;
	}

	public static long position() {
		long at = timelinePosition + (timelinePlaying ? System.currentTimeMillis() - timelineStamp : 0);
		return Math.max(0, Math.min(at, timelineDuration));
	}

	/**
	 * Windows knows the position of the song; a small hidden PowerShell script
	 * prints it once a second and ends together with the game.
	 */
	private static synchronized void startTimeline() {
		if (timeline != null) return;
		try (var script = Spotify.class.getResourceAsStream("/assets/eclipse/spotify.ps1")) {
			if (script == null) return;
			String code = new String(script.readAllBytes(), StandardCharsets.UTF_8)
					.replace("__PID__", Long.toString(ProcessHandle.current().pid()));
			Process process = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", code)
					.redirectError(ProcessBuilder.Redirect.DISCARD).start();
			timeline = process;
			Thread reader = new Thread(() -> {
				try (var lines = process.inputReader(StandardCharsets.UTF_8)) {
					for (String line = lines.readLine(); line != null; line = lines.readLine()) parse(line);
				} catch (IOException e) {
					EclipseClient.LOGGER.debug("Koniec odczytu postepu", e);
				}
				timelineDuration = 0;
			}, "eclipse-spotify-timeline");
			reader.setDaemon(true);
			reader.start();
		} catch (IOException e) {
			EclipseClient.LOGGER.warn("Nie udalo sie odczytac postepu utworu", e);
		}
	}

	private static synchronized void stopTimeline() {
		if (timeline == null) return;
		timeline.destroy();
		timeline = null;
		timelineDuration = 0;
	}

	private static void parse(String line) {
		String[] parts = line.split(";");
		if (parts.length != 4) {
			timelineDuration = 0;
			return;
		}
		try {
			timelinePosition = Long.parseLong(parts[0]);
			timelinePlaying = parts[2].equals("Playing");
			timelineStamp = System.currentTimeMillis() - Math.max(0, Long.parseLong(parts[3]));
			timelineDuration = Long.parseLong(parts[1]);
		} catch (NumberFormatException e) {
			timelineDuration = 0;
		}
	}

	public static void press(int key) {
		if (!WINDOWS) return;
		try {
			Api.USER32.keybd_event((byte) key, (byte) 0, 1, null);
			Api.USER32.keybd_event((byte) key, (byte) 0, 3, null);
		} catch (RuntimeException | LinkageError e) {
			EclipseClient.LOGGER.warn("Klawisze multimedialne niedostepne", e);
		}
	}

	/** Starts the background reader on first use; it idles when nothing asks for the song. */
	private static synchronized void watch() {
		lastUsed = System.currentTimeMillis();
		if (thread != null) return;
		if (!WINDOWS) {
			artist = "Tylko na Windows";
			return;
		}
		thread = new Thread(() -> {
			while (true) {
				try {
					if (System.currentTimeMillis() - lastUsed < 5000) {
						read();
						startTimeline();
					} else {
						stopTimeline();
					}
					Thread.sleep(1500);
				} catch (InterruptedException e) {
					return;
				} catch (RuntimeException | LinkageError e) {
					EclipseClient.LOGGER.warn("Nie udalo sie odczytac Spotify", e);
					artist = "Niedostępne";
					return;
				}
			}
		}, "eclipse-spotify");
		thread.setDaemon(true);
		thread.start();
	}

	private static void read() {
		Set<Integer> processes = new HashSet<>();
		ProcessHandle.allProcesses().forEach(p -> {
			if (p.info().command().map(c -> c.toLowerCase().endsWith("spotify.exe")).orElse(false)) {
				processes.add((int) p.pid());
			}
		});
		String[] song = new String[1];
		boolean[] open = new boolean[1];
		if (!processes.isEmpty()) {
			Api.USER32.EnumWindows((window, data) -> {
				IntByReference id = new IntByReference();
				Api.USER32.GetWindowThreadProcessId(window, id);
				if (!processes.contains(id.getValue())) return true;
				char[] buffer = new char[512];
				int length = Api.USER32.GetWindowTextW(window, buffer, buffer.length);
				String text = new String(buffer, 0, Math.max(0, length));
				if (text.contains(" - ")) song[0] = text;
				else if (text.startsWith("Spotify")) open[0] = true;
				return true;
			}, null);
		}
		playing = song[0] != null;
		if (playing) {
			int split = song[0].indexOf(" - ");
			artist = song[0].substring(0, split);
			title = song[0].substring(split + 3);
		} else {
			title = "Spotify";
			artist = open[0] ? "Pauza" : "Nie uruchomiono";
		}
	}
}
