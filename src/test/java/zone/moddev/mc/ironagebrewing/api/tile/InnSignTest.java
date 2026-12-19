package zone.moddev.mc.ironagebrewing.api.tile;

import static org.junit.Assert.*;

import java.util.UUID;

import org.junit.BeforeClass;
import org.junit.Test;

import zone.moddev.mc.ironagebrewing.IronAgeBrewingConfiguration;
import zone.moddev.mc.ironagebrewing.api.DrinkProperties;
import zone.moddev.mc.ironagebrewing.api.FoudreBrewingRegistry;
import zone.moddev.mc.ironagebrewing.api.Items.DrinkContainerHelper;
import zone.moddev.mc.ironagebrewing.api.Items.ItemDrinkware;
import zone.moddev.mc.ironagebrewing.api.Items.ItemFluidBottle;

import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

public class InnSignTest {
	@BeforeClass
	public static void prepare() {
		Bootstrap.register();
		FoudreBrewingRegistry.registerFluids();
		TileEntity.addMapping(TileEntityHangingInnSign.class, "ironagebrewing:hanging_inn_sign");
	}

	@Test
	public void textAndOwnershipSurviveReload() {
		UUID owner = UUID.randomUUID();
		UUID keeper = UUID.randomUUID();
		TileEntityHangingInnSign sign = new TileEntityHangingInnSign();
		sign.place(owner, "");
		sign.setLines(new String[] { "The King's", "Head", "", "Ale & cider" });
		sign.setKeeper(keeper);

		TileEntityHangingInnSign saved = reload(sign);
		assertTrue(saved.isOwner(owner));
		assertFalse(saved.isOwner(keeper));
		assertEquals(keeper, saved.getKeeperUuid());
		assertEquals("The King's Head Ale & cider", saved.getInnName());
		assertEquals("", saved.getLine(2));
		assertEquals("Ale & cider", saved.getLine(3));
	}

	@Test
	public void oldSingleNameAndNewTextBothRespectLineLimits() {
		NBTTagCompound legacy = new NBTTagCompound();
		legacy.setString("InnName", "The Copper Kettle");
		TileEntityHangingInnSign sign = new TileEntityHangingInnSign();
		sign.readFromNBT(legacy);
		assertEquals("The Copper Kettle", sign.getLine(0));

		sign.setLines(new String[] { "012345678901234567890123456789012345", "Mead\nHouse", "", "" });
		assertEquals(32, sign.getLine(0).length());
		assertEquals("MeadHouse", sign.getLine(1));
	}

	@Test
	public void changingKeeperAndReloadingCannotRefillThePurse() {
		TileEntityHangingInnSign sign = new TileEntityHangingInnSign();
		int daily = IronAgeBrewingConfiguration.INNKEEPER_DAILY_PURSE;
		sign.refreshPurse(23000);
		assertFalse(sign.spendPurse(0));
		assertFalse(sign.spendPurse(daily + 1));
		assertTrue(sign.spendPurse(daily - 1));
		sign.setKeeper(UUID.randomUUID());

		TileEntityHangingInnSign saved = reload(sign);
		saved.refreshPurse(23999);
		assertEquals(1, saved.getPurse());
		assertTrue(saved.spendPurse(1));
		assertFalse(saved.spendPurse(1));
		saved.refreshPurse(24000);
		assertEquals(daily, saved.getPurse());
	}

	@Test
	public void onlyDrinksHaveAnOfferAndEmptyBottlesAreReturned() {
		ItemStack bottles = new ItemStack(new ItemFluidBottle(), 50);
		assertFalse(DrinkProperties.isAppraisable(bottles));
		DrinkContainerHelper.writeFluid(bottles, new FluidStack(FluidRegistry.WATER, 250));
		assertFalse(DrinkProperties.isAppraisable(bottles));
		DrinkContainerHelper.writeFluid(bottles, new FluidStack(FoudreBrewingRegistry.ale, 250));
		assertTrue(DrinkProperties.isAppraisable(bottles));
		assertEquals(DrinkProperties.VALUE_SCALE, DrinkProperties.getStackValueUnits(bottles));
		assertTrue(ItemStack.areItemStacksEqual(new ItemStack(Items.GLASS_BOTTLE, 50),
			DrinkProperties.createEmptyReturn(bottles)));
	}

	@Test
	public void appraisalReturnsTheOriginalMugsWithoutTheirContents() {
		int clay = ItemDrinkware.getMetadata(ItemDrinkware.VesselType.MUG, ItemDrinkware.MaterialType.CLAY, 0);
		ItemStack mugs = new ItemStack(new ItemDrinkware(), 3, clay).setStackDisplayName("The Stag");
		ItemStack empty = mugs.copy();
		DrinkContainerHelper.writeFluid(mugs, new FluidStack(FoudreBrewingRegistry.ale, 25));
		DrinkContainerHelper.setContainerLabel(mugs, "Old mill");

		assertTrue(DrinkProperties.isAppraisable(mugs));
		assertTrue(ItemStack.areItemStacksEqual(empty, DrinkProperties.createEmptyReturn(mugs)));
		assertNotNull(DrinkContainerHelper.getFluid(mugs));
	}

	private static TileEntityHangingInnSign reload(TileEntityHangingInnSign sign) {
		TileEntityHangingInnSign copy = new TileEntityHangingInnSign();
		copy.readFromNBT(sign.writeToNBT(new NBTTagCompound()));
		return copy;
	}
}
