package zone.moddev.mc.ironagebrewing.init;

import static zone.moddev.mc.ironagebrewing.api.BrewingContributionRegistry.registerIngredient;

/** Adds local crops to the same foudre recipes as vanilla and add-on ingredients. */
public final class BiomeBrewingIngredients {
	private BiomeBrewingIngredients() { }

	public static void registerBiomesOPlenty() {
		registerIngredient("honey", "biomesoplenty:filled_honeycomb", 0);
		registerIngredient("fruit.wild_berry", "biomesoplenty:berries", 0);
		registerIngredient("fruit.pear", "biomesoplenty:pear", 0);
		registerIngredient("fruit.peach", "biomesoplenty:peach", 0);
		registerIngredient("fruit.persimmon", "biomesoplenty:persimmon", 0);
		registerIngredient("turnip", "biomesoplenty:turnip", 0);

		// Wild rice, river cane and lavender share block items with unrelated plants.
		registerIngredient("rice", "biomesoplenty:plant_1", 3);
		registerIngredient("cane", "biomesoplenty:plant_1", 5);
		registerIngredient("mead_spices", "biomesoplenty:flower_1", 0);
	}

	public static void registerNatura() {
		// Barley can replace wheat in both plain ale and mixed grain batches.
		registerIngredient("ale_grains", "natura:materials", 0);
		registerIngredient("grains", "natura:materials", 0);

		registerIngredient("fruit.raspberry", "natura:edibles", 2);
		registerIngredient("fruit.blueberry", "natura:edibles", 3);
		registerIngredient("fruit.blackberry", "natura:edibles", 4);
		registerIngredient("fruit.maloberry", "natura:edibles", 5);
		registerIngredient("fruit.blightberry", "natura:edibles", 6);
		registerIngredient("fruit.duskberry", "natura:edibles", 7);
		registerIngredient("fruit.skyberry", "natura:edibles", 8);
		registerIngredient("fruit.stingberry", "natura:edibles", 9);
		registerIngredient("fruit.potash", "natura:edibles", 10);
		registerIngredient("fruit.cactus_fruit", "natura:saguaro_fruit_item", 0);
		registerIngredient("fruit.cactus_fruit", "natura:saguaro_fruit", 0);
	}
}
