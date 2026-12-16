package zone.moddev.mc.ironagebrewing.api.tile;

import javax.annotation.Nullable;

import zone.moddev.mc.ironagebrewing.api.Blocks.PotStill;
import zone.moddev.mc.ironagebrewing.api.Enumerations.FoudrePart;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

public class TileEntityPotStillPort extends BrewingPort {
	@Override
	boolean isInletPort() {
		IBlockState state = this.getPotStillState();
		return state != null && state.getBlock() instanceof PotStill
			&& PotStill.isInletPart(state.getValue(PotStill.PART), ((PotStill)state.getBlock()).isUpperLayerBlock());
	}

	@Override
	boolean isOutletPort() {
		IBlockState state = this.getPotStillState();
		return state != null && state.getBlock() instanceof PotStill
			&& PotStill.isOutletPart(state.getValue(PotStill.PART), ((PotStill)state.getBlock()).isUpperLayerBlock());
	}

	@Override
	@Nullable
	EnumFacing getPortFace() {
		IBlockState state = this.getPotStillState();
		return state != null && state.getBlock() instanceof PotStill
			? PotStill.getPortFace(state.getValue(PotStill.FACING)) : null;
	}

	@Nullable
	private IBlockState getPotStillState() {
		if (this.world == null || this.pos == null) {
			return null;
		}

		IBlockState state = this.world.getBlockState(this.pos);
		return state.getBlock() instanceof PotStill ? state : null;
	}

	@Override
	@Nullable
	TileEntityPotStill getController() {
		IBlockState state = this.getPotStillState();

		if (state == null) {
			return null;
		}

		PotStill block = (PotStill)state.getBlock();
		FoudrePart part = state.getValue(PotStill.PART);
		BlockPos basePos = PotStill.resolveBasePos(this.pos, state.getValue(PotStill.FACING), part,
			block.isUpperLayerBlock());
		TileEntity tileEntity = this.world.getTileEntity(basePos);
		return tileEntity instanceof TileEntityPotStill ? (TileEntityPotStill)tileEntity : null;
	}
}
