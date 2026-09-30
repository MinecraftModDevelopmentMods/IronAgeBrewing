package zone.moddev.mc.ironagebrewing;

import zone.moddev.mc.ironagebrewing.api.container.ContainerFoudre;
import zone.moddev.mc.ironagebrewing.api.container.ContainerFoudreLabel;
import zone.moddev.mc.ironagebrewing.api.container.ContainerPotStill;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityFoudre;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityPotStill;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

public final class BrewingGuiHandler implements IGuiHandler {
	@Override public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		if (id == IronAgeBrewing.GUI_FOUDRE_LABEL && te instanceof TileEntityFoudre)
			return new ContainerFoudreLabel((TileEntityFoudre)te);
		if (id == IronAgeBrewing.GUI_POT_STILL && te instanceof TileEntityPotStill)
			return new ContainerPotStill(player.inventory, (TileEntityPotStill)te);
		return te instanceof TileEntityFoudre ? new ContainerFoudre(player.inventory, (TileEntityFoudre)te) : null;
	}

	@Override public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
		TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
		String name;
		Class<?>[] params;
		Object[] args;
		if (id == IronAgeBrewing.GUI_FOUDRE_LABEL && te instanceof TileEntityFoudre) {
			name = "zone.moddev.mc.ironagebrewing.client.gui.GuiFoudreLabel";
			params = new Class<?>[] { TileEntityFoudre.class };
			args = new Object[] { te };
		} else if (id == IronAgeBrewing.GUI_POT_STILL && te instanceof TileEntityPotStill) {
			name = "zone.moddev.mc.ironagebrewing.client.gui.GuiPotStill";
			params = new Class<?>[] { TileEntityPotStill.class, net.minecraft.entity.player.InventoryPlayer.class };
			args = new Object[] { te, player.inventory };
		} else if (te instanceof TileEntityFoudre) {
			name = "zone.moddev.mc.ironagebrewing.client.gui.GuiFoudre";
			params = new Class<?>[] { TileEntityFoudre.class, net.minecraft.entity.player.InventoryPlayer.class };
			args = new Object[] { te, player.inventory };
		} else return null;
		try { return Class.forName(name).getConstructor(params).newInstance(args); }
		catch (ReflectiveOperationException ex) { throw new IllegalStateException("Unable to open brewing GUI", ex); }
	}
}
