package zone.moddev.mc.ironagebrewing.api.tile;

import javax.annotation.Nullable;

import zone.moddev.mc.ironagebrewing.api.PowerAdvantageFluidCompat;

import com.raoulvdberge.refinedstorage.tile.TileBase;
import com.raoulvdberge.refinedstorage.tile.TileExporter;
import com.raoulvdberge.refinedstorage.tile.TileImporter;
import com.raoulvdberge.refinedstorage.tile.config.IType;
import com.rwtema.extrautils2.transfernodes.IPipe;
import com.rwtema.extrautils2.transfernodes.TransferHelper;
import com.rwtema.extrautils2.utils.CapGetter;

import mcjty.xnet.blocks.cables.ConnectorTileEntity;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.wrappers.FluidHandlerWrapper;
import net.minecraftforge.fml.common.Loader;

/** A valve faces out of the vessel. The pipe exposes the face pointing back towards it. */
final class FluidPortConnection {
	private static final ResourceLocation IE_METAL_DEVICE = new ResourceLocation("immersiveengineering", "metalDevice0");
	private static final int IE_FLUID_PUMP = 5;

	private FluidPortConnection() { }

	static boolean isConnected(World world, BlockPos port, EnumFacing face, boolean inlet) {
		BlockPos adjacent = port.offset(face);
		if (!world.isBlockLoaded(adjacent)) {
			return false;
		}

		EnumFacing pipeSide = face.getOpposite();
		TileEntity pipe = world.getTileEntity(adjacent);
		if (isTerminal(world, adjacent) || handler(pipe, pipeSide) != null) {
			return true;
		}

		if (Loader.isModLoaded("extrautils2") && ExtraUtilities.connects(world, adjacent, pipeSide)) {
			return true;
		}

		// RS keeps the filter mode on the server. The vessel container sends valve availability to the GUI.
		if (!world.isRemote && Loader.isModLoaded("refinedstorage") && RefinedStorage.connects(pipe, pipeSide, inlet)) {
			return true;
		}

		return Loader.isModLoaded("xnet") && XNet.connects(pipe, pipeSide);
	}

	// Importers pull from an outlet into the network. Exporters feed an inlet from the network.
	private static final class RefinedStorage {
		static boolean connects(@Nullable TileEntity tile, EnumFacing side, boolean inlet) {
			if (!(inlet ? tile instanceof TileExporter : tile instanceof TileImporter)) {
				return false;
			}

			return !tile.isInvalid() && ((TileBase)tile).getDirection() == side && ((IType)tile).getType() == IType.FLUIDS;
		}
	}

	// XNet's controller pulls from the vessel directly. The connector has no fluid tank of its own.
	private static final class XNet {
		static boolean connects(@Nullable TileEntity tile, EnumFacing side) {
			return tile instanceof ConnectorTileEntity && !tile.isInvalid() && ((ConnectorTileEntity)tile).isEnabled(side);
		}
	}

	// Transfer Pipes expose the adjacent vessel's handler to a node. Offering fluid to
	// that handler would send it back to the same port, so only use it for detection.
	private static final class ExtraUtilities {
		static boolean connects(World world, BlockPos pos, EnumFacing side) {
			IPipe pipe = TransferHelper.getPipe(world, pos);
			return pipe != null && pipe.canInput(world, pos, side)
				&& pipe.hasCapability(world, pos, side, CapGetter.FluidHandler);
		}
	}

	static int offer(World world, BlockPos port, EnumFacing face, FluidStack available) {
		BlockPos adjacent = port.offset(face);
		if (!world.isBlockLoaded(adjacent)) {
			return 0;
		}

		// Advantage accounts for accepted fluid across the network. A second fill could duplicate it.
		if (isTerminal(world, adjacent)) {
			return PowerAdvantageFluidCompat.tryTransferFromOutlet(world, port, face, available);
		}

		IFluidHandler receiver = handler(world.getTileEntity(adjacent), face.getOpposite());
		if (receiver == null) {
			return 0;
		}

		int accepted = receiver.fill(available.copy(), true);
		return Math.max(0, Math.min(available.amount, accepted));
	}

	private static boolean isTerminal(World world, BlockPos pos) {
		return PowerAdvantageFluidCompat.isTerminal(world.getBlockState(pos).getBlock().getRegistryName());
	}

	/** IE 0.10-61 pumps rebuild stacks from just type and volume, losing the drink's age and distillation count. */
	static boolean isImmersivePump(World world, BlockPos pos) {
		if (!world.isBlockLoaded(pos)) {
			return false;
		}

		IBlockState state = world.getBlockState(pos);
		return IE_METAL_DEVICE.equals(state.getBlock().getRegistryName())
			&& state.getBlock().getMetaFromState(state) == IE_FLUID_PUMP;
	}

	@Nullable
	private static IFluidHandler handler(@Nullable TileEntity tile, EnumFacing side) {
		if (tile == null || tile.isInvalid()) {
			return null;
		}

		if (tile.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side)) {
			return tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side);
		}

		if (tile instanceof net.minecraftforge.fluids.IFluidHandler) {
			return new FluidHandlerWrapper((net.minecraftforge.fluids.IFluidHandler)tile, side);
		}

		return null;
	}
}
