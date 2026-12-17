package zone.moddev.mc.ironagebrewing.integration.crafttweaker;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import zone.moddev.mc.ironagebrewing.api.FoudreBrewingRegistry;
import zone.moddev.mc.ironagebrewing.api.FoudreBrewingRegistry.IngredientRequirement;
import zone.moddev.mc.ironagebrewing.api.PotStillDistillingRegistry;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityFoudre;

import minetweaker.IUndoableAction;
import minetweaker.MineTweakerAPI;
import minetweaker.MineTweakerImplementationAPI;
import minetweaker.api.item.IIngredient;
import minetweaker.api.item.IItemStack;
import minetweaker.api.liquid.ILiquidStack;
import minetweaker.api.minecraft.MineTweakerMC;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

/** CraftTweaker loads scripts after the base and add-on recipes have been collected. */
public final class BrewingScripts {
	private static boolean changed;
	private static Runnable refreshRecipes;

	private BrewingScripts() { }

	public static void register() {
		MineTweakerAPI.registerClass(Foudre.class);
		MineTweakerAPI.registerClass(PotStill.class);
		MineTweakerImplementationAPI.onPostReload(event -> {
			if (changed && refreshRecipes != null) {
				refreshRecipes.run();
			}
			changed = false;
		});
	}

	/** Refresh JEI once after rollback and reapplication, including a reload with an empty scripts folder. */
	public static void onRecipesChanged(Runnable refresh) {
		refreshRecipes = refresh;
	}

	@ZenClass("mods.ironagebrewing.Foudre")
	public static final class Foudre {
		@ZenMethod
		public static void addRecipe(String id, ILiquidStack input, ILiquidStack output, int ticks,
				IIngredient[] ingredients) {
			edit("Add foudre recipe " + id, () -> FoudreBrewingRegistry.addBatch(id,
				fluid(input), fluid(output), ticks, requirements(ingredients)));
		}

		@ZenMethod
		public static void removeRecipe(String id) {
			edit("Remove foudre recipe " + id, () -> FoudreBrewingRegistry.removeBatch(id));
		}

		@ZenMethod
		public static void listRecipes() {
			FoudreBrewingRegistry.getRecipes().forEach(recipe ->
				MineTweakerAPI.logInfo(recipe.getId() + " -> " + recipe.getOutput().getName()));
		}
	}

	@ZenClass("mods.ironagebrewing.PotStill")
	public static final class PotStill {
		@ZenMethod
		public static void addRecipe(ILiquidStack input, ILiquidStack output) {
			edit("Add pot still recipe for " + name(input), () ->
				PotStillDistillingRegistry.registerFirstPass(fluid(input), fluid(output)));
		}

		@ZenMethod
		public static void removeRecipe(ILiquidStack input) {
			edit("Remove pot still recipe for " + name(input), () ->
				PotStillDistillingRegistry.removeFirstPass(fluid(input)));
		}

		private static String name(ILiquidStack input) {
			return input == null ? "missing input" : input.getName();
		}
	}

	private static Fluid fluid(ILiquidStack liquid) {
		FluidStack stack = liquid == null ? null : MineTweakerMC.getLiquidStack(liquid);

		if (stack == null || stack.getFluid() == null || stack.tag != null || stack.amount != 1) {
			throw new IllegalArgumentException("Use a plain liquid without a multiplier or tag. The vessel handles volume and quality.");
		}

		return stack.getFluid();
	}

	private static List<IngredientRequirement> requirements(IIngredient[] ingredients) {
		if (ingredients == null || ingredients.length == 0 || ingredients.length > TileEntityFoudre.INGREDIENT_SLOTS) {
			throw new IllegalArgumentException("Supply one ingredient per foudre slot");
		}

		List<IngredientRequirement> result = new ArrayList<>();
		for (IIngredient ingredient : ingredients) {
			if (ingredient == null || ingredient.hasTransformers()) {
				throw new IllegalArgumentException("Expected an item or ore dictionary entry without a transformer");
			}

			List<IItemStack> examples = ingredient.getItems();
			if (examples == null || examples.isEmpty()) {
				throw new IllegalArgumentException("The ingredient has no matching items");
			}

			int count = ingredient.getAmount();
			List<ItemStack> alternatives = new ArrayList<>();

			for (IItemStack example : examples) {
				ItemStack item = MineTweakerMC.getItemStack(example);
				if (item != null && count > 0 && count <= item.getMaxStackSize()) {
					alternatives.add(item);
				}
			}

			if (alternatives.isEmpty()) {
				throw new IllegalArgumentException("No matching item fits a single slot for " + ingredient);
			}

			// The foudre can split the required count over several slots. Check each item's conditions independently.
			result.add(new IngredientRequirement(alternatives, count, stack -> {
				ItemStack sample = stack.copy();
				sample.stackSize = count;
				return ingredient.matches(MineTweakerMC.getIItemStack(sample));
			}));
		}

		return result;
	}

	private static void edit(String description, Supplier<Runnable> change) {
		try {
			MineTweakerAPI.apply(new IUndoableAction() {
				private Runnable restore;

				@Override public void apply() {
					restore = change.get();
					changed = true;
				}

				@Override public void undo() {
					restore.run();
					changed = true;
				}

				@Override public boolean canUndo() { return true; }
				@Override public String describe() { return description; }
				@Override public String describeUndo() { return "Undo " + description; }
				@Override public Object getOverrideKey() { return null; }
			});
		} catch (IllegalArgumentException error) {
			MineTweakerAPI.logError(description + " failed. " + error.getMessage());
		}
	}
}
