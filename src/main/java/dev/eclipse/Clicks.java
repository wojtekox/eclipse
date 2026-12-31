package dev.eclipse;

import net.minecraft.client.Minecraft;

import java.util.ArrayDeque;

/** Counts mouse clicks during the last second. Sampled once per frame. */
public final class Clicks {
	public static final Clicks LEFT = new Clicks();
	public static final Clicks RIGHT = new Clicks();
	private final ArrayDeque<Long> times = new ArrayDeque<>();
	private boolean wasDown;

	public static void update(Minecraft mc) {
		LEFT.sample(mc.screen == null && mc.options.keyAttack.isDown());
		RIGHT.sample(mc.screen == null && mc.options.keyUse.isDown());
	}

	private void sample(boolean down) {
		long now = System.currentTimeMillis();
		if (down && !wasDown) times.add(now);
		wasDown = down;
		while (!times.isEmpty() && now - times.peekFirst() > 1000) times.removeFirst();
	}

	public int perSecond() {
		return times.size();
	}
}
