package zone.moddev.mc.ironagebrewing.api.container;

import zone.moddev.mc.ironagebrewing.api.tile.TileEntityHangingInnSign;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;

public final class ContainerInnSign extends Container {
	private final TileEntityHangingInnSign sign;

	public ContainerInnSign(TileEntityHangingInnSign sign) {
		this.sign = sign;
	}

	@Override
	public boolean canInteractWith(EntityPlayer player) {
		return sign.canEdit(player);
	}

	public void save(EntityPlayer player, String[] lines) {
		if (canInteractWith(player)) sign.setLines(lines);
	}
}
