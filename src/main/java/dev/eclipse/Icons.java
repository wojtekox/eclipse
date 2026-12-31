package dev.eclipse;

import com.mojang.blaze3d.platform.NativeImage;
import com.twelvemonkeys.imageio.plugins.webp.WebPImageReaderSpi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Downloads project icons in the background and turns them into textures. */
public final class Icons {
	public static final int SIZE = 64;
	private static final Map<String, Identifier> READY = new HashMap<>();
	private static final ExecutorService POOL = Executors.newFixedThreadPool(3, task -> {
		Thread thread = new Thread(task, "eclipse-icons");
		thread.setDaemon(true);
		return thread;
	});

	private Icons() {
	}

	/** The texture, or null while it is loading or if there is none. Game thread only. */
	public static Identifier get(String projectId, String url) {
		if (url == null || !url.startsWith("https://cdn.modrinth.com/")) return null;
		if (READY.containsKey(projectId)) return READY.get(projectId);
		READY.put(projectId, null);
		CompletableFuture.runAsync(() -> {
			try {
				BufferedImage image = decode(Modrinth.bytes(url));
				if (image == null) return;
				BufferedImage small = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
				Graphics2D g = small.createGraphics();
				g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
				g.drawImage(image, 0, 0, SIZE, SIZE, null);
				g.dispose();
				Minecraft.getInstance().execute(() -> register(projectId, small));
			} catch (Exception e) {
				EclipseClient.LOGGER.debug("Ikona {}", projectId, e);
			}
		}, POOL);
		return null;
	}

	private static BufferedImage decode(byte[] data) throws Exception {
		boolean webp = data.length > 12 && data[0] == 'R' && data[1] == 'I' && data[8] == 'W' && data[9] == 'E';
		if (!webp) return ImageIO.read(new ByteArrayInputStream(data));
		ImageReader reader = new WebPImageReaderSpi().createReaderInstance();
		try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
			reader.setInput(in);
			return reader.read(0);
		} finally {
			reader.dispose();
		}
	}

	private static void register(String projectId, BufferedImage image) {
		NativeImage pixels = new NativeImage(SIZE, SIZE, false);
		for (int y = 0; y < SIZE; y++) {
			for (int x = 0; x < SIZE; x++) pixels.setPixel(x, y, image.getRGB(x, y));
		}
		Identifier id = Identifier.fromNamespaceAndPath("eclipse", "icon/" + projectId.toLowerCase());
		Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, pixels));
		READY.put(projectId, id);
	}
}
