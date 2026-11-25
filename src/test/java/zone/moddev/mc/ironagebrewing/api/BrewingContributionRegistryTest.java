package zone.moddev.mc.ironagebrewing.api;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.BeforeClass;
import org.junit.Test;

import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

public class BrewingContributionRegistryTest {
	@BeforeClass public static void bootstrap() { Bootstrap.register(); }

	@Test public void drinkContributionsRegisterAgeingAndDefensivelyCopyStages() {
		ResourceLocation texture = new ResourceLocation("minecraft", "blocks/water_still");
		Fluid fluid = new Fluid("iab_test_drink", texture, texture);
		assertTrue(FluidRegistry.registerFluid(fluid));
		String[] names = { "Fresh", "Mature" };
		int[] thresholds = { 0, 80 };

		DrinkDefinition drink = new DrinkDefinition(new ResourceLocation("fixture", "test_drink"), fluid,
			0.2D, 1, names, thresholds);
		BrewingContributionRegistry.registerDrink(drink);
		names[1] = "Changed";
		thresholds[1] = 800;
		BrewingContributionRegistry.appendAgeProfiles();

		assertSame(drink, BrewingContributionRegistry.findDrink(fluid));
		assertEquals("Mature", drink.stageNames[1]);
		assertTrue(FoudreBrewingRegistry.isAgeable(new FluidStack(fluid, 1000)));
		assertEquals(80, FoudreBrewingRegistry.getAgeProgressTotal(new FluidStack(fluid, 1000)));
	}

	@Test public void contributionIsResolvedBeforeCatalogueFinalizationAndKeepsFluidNbt() {
		BrewingContributionRegistry.registerIngredient("unit_test", "minecraft:apple", 0);
		List<ItemStack> alternatives = new ArrayList<ItemStack>();
		BrewingContributionRegistry.appendIngredients("unit_test", alternatives);
		assertEquals(1, alternatives.size());
		assertSame(Items.APPLE, alternatives.get(0).getItem());
		BrewingContributionRegistry.appendIngredients("unit_test", alternatives);
		assertEquals(1, alternatives.size());

		FluidStack original = new FluidStack(FluidRegistry.WATER, 750);
		original.tag = new NBTTagCompound();
		original.tag.setInteger("DonorAgeTicks", 91);
		FluidStack restored = FluidStack.loadFluidStackFromNBT(original.writeToNBT(new NBTTagCompound()));
		assertNotNull(restored);
		assertEquals(750, restored.amount);
		assertEquals(91, restored.tag.getInteger("DonorAgeTicks"));
	}
}
