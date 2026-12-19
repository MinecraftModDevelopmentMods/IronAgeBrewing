package zone.moddev.mc.ironagebrewing.api.Blocks;

import zone.moddev.mc.ironagebrewing.IronAgeBrewing;
import zone.moddev.mc.ironagebrewing.IronAgeBrewingConfiguration;
import zone.moddev.mc.ironagebrewing.api.InnkeeperManager;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityHangingInnSign;

import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.SPacketBlockChange;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class HangingInnSign extends BlockHorizontal implements ITileEntityProvider {
	private static final AxisAlignedBB NORTH_SOUTH =
		new AxisAlignedBB(0.0D, 0.0D, 0.35D, 1.0D, 1.0D, 0.65D);
	private static final AxisAlignedBB EAST_WEST =
		new AxisAlignedBB(0.35D, 0.0D, 0.0D, 0.65D, 1.0D, 1.0D);

	public HangingInnSign() {
		super(Material.WOOD);
		this.setHardness(1.0F);
		this.setResistance(5.0F);
		this.setSoundType(SoundType.WOOD);
		this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
	}

	@Override
	public TileEntity createNewTileEntity(World worldIn, int meta) {
		return new TileEntityHangingInnSign();
	}

	@Override
	public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing side, float hitX, float hitY,
			float hitZ, int meta, EntityLivingBase placer, ItemStack stack) {
		EnumFacing facing = side.getAxis().isHorizontal()
			? side.rotateY()
			: placer.getHorizontalFacing();
		return this.getDefaultState().withProperty(FACING, facing);
	}

	@Override
	public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
		if (!side.getAxis().isHorizontal()) {
			return false;
		}

		BlockPos supportPos = pos.offset(side.getOpposite());
		return world.getBlockState(supportPos).isSideSolid(world, supportPos, side)
			&& super.canPlaceBlockOnSide(world, pos, side);
	}

	@Override
	public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
		if (world.isRemote || !(placer instanceof EntityPlayerMP)) return;

		TileEntity tile = world.getTileEntity(pos);

		if (tile instanceof TileEntityHangingInnSign) {
			TileEntityHangingInnSign sign = (TileEntityHangingInnSign)tile;
			sign.place(placer.getUniqueID(), stack != null && stack.hasDisplayName() ? stack.getDisplayName() : "");
			openEditor((EntityPlayerMP)placer, sign);
		}
	}

	private static void openEditor(EntityPlayerMP player, TileEntityHangingInnSign sign) {
		// On placement the GUI can reach a remote player before the normal chunk update.
		BlockPos pos = sign.getPos();
		player.connection.sendPacket(new SPacketBlockChange(sign.getWorld(), pos));
		player.connection.sendPacket(sign.getUpdatePacket());
		player.openGui(IronAgeBrewing.instance, IronAgeBrewing.GUI_INN_SIGN, sign.getWorld(), pos.getX(), pos.getY(), pos.getZ());
	}

	@Override
	public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
			EnumHand hand, ItemStack held, EnumFacing side, float hitX, float hitY, float hitZ) {
		if (world.isRemote || hand != EnumHand.MAIN_HAND) return true;
		if (!(player instanceof EntityPlayerMP)) return false;

		TileEntity tile = world.getTileEntity(pos);
		if (!(tile instanceof TileEntityHangingInnSign)) return false;

		TileEntityHangingInnSign sign = (TileEntityHangingInnSign)tile;

		if (!sign.canEdit(player)) {
			player.sendStatusMessage(new TextComponentTranslation("message.ironagebrewing.inn.owner"));
		} else if (player.isSneaking() || !IronAgeBrewingConfiguration.ENABLE_INNKEEPERS) {
			openEditor((EntityPlayerMP)player, sign);
		} else if (sign.getKeeperUuid() != null) {
			InnkeeperManager.release(sign);
			player.sendStatusMessage(new TextComponentTranslation("message.ironagebrewing.inn.released"));
		} else {
			boolean assigned = InnkeeperManager.assignNearest(sign);
			player.sendStatusMessage(new TextComponentTranslation(assigned
				? "message.ironagebrewing.inn.assigned" : "message.ironagebrewing.inn.none"));
		}

		return true;
	}

	@Override
	public void breakBlock(World world, BlockPos pos, IBlockState state) {
		TileEntity tile = world.getTileEntity(pos);

		if (!world.isRemote && tile instanceof TileEntityHangingInnSign) {
			InnkeeperManager.release((TileEntityHangingInnSign)tile);
		}

		super.breakBlock(world, pos, state);
	}

	@Override
	public void neighborChanged(IBlockState state, World world, BlockPos pos, Block blockIn) {
		EnumFacing supportDirection = state.getValue(FACING).rotateY();
		BlockPos supportPos = pos.offset(supportDirection);

		if (!world.isRemote && !world.getBlockState(supportPos).isSideSolid(world, supportPos, supportDirection.getOpposite())) {
			world.destroyBlock(pos, true);
			return;
		}

		super.neighborChanged(state, world, pos, blockIn);
	}

	@Override
	public IBlockState getStateFromMeta(int meta) {
		return this.getDefaultState().withProperty(FACING, EnumFacing.getHorizontal(meta & 3));
	}

	@Override
	public int getMetaFromState(IBlockState state) {
		return state.getValue(FACING).getHorizontalIndex();
	}

	@Override
	protected BlockStateContainer createBlockState() {
		return new BlockStateContainer(this, FACING);
	}

	@Override
	public boolean isOpaqueCube(IBlockState state) {
		return false;
	}

	@Override
	public boolean isFullCube(IBlockState state) {
		return false;
	}

	@Override
	public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
		return state.getValue(FACING).getAxis() == EnumFacing.Axis.Z ? NORTH_SOUTH : EAST_WEST;
	}
}
