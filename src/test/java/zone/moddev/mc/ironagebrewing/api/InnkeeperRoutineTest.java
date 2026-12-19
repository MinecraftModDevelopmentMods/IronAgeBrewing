package zone.moddev.mc.ironagebrewing.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;

public class InnkeeperRoutineTest {
	@Test
	public void dismissalRestoresTheOriginalOffersIncludingSoldOutTrades() {
		Bootstrap.register();
		MerchantRecipeList offers = new MerchantRecipeList();
		ItemStack axe = new ItemStack(Items.IRON_AXE, 1, 23).setStackDisplayName("Woodcutter");
		offers.add(new MerchantRecipe(new ItemStack(Items.EMERALD, 4), null, axe, 5, 5));
		offers.add(new MerchantRecipe(new ItemStack(Items.COAL, 10), new ItemStack(Items.EMERALD)));
		NBTTagCompound expected = offers.getRecipiesAsTags().copy();

		NBTTagCompound previous = new NBTTagCompound();
		InnkeeperProfession.suspendOffers(offers, previous);
		assertTrue(offers.isEmpty());

		offers.add(new MerchantRecipe(new ItemStack(Items.EMERALD), new ItemStack(Items.APPLE)));
		InnkeeperProfession.restoreOffers(offers, previous.copy());
		assertEquals(expected, offers.getRecipiesAsTags());
		assertTrue(offers.get(0).isRecipeDisabled());
	}

	@Test
	public void servesThroughTheEveningAndWakesAtDawn() {
		for (long day : new long[] { 0, 1, 100000 }) {
			long sunrise = day * 24000L;
			assertFalse(InnkeeperRoutine.bedtime(sunrise));
			assertFalse(InnkeeperRoutine.bedtime(sunrise + 15999));
			assertTrue(InnkeeperRoutine.bedtime(sunrise + 16000));
			assertTrue(InnkeeperRoutine.bedtime(sunrise + 23999));
			assertFalse(InnkeeperRoutine.bedtime(sunrise + 24000));
		}
	}
}
