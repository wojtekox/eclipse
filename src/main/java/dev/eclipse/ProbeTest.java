package dev.eclipse;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import org.spongepowered.asm.mixin.MixinEnvironment;

public class ProbeTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(mc -> MixinEnvironment.getCurrentEnvironment().audit());
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getClientWorld().waitForChunksRender();
			world.getServer().runCommand("time set midnight");
			world.getServer().runCommand("give @a minecraft:netherite_sword");
			context.waitTicks(20);
			context.runOnClient(mc -> {
				mc.options.hideGui = true;
				Module.CUSTOM_SKY.enabled = true;
				mc.player.setXRot(-30);
				mc.player.setYRot(-90);
			});
			for (int i = 0; i < Settings.SKY.values.length; i++) {
				int sky = i;
				context.runOnClient(mc -> Settings.SKY.index = sky);
				context.waitTicks(20);
				context.takeScreenshot("sky_" + i);
			}
			context.runOnClient(mc -> {
				mc.player.setXRot(8);
				mc.player.setYRot(0);
				Module.CUSTOM_SKY.enabled = false;
				Module.PARTICLES.enabled = true;
				mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			});
			for (int i = 0; i < Settings.PARTICLE_STYLE.values.length; i++) {
				int style = i;
				context.runOnClient(mc -> Settings.PARTICLE_STYLE.index = style);
				context.waitTicks(70);
				context.takeScreenshot("particle_" + i);
			}
			context.runOnClient(mc -> {
				mc.options.hideGui = false;
				mc.options.setCameraType(CameraType.FIRST_PERSON);
				Module.PARTICLES.enabled = false;
				Module.SWORD_SKIN.enabled = true;
			});
			context.waitTicks(20);
			context.takeScreenshot("x_hand");
			for (Module m : new Module[] {Module.SWORD_SKIN, Module.CAPE, Module.PARTICLES, Module.CUSTOM_SKY}) {
				context.runOnClient(mc -> mc.setScreen(new PickerScreen(new MenuScreen(), m)));
				context.waitTicks(30);
				context.takeScreenshot("y_" + m.name());
				context.runOnClient(mc -> mc.setScreen(null));
			}
		}
	}
}
