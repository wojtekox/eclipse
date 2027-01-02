package dev.eclipse;

import net.minecraft.client.Minecraft;
import net.minecraft.core.ClientAsset;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Capes, particles, sword skins and the place of the held item. Only this client sees them. */
public final class Cosmetics {
	private static final String[] CAPES = {"eclipse", "galaxy", "aurora", "flame"};
	private static final String[] SWORDS = {"eclipse", "amethyst", "fire", "ice"};
	public static final String[] MATERIALS = {"wood", "stone", "copper", "iron", "gold", "diamond", "netherite"};
	/** Set while a preview is being built, so that it shows another cape than the worn one. */
	public static int previewCape = -1;
	/** x, y, z, size in percent, then the three rotations in degrees. */
	public static final int[] POSITION = {0, 0, 0, 100, 0, 0, 0};

	private Cosmetics() {
	}

	public static ClientAsset.Texture cape() {
		String name = capeName(previewCape >= 0 ? previewCape : Settings.CAPE_STYLE.index);
		return new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath("eclipse", "cape/" + name),
				Identifier.fromNamespaceAndPath("eclipse", "textures/cape/" + name + ".png"));
	}

	public static String capeName(int index) {
		return CAPES[index];
	}

	public static Identifier model(String name) {
		return Identifier.fromNamespaceAndPath("eclipse", "sword_" + name);
	}

	/** The name of the sword model for a style; the collection has one for every material. */
	public static String swordName(int style, String material) {
		return style == 0 ? material : SWORDS[style - 1];
	}

	private static String material(ItemStack stack) {
		Item item = stack.getItem();
		if (item == Items.WOODEN_SWORD) return "wood";
		if (item == Items.STONE_SWORD) return "stone";
		if (item == Items.COPPER_SWORD) return "copper";
		if (item == Items.IRON_SWORD) return "iron";
		if (item == Items.GOLDEN_SWORD) return "gold";
		if (item == Items.DIAMOND_SWORD) return "diamond";
		if (item == Items.NETHERITE_SWORD) return "netherite";
		return null;
	}

	/** The model to draw instead of the normal one, or null. */
	public static Identifier swordModel(ItemStack stack) {
		if (!Module.SWORD_SKIN.enabled || !stack.is(ItemTags.SWORDS)) return null;
		Identifier current = stack.get(DataComponents.ITEM_MODEL);
		// Our own models are previews in the picker and stay as they are.
		if (current == null || current.getNamespace().equals("eclipse")) return null;
		String material = material(stack);
		if (material == null) return null;
		return model(swordName(Settings.SWORD_STYLE.index, material));
	}

	public static boolean moves(ItemStack stack) {
		return Module.ITEM_POSITION.enabled && !stack.isEmpty()
				&& (Settings.POSITION_TARGET.index == 1 || stack.is(ItemTags.SWORDS));
	}

	public static void tick(Minecraft mc) {
		Particles.tick(mc);
	}
}
