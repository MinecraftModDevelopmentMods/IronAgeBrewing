package zone.moddev.mc.ironagebrewing.api;

import static org.junit.Assert.*;

import org.junit.BeforeClass;
import org.junit.Test;

import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

/** Pure catalogue/FluidStack contract; world and GUI tests run in Forge. */
public class BrewingFlowTest {
	@BeforeClass public static void prepare() {
		Bootstrap.register();
		FoudreBrewingRegistry.registerFluids();
		PotStillDistillingRegistry.registerFluids();
		FoudreBrewingRegistry.initRecipes();
		PotStillDistillingRegistry.initRecipes();
	}

	@Test public void fullFoudreOfWaterBrewsSugarWashForPotStillWithoutChangingVolume() {
		ItemStack[] ingredients = { new ItemStack(Items.SUGAR, 64) };
		FluidStack water = new FluidStack(FluidRegistry.WATER, 128000);
		FoudreBrewingRegistry.FoudreBrewingRecipe recipe =
			FoudreBrewingRegistry.findMatchingRecipe(water, ingredients, 128000);
		assertNotNull(recipe);
		assertEquals("sugar_wash", recipe.getId());
		FluidStack brewed = FoudreBrewingRegistry.createBrewedFluid(recipe, water, 128000);
		assertNotNull(brewed);
		assertEquals("ironagefurniture_sugar_wash", brewed.getFluid().getName());
		assertEquals(128000, brewed.amount);
		NBTTagCompound saved = brewed.writeToNBT(new NBTTagCompound());
		FluidStack loaded = FluidStack.loadFluidStackFromNBT(saved);
		assertNotNull(loaded);
		assertEquals(saved, loaded.writeToNBT(new NBTTagCompound()));
		PotStillDistillingRegistry.DistillationResult result =
			PotStillDistillingRegistry.findResult(loaded, 128000);
		assertNotNull(result);
		FluidStack spirit = result.createOutputStack();
		assertEquals("ironagefurniture_rum", spirit.getFluid().getName());
		assertEquals(loaded.amount / 6, spirit.amount);
	}
}
