package zone.moddev.mc.ironagebrewing.init;

import java.util.Map;

import zone.moddev.mc.ironagebrewing.BlockObjectHolder;
import zone.moddev.mc.ironagebrewing.ItemObjectHolder;
import zone.moddev.mc.ironagebrewing.api.Items.ItemDrinkware;
import zone.moddev.mc.ironagebrewing.api.Items.ItemDrinkware.MaterialType;
import zone.moddev.mc.ironagebrewing.api.Items.ItemDrinkware.VesselType;
import zone.moddev.mc.ironagebrewing.api.recipes.PotStillRecipe;
import zone.moddev.mc.ironagefurniture.api.MetalVariantHelper.MetalVariant;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.RecipeSorter;

public final class BrewingRecipes {
	private BrewingRecipes() { }

	public static void register() {
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(BlockObjectHolder.hanging_inn_sign),
			" i ", "isi", "p p", 'i', "ingotIron", 's', Items.SIGN, 'p', "plankWood"));

		RecipeSorter.register("ironagebrewing:pot_still", PotStillRecipe.class,
			RecipeSorter.Category.SHAPELESS, "after:minecraft:shapeless");
		WoodVariantHelper.forEachEnabledPlankVariant((suffix, planks) -> {
			Block foudre = BlockObjectHolder.foudre_wood_ironage.get(suffix);
			Block still = BlockObjectHolder.pot_still_wood_ironage.get(suffix);
			if (foudre == null || still == null) return;
			GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(foudre),
				"ppp", "psp", "ppp", 'p', planks, 's', Items.SIGN));
			GameRegistry.addRecipe(new PotStillRecipe(foudre, still));
			int wood = ItemDrinkware.getWoodIndex(suffix);
			if (wood >= 0) {
				addDrinkware(VesselType.TANKARD, MaterialType.WOOD, wood, 4, planks,
					"x x", "x x", " xx");
				addDrinkware(VesselType.MUG, MaterialType.WOOD, wood, 4, planks,
					"x x", "xxx");
			}
		});
		for (int glass = 0; glass < 17; glass++) {
			ItemStack pane = glass == 0 ? new ItemStack(Blocks.GLASS_PANE)
				: new ItemStack(Blocks.STAINED_GLASS_PANE, 1, glass - 1);
			addDrinkware(VesselType.TANKARD, MaterialType.GLASS, glass, 6, pane,
				"x x", "x x", " xx");
			addDrinkware(VesselType.WINE_GLASS, MaterialType.GLASS, glass, 8, pane,
				"x x", " x ", " x ");
			addDrinkware(VesselType.SPIRIT_GLASS, MaterialType.GLASS, glass, 24, pane,
				"x x", " x ", "xxx");
			addDrinkware(VesselType.SHOT_GLASS, MaterialType.GLASS, glass, 40, pane,
				"x x", "xxx");
		}
		for (MetalVariant metal : ItemDrinkware.getAvailableMetals()) {
			int index = ItemDrinkware.getMetalIndex(metal);
			addDrinkware(VesselType.TANKARD, MaterialType.METAL, index, 4, metal.getIngotOreName(),
				"x x", "x x", " xx");
			addDrinkware(VesselType.MUG, MaterialType.METAL, index, 4, metal.getIngotOreName(),
				"x x", "xxx");
		}
		addDrinkware(VesselType.MUG, MaterialType.CLAY, 0, 4, Items.BRICK, "x x", "xxx");
	}

	private static void addDrinkware(VesselType vessel, MaterialType material, int variant, int outputCount,
			Object ingredient, String... pattern) {
		Object[] args = new Object[pattern.length + 2];
		for (int i = 0; i < pattern.length; i++) args[i] = pattern[i];
		args[pattern.length] = Character.valueOf('x');
		args[pattern.length + 1] = ingredient;
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ItemObjectHolder.drinkware, outputCount,
			ItemDrinkware.getMetadata(vessel, material, variant)), args));
	}
}
