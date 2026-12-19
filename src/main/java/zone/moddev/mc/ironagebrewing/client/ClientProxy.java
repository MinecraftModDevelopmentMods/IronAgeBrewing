package zone.moddev.mc.ironagebrewing.client;

import zone.moddev.mc.ironagebrewing.BlockObjectHolder;
import zone.moddev.mc.ironagebrewing.CommonProxy;
import zone.moddev.mc.ironagebrewing.IronAgeBrewing;
import zone.moddev.mc.ironagebrewing.ItemObjectHolder;
import zone.moddev.mc.ironagebrewing.api.network.InnkeeperMessage;
import zone.moddev.mc.ironagebrewing.api.Items.ItemDrinkware;
import zone.moddev.mc.ironagebrewing.api.Items.ItemFluidBottle;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityFoudre;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityHangingInnSign;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityPotStill;
import zone.moddev.mc.ironagebrewing.client.gui.GuiFoudre;
import zone.moddev.mc.ironagebrewing.client.gui.GuiFoudreLabel;
import zone.moddev.mc.ironagebrewing.client.gui.GuiHangingInnSign;
import zone.moddev.mc.ironagebrewing.client.gui.GuiInnkeeper;
import zone.moddev.mc.ironagebrewing.client.gui.GuiPotStill;
import zone.moddev.mc.ironagebrewing.client.render.TileEntityFoudreRenderer;
import zone.moddev.mc.ironagebrewing.client.render.InnkeeperRenderer;
import zone.moddev.mc.ironagebrewing.client.render.TileEntityHangingInnSignRenderer;
import zone.moddev.mc.ironagebrewing.client.render.TileEntityPotStillRenderer;
import zone.moddev.mc.ironagebrewing.client.resources.GeneratedModelResourcePack;
import zone.moddev.mc.ironagefurniture.api.MetalVariantHelper.MetalVariant;
import zone.moddev.mc.skysfurniturecore.client.render.SurfaceRenderContext;
import zone.moddev.mc.skysfurniturecore.client.render.SurfaceRenderRegistry;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemMeshDefinition;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ModelBakery;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.client.renderer.color.IItemColor;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;

/** Loaded only by Forge's client-sided proxy. */
public final class ClientProxy extends CommonProxy {
	@Override public void preInit() {
		GeneratedModelResourcePack.install();
		ClientRegistry.bindTileEntitySpecialRenderer(TileEntityFoudre.class, new TileEntityFoudreRenderer());
		ClientRegistry.bindTileEntitySpecialRenderer(TileEntityPotStill.class, new TileEntityPotStillRenderer());
		registerInnSign();
		registerBlocks(BlockObjectHolder.foudre_wood_ironage);
		registerBlocks(BlockObjectHolder.pot_still_wood_ironage);
		registerBottle();
		registerDrinkware();
		SurfaceRenderRegistry.register(ItemObjectHolder.drinkware, ClientProxy::renderDisplayedDrinkware);
	}

	@Override public void init() {
		registerColors();
		MinecraftForge.EVENT_BUS.register(new InnkeeperRenderer());
	}

	@Override
	public void updateInnkeeper(InnkeeperMessage message) {
		Minecraft client = Minecraft.getMinecraft();
		client.addScheduledTask(() -> InnkeeperRenderer.onAssignment(message.apply(client.world)));
	}

	@Override
	public Object createGui(int id, TileEntity tile, InventoryPlayer inventory) {
		if (tile instanceof TileEntityHangingInnSign) {
			TileEntityHangingInnSign sign = (TileEntityHangingInnSign)tile;

			if (id == IronAgeBrewing.GUI_INN_SIGN) return new GuiHangingInnSign(sign);
			if (id == IronAgeBrewing.GUI_INNKEEPER) return new GuiInnkeeper(sign, inventory);
		}

		if (tile instanceof TileEntityFoudre) {
			TileEntityFoudre foudre = (TileEntityFoudre)tile;

			if (id == IronAgeBrewing.GUI_FOUDRE_LABEL) return new GuiFoudreLabel(foudre);
			if (id == IronAgeBrewing.GUI_FOUDRE) return new GuiFoudre(foudre, inventory);
		}

		if (id == IronAgeBrewing.GUI_POT_STILL && tile instanceof TileEntityPotStill) {
			return new GuiPotStill((TileEntityPotStill)tile, inventory);
		}

		return null;
	}

	private static ModelResourceLocation model(String name) {
		return new ModelResourceLocation(IronAgeBrewing.MODID + ":" + name, "inventory");
	}

	private static void registerBlocks(java.util.Map<String, Block> blocks) {
		for (Block block : blocks.values()) {
			Item item = Item.getItemFromBlock(block);
			if (item != null) ModelLoader.setCustomModelResourceLocation(item, 0,
				model(block.getRegistryName().getResourcePath()));
		}
	}

	private static void registerInnSign() {
		Block sign = BlockObjectHolder.hanging_inn_sign;
		ClientRegistry.bindTileEntitySpecialRenderer(TileEntityHangingInnSign.class, new TileEntityHangingInnSignRenderer());
		ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(sign), 0, model("hanging_inn_sign"));

		if (MetalVariant.ADAMANTINE.isAvailable()) {
			ModelLoader.setCustomStateMapper(sign, new StateMapperBase() {
				@Override
				protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
					return new ModelResourceLocation(IronAgeBrewing.MODID + ":hanging_inn_sign_adamantine",
						getPropertyString(state.getProperties()));
				}
			});
		}
	}

	private static void registerBottle() {
		final Item item = ItemObjectHolder.fluid_bottle;
		ModelBakery.registerItemVariants(item, new ResourceLocation(IronAgeBrewing.MODID, "fluid_bottle"),
			new ResourceLocation(IronAgeBrewing.MODID, "fluid_bottle_filled"));
		ModelLoader.setCustomMeshDefinition(item, new ItemMeshDefinition() {
			@Override public ModelResourceLocation getModelLocation(ItemStack stack) {
				return model(ItemFluidBottle.isFilled(stack) ? "fluid_bottle_filled" : "fluid_bottle");
			}
		});
	}

	private static void registerDrinkware() {
		final ItemDrinkware item = (ItemDrinkware)ItemObjectHolder.drinkware;
		ResourceLocation[] variants = new ResourceLocation[ItemDrinkware.getModelNames().size()];
		for (int i = 0; i < variants.length; i++) {
			variants[i] = new ResourceLocation(IronAgeBrewing.MODID, ItemDrinkware.getModelNames().get(i));
		}
		ModelBakery.registerItemVariants(item, variants);
		ModelLoader.setCustomMeshDefinition(item, new ItemMeshDefinition() {
			@Override public ModelResourceLocation getModelLocation(ItemStack stack) {
				return model(item.getModelName(stack));
			}
		});
	}

	private static void registerColors() {
		Minecraft.getMinecraft().getItemColors().registerItemColorHandler(new IItemColor() {
			@Override public int getColorFromItemstack(ItemStack stack, int tintIndex) {
				return tintIndex == 0 ? ItemFluidBottle.getFluidColor(stack, 0xFFFFFFFF) : 0xFFFFFFFF;
			}
		}, ItemObjectHolder.fluid_bottle);
		final ItemDrinkware item = (ItemDrinkware)ItemObjectHolder.drinkware;
		Minecraft.getMinecraft().getItemColors().registerItemColorHandler(new IItemColor() {
			@Override public int getColorFromItemstack(ItemStack stack, int tintIndex) {
				return tintIndex == 0 ? item.getMaterialTint(stack)
					: tintIndex == 1 ? item.getFluidTint(stack)
					: tintIndex == 2 ? item.getGlassFilteredFluidTint(stack) : 0xFFFFFFFF;
			}
		}, item);
	}

	private static void renderDisplayedDrinkware(ItemStack stack, SurfaceRenderContext context) {
		ItemDrinkware.VesselType type = ItemDrinkware.getVariant(stack).getVessel();
		float scale;
		float bottom;
		switch (type) {
		case TANKARD: scale = 0.46F; bottom = 2.0F; break;
		case WINE_GLASS: scale = 0.42F; bottom = 2.0F; break;
		case SPIRIT_GLASS: scale = 0.36F; bottom = 3.0F; break;
		case SHOT_GLASS: scale = 0.29F; bottom = 3.0F; break;
		default: scale = 0.44F; bottom = 2.0F;
		}
		GlStateManager.pushMatrix();
		GlStateManager.translate(context.x + context.itemX,
			context.y + context.blockSurfaceY + scale / 2.0F - (bottom / 16.0F * scale) + 0.002D,
			context.z + context.itemZ);
		GlStateManager.rotate(context.yaw, 0F, 1F, 0F);
		GlStateManager.scale(scale, scale, scale);
		Minecraft.getMinecraft().getRenderItem().renderItem(stack,
			ItemCameraTransforms.TransformType.NONE);
		GlStateManager.popMatrix();
	}
}
