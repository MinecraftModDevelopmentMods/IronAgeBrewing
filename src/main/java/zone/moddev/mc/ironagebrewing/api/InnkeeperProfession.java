package zone.moddev.mc.ironagebrewing.api;

import java.util.ArrayList;
import java.util.List;

import zone.moddev.mc.ironagebrewing.IronAgeBrewing;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.fml.common.registry.VillagerRegistry;
import net.minecraftforge.fml.common.registry.VillagerRegistry.VillagerCareer;
import net.minecraftforge.fml.common.registry.VillagerRegistry.VillagerProfession;

/** Employment belongs to a sign. A profession picked during village generation is not a job offer. */
final class InnkeeperProfession {
	private static final String ORIGINAL = "IronAgeFormerCareer";
	private static VillagerProfession innkeeper;

	private InnkeeperProfession() { }

	static void register() {
		innkeeper = new VillagerProfession(IronAgeBrewing.MODID + ":innkeeper",
			IronAgeBrewing.MODID + ":textures/entity/innkeeper.png");
		VillagerRegistry.instance().register(innkeeper);

		// The sign prices a whole delivery, so there are no fixed merchant recipes for this career.
		new VillagerCareer(innkeeper, "ironagebrewing.innkeeper");
	}

	static void rerollUnemployed(EntityVillager villager) {
		if (villager.getProfessionForge() != innkeeper) return;

		List<VillagerProfession> choices = new ArrayList<>(VillagerRegistry.instance().getRegistry().getValues());
		choices.remove(innkeeper);
		villager.setProfession(choices.get(villager.getRNG().nextInt(choices.size())));
	}

	static void employ(EntityVillager villager) {
		NBTTagCompound data = villager.getEntityData();
		if (data.hasKey(ORIGINAL)) return;

		// Initialise any lazy offers under the original career before changing the profession.
		NBTTagCompound previous = new NBTTagCompound();
		previous.setString("Profession", villager.getProfessionForge().getRegistryName().toString());
		suspendOffers(villager.getRecipes(null), previous);
		data.setTag(ORIGINAL, previous);

		if (McaInnkeeper.isHuman(villager)) {
			McaInnkeeper.begin(villager, previous);
		} else {
			villager.setProfession(innkeeper);
		}
	}

	static void restore(EntityVillager villager) {
		NBTTagCompound data = villager.getEntityData();
		if (!data.hasKey(ORIGINAL)) return;

		NBTTagCompound previous = data.getCompoundTag(ORIGINAL);
		if (McaInnkeeper.isHuman(villager)) {
			McaInnkeeper.end(villager, previous);
		} else {
			ResourceLocation id = new ResourceLocation(previous.getString("Profession"));
			VillagerProfession original = VillagerRegistry.instance().getRegistry().getValue(id);
			if (original != null) villager.setProfession(original);
			rerollUnemployed(villager);
		}

		restoreOffers(villager.getRecipes(null), previous);
		data.removeTag(ORIGINAL);
	}

	static void suspendOffers(MerchantRecipeList offers, NBTTagCompound previous) {
		previous.setTag("Offers", offers.getRecipiesAsTags().copy());
		offers.clear();
	}

	static void restoreOffers(MerchantRecipeList offers, NBTTagCompound previous) {
		// readRecipiesFromTags appends. Discard any offers generated during the appointment first.
		offers.clear();
		offers.readRecipiesFromTags(previous.getCompoundTag("Offers"));
	}
}
