package zone.moddev.mc.ironagebrewing;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

/** Server settings are read before content registration; GUI edits are saved for the next game start. */
public final class IronAgeBrewingConfiguration {
	private static Configuration configuration;

	public static boolean ENABLE_DRINK_EFFECTS = true;
	public static int DRINK_EFFECT_RECOVERY_TICKS = 1200;
	public static int DRINK_VALUE_PERCENT = 100;
	public static int DRINK_TIME_MULTIPLIER = 10;
	public static boolean INTEGRATION_BIOMESOPLENTY = true;
	public static boolean INTEGRATION_NATURA = true;
	public static boolean INTEGRATION_FORESTRY = true;
	public static boolean INTEGRATION_IMMERSIVEENGINEERING = true;

	private IronAgeBrewingConfiguration() { }

	public static void load(File file) {
		configuration = new Configuration(file);
		configuration.load();

		DRINK_TIME_MULTIPLIER = configuration.getInt("drinkTimeMultiplier", "brewing", 10, 1, 1000,
			"Brewing, ageing and distilling time in tenths: 10 is normal; 1 is ten times faster. Applies to new batches.",
			"config.ironagebrewing.time_multiplier");
		DRINK_VALUE_PERCENT = configuration.getInt("drinkValuePercent", "brewing", 100, 1, 1000,
			"Drink value as a percentage of the normal value.", "config.ironagebrewing.drink_value");

		ENABLE_DRINK_EFFECTS = configuration.getBoolean("enableDrinkEffects", "drink_effects", true,
			"Enable the effects of consuming alcoholic drinks.", "config.ironagebrewing.enable_drink_effects");
		DRINK_EFFECT_RECOVERY_TICKS = configuration.getInt("recoveryTicks", "drink_effects", 1200, 1, Integer.MAX_VALUE,
			"Ticks between recovery steps for drink effects; 20 ticks is one second.", "config.ironagebrewing.recovery_ticks");

		INTEGRATION_BIOMESOPLENTY = configuration.getBoolean("biomesOPlenty", "wood_integrations", true,
			"Enable Biomes O' Plenty wood variants when that mod is installed.", "config.ironagebrewing.biomes_o_plenty");
		INTEGRATION_NATURA = configuration.getBoolean("natura", "wood_integrations", true,
			"Enable Natura wood variants when that mod is installed.", "config.ironagebrewing.natura");
		INTEGRATION_FORESTRY = configuration.getBoolean("forestry", "wood_integrations", true,
			"Enable Forestry wood variants when that mod is installed.", "config.ironagebrewing.forestry");
		INTEGRATION_IMMERSIVEENGINEERING = configuration.getBoolean("immersiveEngineering", "wood_integrations", true,
			"Enable Immersive Engineering wood variants when that mod is installed.", "config.ironagebrewing.immersive_engineering");

		for (String category : configuration.getCategoryNames()) {
			configuration.getCategory(category).setLanguageKey("config.ironagebrewing." + category)
				.setRequiresMcRestart(true);
		}

		if (configuration.hasChanged()) configuration.save();
	}

	public static Configuration getConfiguration() {
		return configuration;
	}

	public static int scaleDrinkTicks(int ticks) { return scaleDrinkTicks((long)ticks); }

	public static int scaleDrinkTicks(long ticks) {
		if (ticks <= 0L) return 0;
		long scaled = ticks * Math.max(1, DRINK_TIME_MULTIPLIER) / 10;
		return (int)Math.min(Integer.MAX_VALUE, Math.max(1L, scaled));
	}
}
