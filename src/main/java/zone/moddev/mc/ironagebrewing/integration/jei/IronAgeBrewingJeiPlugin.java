package zone.moddev.mc.ironagebrewing.integration.jei;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import zone.moddev.mc.ironagebrewing.BlockObjectHolder;
import zone.moddev.mc.ironagebrewing.IronAgeBrewing;
import zone.moddev.mc.ironagebrewing.api.FoudreBrewingRegistry;
import zone.moddev.mc.ironagebrewing.api.FoudreBrewingRegistry.FoudreBrewingRecipe;
import zone.moddev.mc.ironagebrewing.api.PotStillDistillingRegistry;
import zone.moddev.mc.ironagebrewing.api.PotStillDistillingRegistry.DistillationJeiRecipe;
import zone.moddev.mc.ironagebrewing.api.container.ContainerFoudre;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityFoudre;
import zone.moddev.mc.ironagebrewing.client.gui.GuiFoudre;
import zone.moddev.mc.ironagebrewing.client.gui.GuiPotStill;
import zone.moddev.mc.ironagebrewing.integration.crafttweaker.BrewingScripts;

import mezz.jei.api.BlankModPlugin;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.IJeiHelpers;
import mezz.jei.api.IJeiRuntime;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.IRecipeRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.recipe.transfer.IRecipeTransferRegistry;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.ForgeModContainer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.UniversalBucket;
import net.minecraftforge.fml.common.Loader;

@JEIPlugin
public final class IronAgeBrewingJeiPlugin extends BlankModPlugin {
	public static final String FOUDRE_BREWING_UID = IronAgeBrewing.MODID + ".foudre_brewing";
	public static final String POT_STILL_DISTILLING_UID = IronAgeBrewing.MODID + ".pot_still_distilling";
	private final List<Object> displayed = new ArrayList<>();
	private final Set<Fluid> hidden = new HashSet<>();
	private IJeiHelpers helpers;

	@Override
	public void register(IModRegistry registry) {
		helpers = registry.getJeiHelpers();
		IGuiHelper guiHelper = helpers.getGuiHelper();
		registry.addRecipeCategories(new FoudreRecipeCategory(guiHelper));
		registry.addRecipeCategories(new PotStillRecipeCategory(guiHelper));
		registry.addRecipeHandlers(new FoudreRecipeHandler());
		registry.addRecipeHandlers(new PotStillRecipeHandler());
		hidden.clear();
		collectRecipes();
		registry.addRecipes(new ArrayList<>(displayed));
		registry.addRecipeClickArea(GuiFoudre.class, GuiFoudre.RECIPE_CLICK_X, GuiFoudre.RECIPE_CLICK_Y,
			GuiFoudre.RECIPE_CLICK_WIDTH, GuiFoudre.RECIPE_CLICK_HEIGHT, FOUDRE_BREWING_UID);
		registry.addRecipeClickArea(GuiPotStill.class, GuiPotStill.RECIPE_CLICK_X, GuiPotStill.RECIPE_CLICK_Y,
			GuiPotStill.RECIPE_CLICK_WIDTH, GuiPotStill.RECIPE_CLICK_HEIGHT, POT_STILL_DISTILLING_UID);
		registry.addAdvancedGuiHandlers(new FoudreGuiHandler());

		IRecipeTransferRegistry transferRegistry = registry.getRecipeTransferRegistry();
		transferRegistry.addRecipeTransferHandler(ContainerFoudre.class, FOUDRE_BREWING_UID, 0,
			TileEntityFoudre.INGREDIENT_SLOTS, TileEntityFoudre.INGREDIENT_SLOTS, 36);

		for (Block foudre : BlockObjectHolder.foudre_wood_ironage.values()) {
			if (foudre != null) {
				registry.addRecipeCategoryCraftingItem(new ItemStack(foudre), FOUDRE_BREWING_UID);
			}
		}

		for (Block potStill : BlockObjectHolder.pot_still_wood_ironage.values()) {
			if (potStill != null) {
				registry.addRecipeCategoryCraftingItem(new ItemStack(potStill), POT_STILL_DISTILLING_UID);
			}
		}
	}

	@Override
	public void onRuntimeAvailable(IJeiRuntime runtime) {
		if (Loader.isModLoaded("MineTweaker3")) {
			BrewingScripts.onRecipesChanged(() ->
				Minecraft.getMinecraft().addScheduledTask(() -> refresh(runtime.getRecipeRegistry())));
		}
	}

	private void refresh(IRecipeRegistry registry) {
		// JEI removes recipes by object identity. The still creates new display objects on each query.
		displayed.forEach(registry::removeRecipe);
		collectRecipes();
		displayed.forEach(registry::addRecipe);
	}

	private void collectRecipes() {
		List<FoudreBrewingRecipe> batches = FoudreBrewingRegistry.getRecipes();
		List<DistillationJeiRecipe> spirits = PotStillDistillingRegistry.getJeiRecipes();
		Set<Fluid> reachable = findReachableFluids(batches, spirits);

		displayed.clear();
		displayed.addAll(filterFoudreRecipes(batches, reachable));
		displayed.addAll(filterDistillationRecipes(spirits, reachable));
		updateFluidBuckets(reachable);
	}

	private static Set<Fluid> findReachableFluids(List<FoudreBrewingRecipe> foudreRecipes,
			List<DistillationJeiRecipe> distillationRecipes) {
		Set<Fluid> reachable = new HashSet<Fluid>();
		reachable.add(FluidRegistry.WATER);
		boolean changed;

		do {
			changed = false;
			for (FoudreBrewingRecipe recipe : foudreRecipes) {
				if (reachable.contains(recipe.getInput())) {
					changed |= reachable.add(recipe.getOutput());
				}
			}
			for (DistillationJeiRecipe recipe : distillationRecipes) {
				FluidStack input = recipe.getInput();
				FluidStack output = recipe.getOutput();

				if (input != null && output != null && reachable.contains(input.getFluid())) {
					changed |= reachable.add(output.getFluid());
				}
			}
		} while (changed);

		return reachable;
	}

	private static List<FoudreBrewingRecipe> filterFoudreRecipes(List<FoudreBrewingRecipe> recipes,
			Set<Fluid> reachableFluids) {
		List<FoudreBrewingRecipe> available = new ArrayList<FoudreBrewingRecipe>();

		for (FoudreBrewingRecipe recipe : recipes) {
			if (reachableFluids.contains(recipe.getInput()) && reachableFluids.contains(recipe.getOutput())) {
				available.add(recipe);
			}
		}

		return available;
	}

	private static List<DistillationJeiRecipe> filterDistillationRecipes(List<DistillationJeiRecipe> recipes,
			Set<Fluid> reachableFluids) {
		List<DistillationJeiRecipe> available = new ArrayList<DistillationJeiRecipe>();

		for (DistillationJeiRecipe recipe : recipes) {
			FluidStack input = recipe.getInput();
			FluidStack output = recipe.getOutput();

			if (input != null && output != null && reachableFluids.contains(input.getFluid())
					&& reachableFluids.contains(output.getFluid())) {
				available.add(recipe);
			}
		}

		return available;
	}

	private void updateFluidBuckets(Set<Fluid> reachableFluids) {
		if (!FluidRegistry.isUniversalBucketEnabled() || ForgeModContainer.getInstance().universalBucket == null) {
			return;
		}

		Set<Fluid> registeredFluids = new HashSet<Fluid>(FoudreBrewingRegistry.getRegisteredFluids());
		registeredFluids.addAll(PotStillDistillingRegistry.getRegisteredSpirits());

		for (Fluid fluid : registeredFluids) {
			if (!FluidRegistry.getBucketFluids().contains(fluid)) continue;

			boolean hide = !reachableFluids.contains(fluid);
			if (hide == hidden.contains(fluid)) continue;

			FluidStack stack = new FluidStack(fluid, Fluid.BUCKET_VOLUME);
			ItemStack bucket = UniversalBucket.getFilledBucket(ForgeModContainer.getInstance().universalBucket, fluid);

			if (hide) {
				hidden.add(fluid);
				helpers.getIngredientBlacklist().addIngredientToBlacklist(stack);
				helpers.getItemBlacklist().addItemToBlacklist(bucket);
			} else {
				hidden.remove(fluid);
				helpers.getIngredientBlacklist().removeIngredientFromBlacklist(stack);
				helpers.getItemBlacklist().removeItemFromBlacklist(bucket);
			}
		}
	}
}
