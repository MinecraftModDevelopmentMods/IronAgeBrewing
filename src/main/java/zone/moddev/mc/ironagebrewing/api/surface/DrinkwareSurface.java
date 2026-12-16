package zone.moddev.mc.ironagebrewing.api.surface;

import zone.moddev.mc.ironagebrewing.api.Items.DrinkContainerHelper;
import zone.moddev.mc.skysfurniturecore.api.surface.SurfaceInteractionRegistry;
import zone.moddev.mc.skysfurniturecore.api.surface.SurfaceSetting.Slot;
import zone.moddev.mc.skysfurniturecore.api.surface.SurfaceSettingHost;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;

/** Pours a measured serving into empty drinkware without removing it from its surface. */
public final class DrinkwareSurface implements SurfaceInteractionRegistry.Handler {

	@Override
	public boolean canHandle(ItemStack displayed, ItemStack held) {
		return DrinkContainerHelper.canFillDisplayedDrinkware(displayed, held);
	}

	@Override
	public void handle(SurfaceSettingHost host, Slot slot, EntityPlayer player, EnumHand hand, ItemStack held) {
		ItemStack filled = DrinkContainerHelper.fillDisplayedDrinkware(
			host.getSurfaceSetting().getItem(slot), held, player, hand);

		if (filled != null) {
			host.getSurfaceSetting().replace(slot, filled);
			host.markSurfaceSettingChanged();
		}
	}
}
