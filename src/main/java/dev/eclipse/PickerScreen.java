package dev.eclipse;

import net.minecraft.client.CameraType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Picking a cosmetic by looking at it: real item models, the worn cape, pictures from the game. */
public class PickerScreen extends Screen {
	private static final int GAP = 6;
	private static final String[] MATERIAL_NAMES = {"Drewno", "Kamień", "Miedź", "Żelazo", "Złoto", "Diament", "Nether"};
	private final Screen parent;
	private final Module module;
	private final Settings choice;
	private final long born = System.currentTimeMillis();
	private final float[] lift;
	private final int cardW;
	private final int cardH;
	private CameraType camera;
	private int px, py, pw, ph, columns, extra;

	public PickerScreen(Screen parent, Module module) {
		super(Component.literal(module.label));
		this.parent = parent;
		this.module = module;
		this.choice = switch (module) {
			case SWORD_SKIN -> Settings.SWORD_STYLE;
			case CAPE -> Settings.CAPE_STYLE;
			case PARTICLES -> Settings.PARTICLE_STYLE;
			default -> Settings.SKY;
		};
		this.lift = new float[choice.values.length];
		// Small cards when the world behind has to stay visible.
		this.cardW = world() ? 50 : 66;
		this.cardH = world() ? 56 : 70;
	}

	public static boolean handles(Module m) {
		return m == Module.SWORD_SKIN || m == Module.CAPE || m == Module.PARTICLES || m == Module.CUSTOM_SKY;
	}

	/** Sky and particles are seen in the world itself, so the panel stays low. */
	private boolean world() {
		return module == Module.PARTICLES || module == Module.CUSTOM_SKY;
	}

	@Override
	protected void init() {
		int count = choice.values.length;
		int left = module == Module.CAPE ? 110 : 0;
		columns = Math.max(1, Math.min(count, (width - 30 - left + GAP) / (cardW + GAP)));
		int rows = (count + columns - 1) / columns;
		pw = Math.max(260, columns * (cardW + GAP) - GAP + 20 + left);
		// The collection shows all its swords under the cards.
		extra = module == Module.SWORD_SKIN ? 46 : 0;
		ph = 40 + rows * (cardH + GAP) + extra + 8;
		if (module == Module.CAPE) ph = Math.max(ph, 186);
		px = (width - pw) / 2;
		py = world() ? height - ph - 6 : (height - ph) / 2;
		if (module == Module.PARTICLES && camera == null) {
			camera = minecraft.options.getCameraType();
			minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		}
	}

	private int cardX(int i) {
		int left = module == Module.CAPE ? 110 : 0;
		return px + left + (pw - left - columns * (cardW + GAP) + GAP) / 2 + (i % columns) * (cardW + GAP);
	}

	private int cardY(int i) {
		return py + 36 + (i / columns) * (cardH + GAP);
	}

	private int toggleX() {
		return px + pw - 92;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		if (!world()) g.fill(0, 0, width, height, 0x90050310);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.render(g, mouseX, mouseY, partialTick);
		// The panel slides up; no scaling, as the 3D preview would not follow it.
		float t = Anim.progress(born);
		int slide = Math.round((1 - t) * 30);
		g.pose().pushMatrix();
		g.pose().translate(0, slide);
		int accent = Settings.accent() & 0xFFFFFF;
		Draw.round(g, px - 1, py - 1, pw + 2, ph + 2, 15, 0x90000000 | accent);
		Draw.round(g, px, py, pw, ph, 14, world() ? 0xE80E0B19 : 0xFC0E0B19);
		Draw.icon(g, module, px + 12, py + 9, 16, Settings.accent());
		Draw.text(g, module.label, px + 34, py + 13, 0xFFF4F1FF);
		boolean over = Draw.inside(mouseX, mouseY, toggleX(), py + 8, 82, 20);
		Draw.round(g, toggleX(), py + 8, 82, 20, 9, module.enabled ? Settings.accent() : over ? 0xFF342C55 : 0xFF262040);
		Draw.centered(g, module.enabled ? "Włączone" : "Wyłączone", toggleX() + 41, py + 14, 0xFFFFFFFF);

		int hovered = -1;
		for (int i = 0; i < choice.values.length; i++) {
			boolean hover = Draw.inside(mouseX, mouseY, cardX(i), cardY(i), cardW, cardH);
			if (hover) hovered = i;
			lift[i] += ((hover ? 1 : 0) - lift[i]) * 0.25F;
			card(g, i, cardX(i), cardY(i) - Math.round(lift[i] * 3), hover);
		}
		if (module == Module.SWORD_SKIN) swords(g, hovered >= 0 ? hovered : choice.index);
		g.pose().popMatrix();
		if (module == Module.CAPE && t >= 1) wearing(g, hovered >= 0 ? hovered : choice.index);
	}

	private void card(GuiGraphics g, int i, int x, int y, boolean hover) {
		boolean selected = i == choice.index;
		Draw.round(g, x, y, cardW, cardH, 9, selected ? Settings.accent() : hover ? 0xFF4A416F : 0xFF262040);
		Draw.round(g, x + 2, y + 2, cardW - 4, cardH - 4, 7, 0xFF17132A);
		switch (module) {
			case SWORD_SKIN -> sword(g, Cosmetics.swordName(i, "diamond"), x + 9, y + 5, 3);
			case CAPE -> {
				// The outer face of the cape: 10 by 16 texels of the 64 by 32 layout.
				Identifier texture = Identifier.fromNamespaceAndPath("eclipse",
						"textures/cape/" + Cosmetics.capeName(i) + ".png");
				g.blit(RenderPipelines.GUI_TEXTURED, texture, x + 18, y + 6, 8, 8, 30, 48, 80, 128, 512, 256);
			}
			default -> {
				String kind = module == Module.PARTICLES ? "particle" : "sky";
				Identifier texture = Identifier.fromNamespaceAndPath("eclipse", "textures/preview/" + kind + "_" + i + ".png");
				g.blit(RenderPipelines.GUI_TEXTURED, texture, x + 4, y + 4, 0, 0, 44, 35, 44, 35, 44, 35);
			}
		}
		Draw.centered(g, Draw.fit(choice.values[i], cardW - 6), x + cardW / 2, y + cardH - 13,
				selected ? 0xFFFFFFFF : 0xFFCFC9E4);
	}

	/** The real item model, enlarged. */
	private void sword(GuiGraphics g, String name, float x, float y, float scale) {
		ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
		stack.set(DataComponents.ITEM_MODEL, Cosmetics.model(name));
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.renderItem(stack, 0, 0);
		g.pose().popMatrix();
	}

	private void swords(GuiGraphics g, int style) {
		int y = py + ph - 50;
		int slot = (pw - 20) / Cosmetics.MATERIALS.length;
		for (int m = 0; m < Cosmetics.MATERIALS.length; m++) {
			int x = px + 10 + m * slot + slot / 2;
			sword(g, Cosmetics.swordName(style, Cosmetics.MATERIALS[m]), x - 16, y, 2);
			Draw.centered(g, MATERIAL_NAMES[m], x, y + 34, 0xFF9C95B5);
		}
	}

	/** Your own character from behind, wearing the cape under the mouse. */
	private void wearing(GuiGraphics g, int cape) {
		int x1 = px + 10;
		int y1 = py + 36;
		int x2 = px + 104;
		int y2 = py + ph - 10;
		Draw.round(g, x1, y1, x2 - x1, y2 - y1, 10, 0xFF1D1834);
		if (minecraft.player == null) return;
		boolean enabled = module.enabled;
		module.enabled = true;
		Cosmetics.previewCape = cape;
		EntityRenderState state;
		try {
			state = extract(minecraft.player);
		} finally {
			Cosmetics.previewCape = -1;
			module.enabled = enabled;
		}
		state.lightCoords = 0xF000F0;
		state.shadowPieces.clear();
		state.outlineColor = 0;
		state.nameTag = null;
		if (state instanceof LivingEntityRenderState living) {
			// 0 shows the back; it sways a little so that the shape is visible.
			living.bodyRot = (float) Math.sin(System.currentTimeMillis() / 900.0) * 35;
			living.yRot = 0;
			living.xRot = 0;
		}
		int size = Math.min(60, (y2 - y1) * 2 / 5);
		g.submitEntityRenderState(state, size, new Vector3f(0, state.boundingBoxHeight / 2 + 0.05F, 0),
				new Quaternionf().rotateZ((float) Math.PI), null, x1, y1, x2, y2);
	}

	@SuppressWarnings("unchecked")
	private EntityRenderState extract(LivingEntity entity) {
		EntityRenderer<LivingEntity, EntityRenderState> renderer = (EntityRenderer<LivingEntity, EntityRenderState>)
				(EntityRenderer<?, ?>) minecraft.getEntityRenderDispatcher().getRenderer(entity);
		return renderer.createRenderState(entity, 1.0F);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (Draw.inside(event.x(), event.y(), toggleX(), py + 8, 82, 20)) {
			module.enabled = !module.enabled;
			return true;
		}
		for (int i = 0; i < choice.values.length; i++) {
			if (!Draw.inside(event.x(), event.y(), cardX(i), cardY(i), cardW, cardH)) continue;
			choice.index = i;
			module.enabled = true;
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	@Override
	public void removed() {
		if (camera != null) minecraft.options.setCameraType(camera);
		camera = null;
		Config.save();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
