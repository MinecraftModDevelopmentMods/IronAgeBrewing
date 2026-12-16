package zone.moddev.mc.ironagebrewing.api.surface;

import static org.junit.Assert.*;

import org.junit.BeforeClass;
import org.junit.Test;

import zone.moddev.mc.ironagebrewing.api.FoudreBrewingRegistry;
import zone.moddev.mc.ironagebrewing.api.Items.DrinkContainerHelper;
import zone.moddev.mc.ironagebrewing.api.Items.ItemDrinkware;
import zone.moddev.mc.ironagebrewing.api.Items.ItemDrinkware.MaterialType;
import zone.moddev.mc.ironagebrewing.api.Items.ItemDrinkware.VesselType;
import zone.moddev.mc.ironagebrewing.api.Items.ItemFluidBottle;

import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

public class DrinkwareSurfaceTest {

	@BeforeClass
	public static void prepare() {
		Bootstrap.register();
		FoudreBrewingRegistry.registerFluids();
	}

	@Test
	public void eachVesselRequiresACompleteServingWithoutChangingTheOfferedBottle() {
		DrinkwareSurface surface = new DrinkwareSurface();

		for (VesselType vessel : VesselType.values()) {
			ItemStack glass = vessel(vessel);
			ItemStack bottle = bottle(vessel.getCapacity());
			NBTTagCompound before = bottle.writeToNBT(new NBTTagCompound());

			assertTrue(vessel.name(), surface.canHandle(glass, bottle));
			assertEquals(before, bottle.writeToNBT(new NBTTagCompound()));
			assertFalse(vessel.name(), surface.canHandle(glass, bottle(vessel.getCapacity() - 1)));
		}
	}

	@Test
	public void fullGlassesAndUnrelatedItemsDoNotAcceptAnotherPour() {
		DrinkwareSurface surface = new DrinkwareSurface();
		ItemStack glass = vessel(VesselType.WINE_GLASS);
		ItemStack bottle = bottle(250);

		DrinkContainerHelper.writeFluid(glass, new FluidStack(FoudreBrewingRegistry.ale, 60));
		assertFalse(surface.canHandle(glass, bottle));
		assertFalse(surface.canHandle(new ItemStack(Items.APPLE), bottle));
		assertFalse(surface.canHandle(vessel(VesselType.SHOT_GLASS), null));
		assertFalse(surface.canHandle(vessel(VesselType.SHOT_GLASS), new ItemStack(Items.GLASS_BOTTLE)));
		assertFalse(surface.canHandle(null, bottle));
	}

	@Test
	public void aLargerFilledVesselCanServeAnEmptySmallerGlass() {
		ItemStack tankard = vessel(VesselType.TANKARD);
		DrinkContainerHelper.writeFluid(tankard, new FluidStack(FoudreBrewingRegistry.ale, 125));

		assertTrue(new DrinkwareSurface().canHandle(vessel(VesselType.WINE_GLASS), tankard));
	}

	private static ItemStack vessel(VesselType type) {
		return new ItemStack(new ItemDrinkware(), 1, ItemDrinkware.getMetadata(type,
			type == VesselType.MUG ? MaterialType.CLAY : MaterialType.GLASS, 0));
	}

	private static ItemStack bottle(int amount) {
		ItemStack bottle = new ItemStack(new ItemFluidBottle());
		DrinkContainerHelper.writeFluid(bottle, new FluidStack(FoudreBrewingRegistry.ale, amount));
		return bottle;
	}
}
