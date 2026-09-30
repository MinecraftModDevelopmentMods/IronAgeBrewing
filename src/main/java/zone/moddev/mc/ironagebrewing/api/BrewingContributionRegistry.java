package zone.moddev.mc.ironagebrewing.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;

/** Addons register inputs during init; IAB resolves them before post-init catalogue finalisation. */
public final class BrewingContributionRegistry {
	public static final class Input {
		public final String registryName;
		public final int metadata;
		public final int count;
		public Input(String registryName, int metadata, int count) {
			if (registryName == null || registryName.isEmpty() || count <= 0)
				throw new IllegalArgumentException("Invalid brewing input");
			this.registryName = registryName;
			this.metadata = metadata;
			this.count = count;
		}
	}

	private static final class Recipe {
		final String id;
		final String name;
		final Fluid output;
		final int ticks;
		final Input[] inputs;
		Recipe(String id, String name, Fluid output, int ticks, Input[] inputs) {
			this.id = id;
			this.name = name;
			this.output = output;
			this.ticks = ticks;
			this.inputs = inputs.clone();
		}
	}

	private static final Map<String, List<Input>> INGREDIENTS = new LinkedHashMap<String, List<Input>>();
	private static final List<Recipe> RECIPES = new ArrayList<Recipe>();
	private static final Map<Item, ItemStack> CONTAINER_REMAINDERS = new LinkedHashMap<Item, ItemStack>();
	private static boolean frozen;
	private BrewingContributionRegistry() { }

	public static synchronized void registerIngredient(String group, String registryName, int metadata) {
		if (frozen || group == null || group.isEmpty()) throw new IllegalStateException("Brewing catalogue frozen");
		List<Input> list = INGREDIENTS.get(group);
		if (list == null) { list = new ArrayList<Input>(); INGREDIENTS.put(group, list); }
		list.add(new Input(registryName, metadata, 1));
	}

	public static synchronized void registerWaterRecipe(String id, String name, Fluid output, int ticks,
			Input... inputs) {
		if (frozen || id == null || id.isEmpty() || output == null || ticks <= 0
				|| inputs == null || inputs.length == 0) throw new IllegalStateException("Invalid brewing recipe");
		for (Recipe existing : RECIPES) if (existing.id.equals(id))
			throw new IllegalStateException("Duplicate addon brewing recipe: " + id);
		RECIPES.add(new Recipe(id, name, output, ticks, inputs));
	}

	public static synchronized void registerContainerRemainder(Item consumed, ItemStack remainder) {
		if (frozen || consumed == null || CONTAINER_REMAINDERS.containsKey(consumed))
			throw new IllegalStateException("Invalid container remainder registration");
		CONTAINER_REMAINDERS.put(consumed, remainder == null ? null : remainder.copy());
	}

	static synchronized boolean hasContainerRemainderPolicy(Item consumed) {
		return CONTAINER_REMAINDERS.containsKey(consumed);
	}

	static synchronized ItemStack containerRemainder(Item consumed) {
		ItemStack result = CONTAINER_REMAINDERS.get(consumed);
		return result == null ? null : result.copy();
	}

	static synchronized void appendIngredients(String group, List<ItemStack> destination) {
		List<Input> list = INGREDIENTS.get(group);
		if (list == null) return;
		for (Input input : list) {
			Item item = Item.getByNameOrId(input.registryName);
			if (item == null) continue;
			boolean duplicate = false;
			for (ItemStack existing : destination) if (existing.getItem() == item
					&& existing.getItemDamage() == input.metadata) { duplicate = true; break; }
			if (!duplicate) destination.add(new ItemStack(item, 1, input.metadata));
		}
	}

	static synchronized void appendRecipes() {
		for (Recipe recipe : RECIPES) FoudreBrewingRegistry.addContributedWaterRecipe(
			recipe.id, recipe.name, recipe.output, recipe.ticks, recipe.inputs);
		frozen = true;
	}
}
