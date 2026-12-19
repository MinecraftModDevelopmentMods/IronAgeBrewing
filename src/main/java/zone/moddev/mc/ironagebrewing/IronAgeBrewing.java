package zone.moddev.mc.ironagebrewing;

import zone.moddev.mc.ironagebrewing.api.BarrelFluidCompat;
import zone.moddev.mc.ironagebrewing.api.DrinkDisplayHelper;
import zone.moddev.mc.ironagebrewing.api.Blocks.Foudre;
import zone.moddev.mc.ironagebrewing.api.Blocks.HangingInnSign;
import zone.moddev.mc.ironagebrewing.api.Blocks.PotStill;
import zone.moddev.mc.ironagebrewing.api.InnkeeperManager;
import zone.moddev.mc.ironagebrewing.api.FoudreBrewingRegistry;
import zone.moddev.mc.ironagebrewing.api.Items.ItemBlockPotStill;
import zone.moddev.mc.ironagebrewing.api.Items.ItemDrinkware;
import zone.moddev.mc.ironagebrewing.api.Items.ItemFluidBottle;
import zone.moddev.mc.ironagebrewing.api.PotStillDistillingRegistry;
import zone.moddev.mc.ironagebrewing.api.PowerAdvantageFluidCompat;
import zone.moddev.mc.ironagebrewing.api.network.IronAgeBrewingNetwork;
import zone.moddev.mc.ironagebrewing.api.surface.DrinkwareSurface;
import zone.moddev.mc.ironagebrewing.init.BiomeBrewingIngredients;
import zone.moddev.mc.ironagebrewing.init.BrewingRecipes;
import zone.moddev.mc.ironagebrewing.init.WoodVariantHelper;
import zone.moddev.mc.ironagebrewing.integration.crafttweaker.BrewingScripts;
import zone.moddev.mc.ironagefurniture.api.LegacyFluidRegistration;
import zone.moddev.mc.skysfurniturecore.api.storage.StorageBarrelTile;
import zone.moddev.mc.skysfurniturecore.api.surface.SurfaceContentRegistry;
import zone.moddev.mc.skysfurniturecore.api.surface.SurfaceInteractionRegistry;
import zone.moddev.mc.skysfurniturecore.api.surface.SurfaceSetting.Category;
import zone.moddev.mc.skysfurniturecore.api.vessel.FluidAgingRegistry;
import zone.moddev.mc.skysfurniturecore.api.vessel.FluidVesselInteractions;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.Mod.Instance;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLMissingMappingsEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry;

@Mod(modid = IronAgeBrewing.MODID, name = "Iron Age Brewing", version = IronAgeBrewing.VERSION,
	guiFactory = "zone.moddev.mc.ironagebrewing.client.config.BrewingGuiFactory",
	dependencies = "required-after:skysfurniturecore@[0.1.0.110021];required-after:ironagefurniture@[0.5.0.110021,0.6)",
	acceptedMinecraftVersions = "[1.10.2]")
public final class IronAgeBrewing {

	public static final String MODID = "ironagebrewing";
	public static final String VERSION = "0.1.2.110021";
	public static final int GUI_FOUDRE = 0;
	public static final int GUI_FOUDRE_LABEL = 1;
	public static final int GUI_POT_STILL = 2;
	public static final int GUI_INN_SIGN = 3;
	public static final int GUI_INNKEEPER = 4;

	@Instance(MODID) public static IronAgeBrewing instance;
	@SidedProxy(clientSide = "zone.moddev.mc.ironagebrewing.client.ClientProxy",
		serverSide = "zone.moddev.mc.ironagebrewing.CommonProxy")
	public static CommonProxy proxy;
	public static final CreativeTabs TAB = new CreativeTabs("ironagebrewing") {
		@Override public Item getTabIconItem() { return ItemObjectHolder.drinkware; }
	};

	public IronAgeBrewing() {
		LegacyFluidRegistration.register(() -> {
			BarrelFluidCompat.init();
			FoudreBrewingRegistry.registerFluids();
			PotStillDistillingRegistry.registerFluids();
		});
	}

	@EventHandler public void preInit(FMLPreInitializationEvent event) {
		IronAgeBrewingConfiguration.load(event.getSuggestedConfigurationFile());
		InnkeeperManager.registerProfession();

		FluidVesselInteractions.register(new FluidVesselInteractions.Handler() {
			@Override public boolean accepts(net.minecraft.item.ItemStack stack) {
				return zone.moddev.mc.ironagebrewing.api.Items.DrinkContainerHelper.isTankInteractionItem(stack);
			}
			@Override public boolean interact(StorageBarrelTile vessel,
					net.minecraft.entity.player.EntityPlayer player, net.minecraft.util.EnumHand hand, net.minecraft.item.ItemStack stack) {
				boolean handled = zone.moddev.mc.ironagebrewing.api.Items.DrinkContainerHelper.tryUseWithTank(stack,
					vessel.getFluidHandler(), player, hand, null);
				if (handled) vessel.markForFluidUpdate();
				return handled;
			}
		});
		registerFluidAgingPolicies();
		registerItems();
		registerBlocks();
		DonorBrewingMigration.registerTileEntities();
		IronAgeBrewingNetwork.init();
		NetworkRegistry.INSTANCE.registerGuiHandler(this, new BrewingGuiHandler());
		proxy.preInit();
	}

	@EventHandler public void init(FMLInitializationEvent event) {
		BrewingRecipes.register();
		InnkeeperManager.init();

		if (Loader.isModLoaded("BiomesOPlenty")) {
			BiomeBrewingIngredients.registerBiomesOPlenty();
		}

		if (Loader.isModLoaded("natura")) {
			BiomeBrewingIngredients.registerNatura();
		}

		SurfaceContentRegistry.register(ItemObjectHolder.drinkware,
			stack -> new SurfaceContentRegistry.Descriptor(Category.DRINKWARE, 0.26D, 0.5D));
		SurfaceInteractionRegistry.register(ItemObjectHolder.drinkware, new DrinkwareSurface());
		SurfaceContentRegistry.register(ItemObjectHolder.fluid_bottle,
			stack -> new SurfaceContentRegistry.Descriptor(Category.BOTTLE, 0.20D, 0.60D));
		proxy.init();
	}

	@EventHandler public void postInit(FMLPostInitializationEvent event) {
		PowerAdvantageFluidCompat.initialize();
		FoudreBrewingRegistry.initRecipes();
		PotStillDistillingRegistry.initRecipes();

		if (Loader.isModLoaded("MineTweaker3")) {
			BrewingScripts.register();
		}
	}

	@EventHandler public void missingMappings(FMLMissingMappingsEvent event) {
		DonorBrewingMigration.remap(event);
	}

	private static void registerItems() {
		ItemObjectHolder.fluid_bottle = new ItemFluidBottle();
		registerItem(ItemObjectHolder.fluid_bottle, "fluid_bottle");
		ItemObjectHolder.drinkware = new ItemDrinkware();
		registerItem(ItemObjectHolder.drinkware, "drinkware");
	}

	private static void registerFluidAgingPolicies() {
		FluidAgingRegistry.Policy policy = new FluidAgingRegistry.Policy() {
			@Override public String displayName(FluidStack stack) { return DrinkDisplayHelper.getDisplayName(stack); }
			@Override public boolean age(FluidStack stack, int ticks) {
				return FoudreBrewingRegistry.ageFluid(stack, ticks);
			}
			@Override public void resetToCurrentLevel(FluidStack stack) {
				FoudreBrewingRegistry.resetAgeProgressToCurrentLevel(stack);
			}
			@Override public int progress(FluidStack stack) { return FoudreBrewingRegistry.getAgeProgress(stack); }
			@Override public int progressTotal(FluidStack stack) { return FoudreBrewingRegistry.getAgeProgressTotal(stack); }
			@Override public String nextLevelName(FluidStack stack) {
				return FoudreBrewingRegistry.getNextAgeLevelName(stack);
			}
			@Override public boolean canAgeFurther(FluidStack stack) {
				return FoudreBrewingRegistry.canAgeFurther(stack);
			}
		};
		FluidAgingRegistry.registerProvider(stack -> FoudreBrewingRegistry.isAgeable(stack) ? policy : null);
	}

	private static void registerItem(Item item, String name) {
		item.setRegistryName(MODID, name);
		item.setUnlocalizedName(MODID + "." + name);
		item.setCreativeTab(TAB);
		GameRegistry.register(item);
	}

	private static void registerBlocks() {
		BlockObjectHolder.hanging_inn_sign = new HangingInnSign();
		registerBlock(BlockObjectHolder.hanging_inn_sign, "hanging_inn_sign", true, false);

		for (String wood : WoodVariantHelper.getEnabledWoodSuffixes()) {
			String foudreName = "foudre_wood_ironage_" + wood;
			Foudre lower = new Foudre(Material.WOOD, foudreName, 10F, 1.5F, false);
			Foudre upper = new Foudre(Material.WOOD, foudreName + "_upper", 10F, 1.5F, true);
			lower.setCompanionBlocks(lower, upper);
			upper.setCompanionBlocks(lower, upper);
			registerBlock(lower, foudreName, true, false);
			registerBlock(upper, foudreName + "_upper", false, false);
			BlockObjectHolder.foudre_wood_ironage.put(wood, lower);
			BlockObjectHolder.foudre_wood_ironage_upper.put(wood, upper);

			String stillName = "pot_still_wood_ironage_" + wood;
			PotStill stillLower = new PotStill(Material.WOOD, stillName, 10F, 1.5F, false);
			PotStill stillUpper = new PotStill(Material.WOOD, stillName + "_upper", 10F, 1.5F, true);
			stillLower.setCompanionBlocks(stillLower, stillUpper);
			stillUpper.setCompanionBlocks(stillLower, stillUpper);
			registerBlock(stillLower, stillName, true, true);
			registerBlock(stillUpper, stillName + "_upper", false, true);
			BlockObjectHolder.pot_still_wood_ironage.put(wood, stillLower);
			BlockObjectHolder.pot_still_wood_ironage_upper.put(wood, stillUpper);
		}
	}

	private static void registerBlock(Block block, String name, boolean itemBlock, boolean potStill) {
		block.setRegistryName(MODID, name);
		block.setUnlocalizedName(MODID + "." + name);
		block.setCreativeTab(TAB);
		GameRegistry.register(block);
		if (itemBlock) {
			Item item = potStill ? new ItemBlockPotStill(block) : new ItemBlock(block);
			item.setRegistryName(block.getRegistryName());
			GameRegistry.register(item);
		}
	}
}
