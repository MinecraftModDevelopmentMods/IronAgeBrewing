package zone.moddev.mc.ironagebrewing.api.tile;

import javax.annotation.Nullable;

import zone.moddev.mc.ironagebrewing.api.Blocks.Foudre;
import zone.moddev.mc.ironagebrewing.api.Enumerations.FoudrePart;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

public class TileEntityFoudrePort extends BrewingPort {
	@Override
	boolean isInletPort() {
		IBlockState state = this.getFoudreState();
		return state != null && state.getBlock() instanceof Foudre
			&& Foudre.isInletPart(state.getValue(Foudre.PART), ((Foudre)state.getBlock()).isUpperLayerBlock());
	}

	@Override
	boolean isOutletPort() {
		IBlockState state = this.getFoudreState();
		return state != null && state.getBlock() instanceof Foudre
			&& Foudre.isOutletPart(state.getValue(Foudre.PART), ((Foudre)state.getBlock()).isUpperLayerBlock());
	}

	@Override
	@Nullable
	EnumFacing getPortFace() {
		IBlockState state = this.getFoudreState();
		return state != null && state.getBlock() instanceof Foudre ? Foudre.getPortFace(state.getValue(Foudre.FACING))
			: null;
	}

	@Nullable
	private IBlockState getFoudreState() {
		if (this.world == null || this.pos == null) {
			return null;
		}

		IBlockState state = this.world.getBlockState(this.pos);
		return state.getBlock() instanceof Foudre ? state : null;
	}

	@Override
	@Nullable
	TileEntityFoudre getController() {
		IBlockState state = this.getFoudreState();

		if (state == null) {
			return null;
		}

		Foudre block = (Foudre)state.getBlock();
		FoudrePart part = state.getValue(Foudre.PART);
		BlockPos basePos = Foudre.resolveBasePos(this.pos, state.getValue(Foudre.FACING), part,
			block.isUpperLayerBlock());
		TileEntity tileEntity = this.world.getTileEntity(basePos);
		return tileEntity instanceof TileEntityFoudre ? (TileEntityFoudre)tileEntity : null;
	}
}
