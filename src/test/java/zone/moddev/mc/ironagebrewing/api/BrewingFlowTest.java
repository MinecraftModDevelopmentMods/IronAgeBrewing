package zone.moddev.mc.ironagebrewing.api;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.BeforeClass;
import org.junit.Test;

import zone.moddev.mc.ironagebrewing.api.FoudreBrewingRegistry.FoudreBrewingRecipe;
import zone.moddev.mc.ironagebrewing.api.FoudreBrewingRegistry.IngredientRequirement;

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

	@Test public void replacingThenUndoingABatchRestoresMatchingOrder() {
		List<FoudreBrewingRecipe> before = new ArrayList<>(FoudreBrewingRegistry.getRecipes());
		Runnable restore = FoudreBrewingRegistry.removeBatch("ale");

		try {
			IngredientRequirement fruit = new IngredientRequirement(
				Collections.singletonList(new ItemStack(Items.APPLE)), 2, ItemStack::hasDisplayName);
			Runnable remove = FoudreBrewingRegistry.addBatch("ale", FluidRegistry.WATER,
				FoudreBrewingRegistry.ale, 1200, Collections.singletonList(fruit));

			try {
				FluidStack water = new FluidStack(FluidRegistry.WATER, 128000);
				ItemStack[] apples = { new ItemStack(Items.APPLE), new ItemStack(Items.APPLE) };
				assertNull(FoudreBrewingRegistry.findMatchingRecipe(water, apples, 128000));

				for (ItemStack apple : apples) apple.setStackDisplayName("Orchard");
				FoudreBrewingRecipe batch = FoudreBrewingRegistry.findMatchingRecipe(water, apples, 128000);
				assertEquals("ale", batch.getId());
				assertFalse(batch.matchesFluid(new FluidStack(water, 127999), 128000));
				batch.consumeIngredients(apples);
				assertNull(apples[0]);
				assertNull(apples[1]);
			} finally {
				remove.run();
			}
		} finally {
			restore.run();
		}

		assertEquals(before, FoudreBrewingRegistry.getRecipes());
	}

	@Test public void infusionKeepsTheOriginalVolumeAndBaseDrink() {
		IngredientRequirement spice = new IngredientRequirement(
			Collections.singletonList(new ItemStack(Items.SUGAR)), 1, null);
		Runnable remove = FoudreBrewingRegistry.addBatch("pack_infusion", FoudreBrewingRegistry.ale,
			FoudreBrewingRegistry.mead, 1200, Collections.singletonList(spice));

		try {
			FluidStack ale = new FluidStack(FoudreBrewingRegistry.ale, 1751);
			ItemStack[] ingredients = { new ItemStack(Items.SUGAR) };
			FoudreBrewingRecipe recipe = FoudreBrewingRegistry.findMatchingRecipe(ale, ingredients, 128000);
			FluidStack result = FoudreBrewingRegistry.createBrewedFluid(recipe, ale, 128000);

			assertSame(FoudreBrewingRegistry.mead, result.getFluid());
			assertEquals(1751, result.amount);
			assertSame(ale.getFluid(), FoudreBrewingRegistry.getInfusionBase(result).getFluid());
		} finally {
			remove.run();
		}
	}

	@Test public void changingAFirstPassDoesNotChangeRedistillationOrTheOriginalAfterUndo() {
		FluidStack input = new FluidStack(FoudreBrewingRegistry.mead, 6000);
		Runnable restore = PotStillDistillingRegistry.removeFirstPass(input.getFluid());

		try {
			assertFalse(PotStillDistillingRegistry.canAcceptInput(input));
			Runnable remove = PotStillDistillingRegistry.registerFirstPass(input.getFluid(), PotStillDistillingRegistry.rum);

			try {
				PotStillDistillingRegistry.DistillationResult result = PotStillDistillingRegistry.findResult(input, 1000);
				assertSame(PotStillDistillingRegistry.rum, result.getOutput());
				assertEquals(1000, result.getOutputAmount());
				assertTrue(PotStillDistillingRegistry.canAcceptInput(new FluidStack(result.getOutput(), 1000)));
			} finally {
				remove.run();
			}
		} finally {
			restore.run();
		}

		assertSame(PotStillDistillingRegistry.honeySpirit, PotStillDistillingRegistry.findResult(input, 1000).getOutput());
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
