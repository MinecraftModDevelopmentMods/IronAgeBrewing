package zone.moddev.mc.ironagebrewing.api.tile;

import javax.annotation.Nullable;

import zone.moddev.mc.ironagebrewing.api.PowerAdvantageFluidCompat;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

/** Both Forge APIs go through the same valves, even when a pipe caches a handler. */
abstract class BrewingPort extends TileEntity implements net.minecraftforge.fluids.IFluidHandler, ITickable {
	private static final int PIPE_TRANSFER_INTERVAL = 8;
	private static final IFluidTankProperties[] EMPTY_PROPERTIES = new IFluidTankProperties[0];
	private static final FluidTankInfo[] EMPTY_TANK_INFO = new FluidTankInfo[0];

	private final IFluidHandler fluidHandler = new PortFluidHandler();

	@Override
	public void update() {
		if (this.world == null || this.world.isRemote || !this.isOutletPort()
				|| (this.world.getTotalWorldTime() + this.getTickOffset()) % PIPE_TRANSFER_INTERVAL != 0) {
			return;
		}

		Controller controller = this.getController();
		EnumFacing face = this.getPortFace();
		if (controller == null || face == null || !this.canExport(controller)) {
			return;
		}

		FluidStack available = controller.drainFromOutletPort(Fluid.BUCKET_VOLUME, false);
		if (available == null || available.amount <= 0) {
			return;
		}

		int transferred = FluidPortConnection.offer(this.world, this.pos, face, available);
		if (transferred > 0) {
			controller.drainFromOutletPort(transferred, true);
		}
	}

	@Override
	public int fill(EnumFacing from, FluidStack resource, boolean doFill) {
		Controller controller = this.getController();
		if (controller == null || !this.isInletPort() || !this.matchesPortFace(from)) {
			return 0;
		}

		FluidStack incoming = PowerAdvantageFluidCompat.restoreInletTags(this.world, this.pos, from, resource);
		return controller.fillFromInletPort(incoming, doFill);
	}

	@Override
	@Nullable
	public FluidStack drain(EnumFacing from, FluidStack resource, boolean doDrain) {
		Controller controller = this.getController();
		return controller != null && this.isOutletPort() && this.matchesPortFace(from) && this.canExport(controller)
			? controller.drainFromOutletPort(resource, doDrain) : null;
	}

	@Override
	@Nullable
	public FluidStack drain(EnumFacing from, int maxDrain, boolean doDrain) {
		Controller controller = this.getController();
		return controller != null && this.isOutletPort() && this.matchesPortFace(from) && this.canExport(controller)
			? controller.drainFromOutletPort(maxDrain, doDrain) : null;
	}

	@Override
	public boolean canFill(EnumFacing from, Fluid fluid) {
		Controller controller = this.getController();
		return controller != null && this.isInletPort() && this.matchesPortFace(from)
			&& controller.canFillFromInletPort(fluid);
	}

	@Override
	public boolean canDrain(EnumFacing from, Fluid fluid) {
		Controller controller = this.getController();
		return controller != null && this.isOutletPort() && this.matchesPortFace(from) && this.canExport(controller)
			&& controller.canDrainFromOutletPort(fluid);
	}

	private boolean canExport(Controller controller) {
		EnumFacing face = this.getPortFace();
		if (face == null || !FluidPortConnection.isImmersivePump(this.world, this.pos.offset(face))) {
			return true;
		}

		// Check the actual tank even if an extractor requested only a fluid type.
		FluidStack sample = controller.drainFromOutletPort(1, false);
		return sample != null && (sample.tag == null || sample.tag.hasNoTags());
	}

	@Override
	public FluidTankInfo[] getTankInfo(EnumFacing from) {
		Controller controller = this.getController();
		return controller == null || !this.matchesPortFace(from) ? EMPTY_TANK_INFO : controller.getTankInfo(null);
	}

	@Override
	public boolean hasCapability(Capability<?> capability, EnumFacing facing) {
		if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
			return facing == null || facing == this.getPortFace();
		}

		return super.hasCapability(capability, facing);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T> T getCapability(Capability<T> capability, EnumFacing facing) {
		if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
			return facing == null || facing == this.getPortFace() ? (T)this.fluidHandler : null;
		}

		return super.getCapability(capability, facing);
	}

	@Override
	public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
		return oldState.getBlock() != newState.getBlock();
	}

	abstract boolean isInletPort();

	abstract boolean isOutletPort();

	@Nullable
	abstract EnumFacing getPortFace();

	@Nullable
	abstract Controller getController();

	interface Controller {
		boolean canFillFromInletPort(@Nullable Fluid fluid);
		int fillFromInletPort(@Nullable FluidStack resource, boolean doFill);
		boolean canDrainFromOutletPort(@Nullable Fluid fluid);
		@Nullable FluidStack drainFromOutletPort(FluidStack resource, boolean doDrain);
		@Nullable FluidStack drainFromOutletPort(int maxDrain, boolean doDrain);
		FluidTankInfo[] getTankInfo(@Nullable EnumFacing from);
		IFluidHandler getFluidHandler();
	}

	private boolean matchesPortFace(@Nullable EnumFacing from) {
		EnumFacing portFace = this.getPortFace();
		return portFace != null && (from == null || from == portFace || from == portFace.getOpposite());
	}

	private int getTickOffset() {
		return ((this.pos.getZ() & 1) << 2) | ((this.pos.getX() & 1) << 1) | (this.pos.getY() & 1);
	}

	private final class PortFluidHandler implements IFluidHandler {
		@Override
		public IFluidTankProperties[] getTankProperties() {
			Controller controller = BrewingPort.this.getController();
			return controller == null ? EMPTY_PROPERTIES : controller.getFluidHandler().getTankProperties();
		}

		@Override
		public int fill(FluidStack resource, boolean doFill) {
			return BrewingPort.this.fill(getPortFace(), resource, doFill);
		}

		@Override
		@Nullable
		public FluidStack drain(FluidStack resource, boolean doDrain) {
			return BrewingPort.this.drain(getPortFace(), resource, doDrain);
		}

		@Override
		@Nullable
		public FluidStack drain(int maxDrain, boolean doDrain) {
			return BrewingPort.this.drain(getPortFace(), maxDrain, doDrain);
		}
	}
}
