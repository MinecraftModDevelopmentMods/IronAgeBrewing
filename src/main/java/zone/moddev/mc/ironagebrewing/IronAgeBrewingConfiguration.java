package zone.moddev.mc.ironagebrewing;

/** Small prototype configuration, retaining donor time and drink-value defaults. */
public final class IronAgeBrewingConfiguration {
	public static boolean ENABLE_DRINK_EFFECTS = true;
	public static int DRINK_EFFECT_RECOVERY_TICKS = 1200;
	public static int DRINK_VALUE_PERCENT = 100;
	public static int DRINK_TIME_MULTIPLIER = 10;
	public static boolean INTEGRATION_BIOMESOPLENTY = true;
	public static boolean INTEGRATION_NATURA = true;
	public static boolean INTEGRATION_FORESTRY = true;
	public static boolean INTEGRATION_IMMERSIVEENGINEERING = true;

	private IronAgeBrewingConfiguration() { }

	public static int scaleDrinkTicks(int ticks) { return scaleDrinkTicks((long)ticks); }

	public static int scaleDrinkTicks(long ticks) {
		if (ticks <= 0L) return 0;
		long scaled = ticks * Math.max(1, DRINK_TIME_MULTIPLIER) / 10;
		return (int)Math.min(Integer.MAX_VALUE, Math.max(1L, scaled));
	}
}
