package dev.eclipse;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

import java.util.Random;

/** Custom skies: a coloured dome with stars, aurora or an eclipse on top of it. */
public final class Sky {
	private static final float RADIUS = 90;
	private static final float[][] STARS = new float[1400][4];
	private static final RenderPipeline PIPELINE = RenderPipelines.register(
			RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
					.withLocation(Identifier.fromNamespaceAndPath("eclipse", "pipeline/sky"))
					.withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
					.withDepthWrite(false)
					.withCull(false)
					.build());
	private static final RenderType TYPE = RenderType.create("eclipse_sky",
			RenderSetup.builder(PIPELINE).createRenderSetup());

	static {
		Random random = new Random(11);
		for (float[] star : STARS) {
			for (int i = 0; i < star.length; i++) star[i] = random.nextFloat();
		}
	}

	private Sky() {
	}

	private static int color(int alpha, int rgb) {
		return Math.max(0, Math.min(255, alpha)) << 24 | rgb & 0xFFFFFF;
	}

	private static int mix(int a, int b, float t) {
		int r = (int) ((a >> 16 & 0xFF) * (1 - t) + (b >> 16 & 0xFF) * t);
		int g = (int) ((a >> 8 & 0xFF) * (1 - t) + (b >> 8 & 0xFF) * t);
		int bl = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
		return r << 16 | g << 8 | bl;
	}

	/** A point on the sky sphere; angles in degrees. */
	private static void point(BufferBuilder buffer, Matrix4f matrix, float around, float up, float radius, int argb) {
		double a = Math.toRadians(around);
		double e = Math.toRadians(up);
		buffer.addVertex(matrix, (float) (Math.cos(e) * Math.cos(a) * radius), (float) (Math.sin(e) * radius),
				(float) (Math.cos(e) * Math.sin(a) * radius)).setColor(argb);
	}

	/** @param clarity 1 in clear weather, 0 in heavy rain */
	public static void render(PoseStack pose, float clarity) {
		Matrix4f matrix = pose.last().pose();
		BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		int accent = Settings.accent() & 0xFFFFFF;
		int style = Settings.SKY.index;
		float time = (System.currentTimeMillis() % 1_000_000L) / 1000F;

		int top = style == 0 ? mix(0x0A0620, accent, 0.25F) : 0x03020A;
		int horizon = switch (style) {
			case 0 -> mix(accent, 0xFFB090, 0.45F);
			case 2 -> 0x07202A;
			case 3 -> 0x24102C;
			default -> mix(0x0B0820, accent, 0.25F);
		};
		float alpha = (style == 0 ? 225 : 248) * clarity;
		dome(buffer, matrix, horizon, top, (int) alpha);

		if (style != 0) stars(buffer, matrix, time, clarity, style == 1 ? STARS.length : 500);
		if (style == 1) galaxy(buffer, matrix, accent, clarity);
		if (style == 2) aurora(buffer, matrix, accent, time, clarity);
		if (style == 3) eclipse(buffer, matrix, accent, clarity);

		TYPE.draw(buffer.buildOrThrow());
	}

	private static void dome(BufferBuilder buffer, Matrix4f matrix, int horizon, int top, int alpha) {
		float[] heights = {-15, 0, 12, 28, 50, 70, 90};
		for (int i = 0; i + 1 < heights.length; i++) {
			int low = color(alpha, mix(horizon, top, Math.max(0, Math.min(1, heights[i] / 60))));
			int high = color(alpha, mix(horizon, top, Math.max(0, Math.min(1, heights[i + 1] / 60))));
			for (int a = 0; a < 360; a += 15) {
				point(buffer, matrix, a, heights[i], RADIUS, low);
				point(buffer, matrix, a + 15, heights[i], RADIUS, low);
				point(buffer, matrix, a + 15, heights[i + 1], RADIUS, high);
				point(buffer, matrix, a, heights[i + 1], RADIUS, high);
			}
		}
	}

	private static void spot(BufferBuilder buffer, Matrix4f matrix, float around, float up, float size, int argb) {
		float wide = size / (float) Math.max(0.2, Math.cos(Math.toRadians(up)));
		point(buffer, matrix, around - wide, up, 88, argb);
		point(buffer, matrix, around, up - size, 88, argb);
		point(buffer, matrix, around + wide, up, 88, argb);
		point(buffer, matrix, around, up + size, 88, argb);
	}

	private static void stars(BufferBuilder buffer, Matrix4f matrix, float time, float clarity, int count) {
		for (int i = 0; i < count; i++) {
			float[] s = STARS[i];
			float twinkle = 0.65F + 0.35F * (float) Math.sin(time * (0.6F + s[3] * 2) + s[2] * 30);
			float up = (float) Math.toDegrees(Math.asin(s[1] * 0.98));
			spot(buffer, matrix, s[0] * 360, up, 0.09F + s[2] * s[2] * 0.28F,
					color((int) (230 * twinkle * clarity), 0xEDE8FF));
		}
	}

	/** A tilted band of soft clouds and dense small stars. */
	private static void galaxy(BufferBuilder buffer, Matrix4f matrix, int accent, float clarity) {
		for (int i = 0; i < STARS.length; i++) {
			float[] s = STARS[i];
			float around = s[3] * 360;
			float centre = 25 + 40 * (float) Math.sin(Math.toRadians(around));
			float up = centre + (s[1] - s[2]) * 22;
			if (i % 6 == 0) {
				int tone = i % 12 == 0 ? accent : 0x4D6BFF;
				spot(buffer, matrix, around, up, 5 + s[0] * 7, color((int) (26 * clarity), tone));
			}
			spot(buffer, matrix, around + s[0] * 4, up + (s[0] - 0.5F) * 6, 0.07F + s[0] * 0.1F,
					color((int) (170 * clarity), 0xFFFFFF));
		}
	}

	private static void aurora(BufferBuilder buffer, Matrix4f matrix, int accent, float time, float clarity) {
		int[] colors = {0x2BFFA3, 0x2FD6FF, accent};
		for (int ribbon = 0; ribbon < 3; ribbon++) {
			for (int a = 0; a < 360; a += 4) {
				float base1 = wave(a, ribbon, time);
				float base2 = wave(a + 4, ribbon, time);
				float glow1 = 0.5F + 0.5F * (float) Math.sin(Math.toRadians(a * 5 + time * 30 + ribbon * 90));
				float glow2 = 0.5F + 0.5F * (float) Math.sin(Math.toRadians((a + 4) * 5 + time * 30 + ribbon * 90));
				int clear = color(0, colors[ribbon]);
				point(buffer, matrix, a, base1 - 3, 86, clear);
				point(buffer, matrix, a + 4, base2 - 3, 86, clear);
				point(buffer, matrix, a + 4, base2, 86, color((int) ((30 + 110 * glow2) * clarity), colors[ribbon]));
				point(buffer, matrix, a, base1, 86, color((int) ((30 + 110 * glow1) * clarity), colors[ribbon]));

				point(buffer, matrix, a, base1, 86, color((int) ((30 + 110 * glow1) * clarity), colors[ribbon]));
				point(buffer, matrix, a + 4, base2, 86, color((int) ((30 + 110 * glow2) * clarity), colors[ribbon]));
				point(buffer, matrix, a + 4, base2 + 18, 86, clear);
				point(buffer, matrix, a, base1 + 18, 86, clear);
			}
		}
	}

	private static float wave(float around, int ribbon, float time) {
		return 18 + ribbon * 13 + 7 * (float) Math.sin(Math.toRadians(around * 3 + time * 8 + ribbon * 120))
				+ 3 * (float) Math.sin(Math.toRadians(around * 7 - time * 13));
	}

	/** A large black moon with a glowing corona, matching the logo. */
	private static void eclipse(BufferBuilder buffer, Matrix4f matrix, int accent, float clarity) {
		disc(buffer, matrix, 0, 14, 25, color((int) (190 * clarity), accent), color(0, accent));
		disc(buffer, matrix, 0, 14.5F, 15, color((int) (255 * clarity), 0xFFE0C8), color((int) (150 * clarity), 0xFF965A));
		disc(buffer, matrix, -1.6F, 13.6F, 13.5F, color((int) (255 * clarity), 0x0C0816), color((int) (255 * clarity), 0x120C20));
	}

	/** A circle on a flat plane facing the viewer, in the direction of positive X. */
	private static void disc(BufferBuilder buffer, Matrix4f matrix, float side, float height, float radius,
			int centre, int edge) {
		double tilt = Math.toRadians(35);
		float cos = (float) Math.cos(tilt);
		float sin = (float) Math.sin(tilt);
		float distance = 80 - radius * 0.02F;
		float scale = 0.8F;
		for (int a = 0; a < 360; a += 10) {
			vertex(buffer, matrix, distance, cos, sin, side, height - 14, centre);
			vertex(buffer, matrix, distance, cos, sin, side, height - 14, centre);
			for (int step : new int[] {a, a + 10}) {
				double r = Math.toRadians(step);
				vertex(buffer, matrix, distance, cos, sin, side + (float) Math.cos(r) * radius * scale,
						height - 14 + (float) Math.sin(r) * radius * scale, edge);
			}
		}
	}

	private static void vertex(BufferBuilder buffer, Matrix4f matrix, float distance, float cos, float sin,
			float right, float up, int argb) {
		buffer.addVertex(matrix, distance * cos - up * sin, distance * sin + up * cos, right).setColor(argb);
	}
}
