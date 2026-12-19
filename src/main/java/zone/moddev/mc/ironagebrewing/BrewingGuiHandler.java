package zone.moddev.mc.ironagebrewing;

import zone.moddev.mc.ironagebrewing.api.container.ContainerFoudre;
import zone.moddev.mc.ironagebrewing.api.container.ContainerFoudreLabel;
import zone.moddev.mc.ironagebrewing.api.container.ContainerInnSign;
import zone.moddev.mc.ironagebrewing.api.container.ContainerInnkeeper;
import zone.moddev.mc.ironagebrewing.api.container.ContainerPotStill;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityFoudre;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityHangingInnSign;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityPotStill;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

public final class BrewingGuiHandler implements IGuiHandler {
	@Override
	public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		if (te instanceof TileEntityHangingInnSign) {
			TileEntityHangingInnSign sign = (TileEntityHangingInnSign)te;

			if (id == IronAgeBrewing.GUI_INN_SIGN && sign.canEdit(player)) return new ContainerInnSign(sign);
			if (id == IronAgeBrewing.GUI_INNKEEPER) {
				ContainerInnkeeper trade = new ContainerInnkeeper(player.inventory, sign);
				return trade.canInteractWith(player) ? trade : null;
			}
		}

		if (id == IronAgeBrewing.GUI_FOUDRE_LABEL && te instanceof TileEntityFoudre)
			return new ContainerFoudreLabel((TileEntityFoudre)te);
		if (id == IronAgeBrewing.GUI_POT_STILL && te instanceof TileEntityPotStill)
			return new ContainerPotStill(player.inventory, (TileEntityPotStill)te);
		if (id == IronAgeBrewing.GUI_FOUDRE && te instanceof TileEntityFoudre)
			return new ContainerFoudre(player.inventory, (TileEntityFoudre)te);

		return null;
	}

	@Override
	public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		return IronAgeBrewing.proxy.createGui(id, te, player.inventory);
	}
}
