package zone.moddev.mc.ironagebrewing.api;

import java.util.Objects;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;

/** A drink with optional ageing stages. Thresholds are loaded server ticks from fresh. */
public final class DrinkDefinition {
	public final ResourceLocation id;
	public final Fluid fluid;
	public final double strength;
	public final int nourishmentPerServing;
	final String[] stageNames;
	final int[] thresholds;

	public DrinkDefinition(ResourceLocation id, Fluid fluid, double strength, int nourishmentPerServing,
			String[] stageNames, int[] thresholds) {
		this.id = Objects.requireNonNull(id);
		this.fluid = Objects.requireNonNull(fluid);
		if (!Double.isFinite(strength) || strength < 0 || nourishmentPerServing < 0
				|| stageNames == null || thresholds == null
				|| stageNames.length != thresholds.length || thresholds.length == 1
				|| thresholds.length > 0 && thresholds[0] != 0) {
			throw new IllegalArgumentException("Invalid drink " + id);
		}
		for (int i = 0; i < thresholds.length; i++) {
			if (stageNames[i] == null || stageNames[i].trim().isEmpty() || i > 0 && thresholds[i] <= thresholds[i - 1]) {
				throw new IllegalArgumentException("Invalid drink stage for " + id);
			}
		}
		this.strength = strength;
		this.nourishmentPerServing = nourishmentPerServing;
		this.stageNames = stageNames.clone();
		this.thresholds = thresholds.clone();
	}
}
