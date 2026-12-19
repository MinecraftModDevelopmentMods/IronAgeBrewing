package zone.moddev.mc.ironagebrewing.init;

import static org.junit.Assert.*;

import org.junit.BeforeClass;
import org.junit.Test;

import zone.moddev.mc.ironagebrewing.api.BrewingContributionRegistry;
import zone.moddev.mc.ironagebrewing.api.FoudreBrewingRegistry;
import zone.moddev.mc.ironagebrewing.api.FoudreBrewingRegistry.FoudreBrewingRecipe;

import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

public class BiomeBrewingIngredientsTest {
	private static final int CAPACITY = 128000;

	@BeforeClass
	public static void prepareCatalogue() {
		Bootstrap.register();
		FoudreBrewingRegistry.registerFluids();

		// Only supply some of the crops. Missing items must leave the other recipes usable.
		String[] crops = { "biomesoplenty:filled_honeycomb", "biomesoplenty:plant_1", "biomesoplenty:flower_1",
			"natura:materials", "natura:edibles", "harvestcraft:honeyitem" };

		for (int i = 0; i < crops.length; i++) {
			ResourceLocation name = new ResourceLocation(crops[i]);
			Item.REGISTRY.register(10000 + i, name, new Item().setRegistryName(name));
		}

		BiomeBrewingIngredients.registerBiomesOPlenty();
		BiomeBrewingIngredients.registerNatura();
		BrewingContributionRegistry.registerIngredient("honey", "harvestcraft:honeyitem", 0);
		FoudreBrewingRegistry.initRecipes();
	}

	@Test
	public void onlyWildRiceAndRiverCaneMatchTheirPlantVariants() {
		assertEquals("rice_wine", match(crop("biomesoplenty:plant_1", 64, 3)).getId());
		assertEquals("cane_wash", match(crop("biomesoplenty:plant_1", 64, 5)).getId());
		assertNull(match(crop("biomesoplenty:plant_1", 64, 4)));
	}

	@Test
	public void barleyAndBerriesUseTheirOwnRecipes() {
		assertEquals("ale", match(new ItemStack(Items.WHEAT, 64)).getId());
		assertEquals("ale", match(crop("natura:materials", 64, 0)).getId());
		assertEquals("maloberry_drink", match(crop("natura:edibles", 64, 5)).getId());
		assertEquals("potash_drink", match(crop("natura:edibles", 64, 10)).getId());
		assertNull(match(crop("natura:edibles", 64, 1)));
	}

	@Test
	public void honeyWorksWithOtherModsAndConsumesOnlyTheBatchAmounts() {
		ItemStack[] batch = { crop("biomesoplenty:filled_honeycomb", 33, 0), crop("natura:materials", 32, 0) };
		FoudreBrewingRecipe braggot = match(batch);
		assertEquals("braggot", braggot.getId());
		braggot.consumeIngredients(batch);
		assertEquals(1, batch[0].stackSize);
		assertNull(batch[1]);

		ItemStack lavender = crop("biomesoplenty:flower_1", 8, 0);
		assertEquals("metheglin", match(crop("harvestcraft:honeyitem", 32, 0), lavender).getId());
		assertEquals("mead", match(crop("biomesoplenty:filled_honeycomb", 32, 0)).getId());
	}

	private static ItemStack crop(String name, int count, int metadata) {
		return new ItemStack(Item.getByNameOrId(name), count, metadata);
	}

	private static FoudreBrewingRecipe match(ItemStack... ingredients) {
		FluidStack water = new FluidStack(FluidRegistry.WATER, CAPACITY);
		return FoudreBrewingRegistry.findMatchingRecipe(water, ingredients, CAPACITY);
	}
}
