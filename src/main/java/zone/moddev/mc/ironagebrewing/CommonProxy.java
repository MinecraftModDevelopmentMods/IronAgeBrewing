package zone.moddev.mc.ironagebrewing;

import zone.moddev.mc.ironagebrewing.api.network.InnkeeperMessage;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.tileentity.TileEntity;

public class CommonProxy {
	public void updateInnkeeper(InnkeeperMessage message) { }

	public void preInit() { }
	public void init() { }

	public Object createGui(int id, TileEntity tile, InventoryPlayer inventory) {
		return null;
	}
}
