package zone.moddev.mc.ironagebrewing.api;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import zone.moddev.mc.ironagebrewing.IronAgeBrewingConfiguration;
import zone.moddev.mc.ironagebrewing.api.network.InnkeeperMessage;
import zone.moddev.mc.skysfurniturecore.api.bedding.MultipartBedBlock;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Movement yields to swimming and fleeing. A missing bed never prevents the keeper serving drinks. */
final class InnkeeperRoutine extends EntityAIBase {
	private static final String BED = "IronAgeInnBed";
	private static final String FACING = "IronAgeInnFacing";
	private final EntityVillager keeper;
	private final BlockPos inn;
	private BlockPos destination;
	private int nextSearch;
	private int dangerUntil;

	InnkeeperRoutine(EntityVillager keeper, BlockPos inn) {
		this.keeper = keeper;
		this.inn = inn;
		// The saved position is already on the mattress. Moving to the bedside during spawn
		// would change the origin of the client's first relative movement packet.
		if (asleep(keeper)) destination = BlockPos.fromLong(keeper.getEntityData().getLong(BED));
		setMutexBits(1);
	}

	static boolean bedtime(long ticks) {
		return Math.floorMod(ticks, 24000L) >= 16000L;
	}

	static boolean asleep(Entity keeper) {
		return keeper.getEntityData().hasKey(BED);
	}

	static boolean claimed(World world, BlockPos head) {
		if (head == null) return false;

		for (EntityVillager villager : world.getEntitiesWithinAABB(EntityVillager.class, new AxisAlignedBB(head).expand(2, 2, 2))) {
			if (asleep(villager) && villager.getEntityData().getLong(BED) == head.toLong()) return true;
		}

		return false;
	}

	@Override
	public boolean shouldExecute() {
		return keeper.world.isBlockLoaded(inn) && !keeper.isRiding() && !keeper.isInWater();
	}

	@Override
	public void resetTask() {
		wake(keeper);
		keeper.getNavigator().clearPathEntity();
		destination = null;
		nextSearch = 0;
	}

	@Override
	public void updateTask() {
		if (keeper.ticksExisted % 10 == 0) {
			avoidDanger();
		}

		if (keeper.ticksExisted < dangerUntil) return;
		boolean night = bedtime(keeper.world.getWorldTime()) && keeper.world.provider.canRespawnHere();

		if (asleep(keeper)) {
			if (night && isHead(keeper.world, destination) && keeper.getDistanceSqToCenter(destination) < 3) {
				keeper.getNavigator().clearPathEntity();
				keeper.motionX = keeper.motionZ = 0;
				return;
			}

			wake(keeper);
			destination = null;
			nextSearch = 0;
		}

		if (!night && destination != null) {
			keeper.getNavigator().clearPathEntity();
			destination = null;
		}

		if (destination != null) {
			if (!available(destination)) {
				keeper.getNavigator().clearPathEntity();
				destination = null;
				nextSearch = 0;
			} else if (withinReach(destination) && keeper.onGround) {
				lieDown(destination);
				return;
			} else if (!keeper.getNavigator().noPath()) {
				return;
			} else {
				destination = null;
			}
		}

		if (keeper.ticksExisted < nextSearch) return;
		nextSearch = keeper.ticksExisted + (night ? 200 : 60);

		if (night && findBed()) return;
		returnToInn();
	}

	private void avoidDanger() {
		List<EntityMob> enemies = keeper.world.getEntitiesWithinAABB(EntityMob.class, keeper.getEntityBoundingBox().expand(7, 3, 7));
		if (enemies.isEmpty() && keeper.hurtTime == 0) return;

		wake(keeper);
		destination = null;
		dangerUntil = keeper.ticksExisted + 80;
		if (keeper.getNavigator().noPath() && !enemies.isEmpty()) {
			Vec3d refuge = RandomPositionGenerator.findRandomTargetBlockAwayFrom(keeper, 10, 4, enemies.get(0).getPositionVector());
			if (refuge != null && keeper.getNavigator().tryMoveToXYZ(refuge.xCoord, refuge.yCoord, refuge.zCoord, 0.9D)) {
				McaInnkeeper.startWalking(keeper);
			}
		}
	}

	private void returnToInn() {
		if (keeper.getDistanceSqToCenter(inn) < 16 && !keeper.world.isRainingAt(keeper.getPosition())) return;

		// The sign normally hangs above the door. Walk to floor level beside it.
		for (int offset = 0; offset <= 4; offset++) {
			for (EnumFacing side : EnumFacing.HORIZONTALS) {
				BlockPos floor = inn.down(offset).offset(side);
				if (safeExit(keeper.world, floor) && walkTo(floor)) return;
			}
		}
	}

	private boolean walkTo(BlockPos target) {
		Path path = keeper.getNavigator().getPathToPos(target);
		PathPoint end = path == null ? null : path.getFinalPathPoint();
		if (end == null || target.distanceSq(end.xCoord, end.yCoord, end.zCoord) > 1) return false;
		if (!keeper.getNavigator().setPath(path, 0.6D)) return false;

		McaInnkeeper.startWalking(keeper);
		return true;
	}

	private boolean findBed() {
		int radius = Math.min(16, IronAgeBrewingConfiguration.INN_RADIUS_HORIZONTAL);
		int height = Math.min(8, IronAgeBrewingConfiguration.INN_RADIUS_VERTICAL);
		List<BlockPos> beds = new ArrayList<>();

		for (BlockPos.MutableBlockPos pos : BlockPos.getAllInBoxMutable(inn.add(-radius, -height, -radius),
				inn.add(radius, height, radius))) {
			if (isHead(keeper.world, pos) && available(pos)) beds.add(pos.toImmutable());
		}

		beds.sort(Comparator.comparingDouble(pos -> pos.distanceSq(inn)));
		for (BlockPos bed : beds) {
			if (withinReach(bed) || walkTo(bed)) {
				destination = bed;
				return true;
			}

			// A canopy can obstruct a standing villager even though there is room to lie down.
			for (EnumFacing side : EnumFacing.HORIZONTALS) {
				BlockPos beside = bed.offset(side);
				if (safeExit(keeper.world, beside) && walkTo(beside)) {
					destination = bed;
					return true;
				}
			}
		}

		return false;
	}

	private boolean withinReach(BlockPos head) {
		if (keeper.getDistanceSqToCenter(head) >= 2.25D || keeper.posY < head.getY() - 0.5D) return false;

		// Adjacent rooms may share a wall. Check the space immediately above the mattress.
		Vec3d pillow = new Vec3d(head).addVector(0.5D, 0.9D, 0.5D);
		return keeper.world.rayTraceBlocks(keeper.getPositionEyes(1), pillow) == null;
	}

	private static boolean safeExit(World world, BlockPos pos) {
		return world.isBlockLoaded(pos) && world.getBlockState(pos.down()).isSideSolid(world, pos.down(), EnumFacing.UP)
			&& world.isAirBlock(pos) && world.isAirBlock(pos.up());
	}

	private static boolean isHead(World world, BlockPos pos) {
		if (pos == null || !world.isBlockLoaded(pos)) return false;
		IBlockState state = world.getBlockState(pos);
		Block block = state.getBlock();

		if (block instanceof MultipartBedBlock) {
			return pos.equals(((MultipartBedBlock)block).getSleepPosition(pos, state));
		}

		return block instanceof BlockBed && state.getValue(BlockBed.PART) == BlockBed.EnumPartType.HEAD;
	}

	private boolean available(BlockPos pos) {
		World world = keeper.world;
		if (!isHead(world, pos)) return false;
		IBlockState state = world.getBlockState(pos);

		if (state.getBlock() instanceof BlockBed && state.getValue(BlockBed.OCCUPIED)) return false;
		EnumFacing facing = state.getBlock().getBedDirection(state, world, pos);
		BlockPos foot = pos.offset(facing.getOpposite());
		if (!world.isBlockLoaded(foot)) return false;
		Block other = world.getBlockState(foot).getBlock();
		if (!(other instanceof BlockBed || other instanceof MultipartBedBlock) || !other.isBedFoot(world, foot)) return false;
		if (world.isBlockNormalCube(pos.up(), true) || world.isBlockNormalCube(foot.up(), true)) return false;
		if (McaInnkeeper.occupied(world.getTileEntity(foot), keeper) || claimed(world, pos)) return false;

		for (EntityPlayer player : world.playerEntities) {
			if (player.isPlayerSleeping() && pos.equals(player.bedLocation)) return false;
		}

		return true;
	}

	private void lieDown(BlockPos head) {
		World world = keeper.world;
		IBlockState state = world.getBlockState(head);
		EnumFacing facing = state.getBlock().getBedDirection(state, world, head);
		keeper.getNavigator().clearPathEntity();
		keeper.motionX = keeper.motionY = keeper.motionZ = 0;

		NBTTagCompound data = keeper.getEntityData();
		data.setLong(BED, head.toLong());
		data.setInteger(FACING, facing.getHorizontalIndex());
		McaInnkeeper.markBed(world.getTileEntity(head.offset(facing.getOpposite())), keeper, true);
		// Starting inside a raised mattress lets gravity pull the sleeper through the frame.
		double y = state.getBoundingBox(world, head).maxY;
		keeper.setPositionAndUpdate(head.getX() + 0.5D - facing.getFrontOffsetX() * 0.5D, head.getY() + y,
			head.getZ() + 0.5D - facing.getFrontOffsetZ() * 0.5D);
		InnkeeperMessage.broadcast(keeper);
	}

	static void wake(EntityVillager keeper) {
		if (!asleep(keeper)) return;
		NBTTagCompound data = keeper.getEntityData();
		BlockPos head = BlockPos.fromLong(data.getLong(BED));
		World world = keeper.world;
		BlockPos foot = head.offset(EnumFacing.getHorizontal(data.getInteger(FACING)).getOpposite());
		if (world.isBlockLoaded(foot)) McaInnkeeper.markBed(world.getTileEntity(foot), keeper, false);

		if (world.isBlockLoaded(head)) {
			for (EnumFacing side : EnumFacing.HORIZONTALS) {
				BlockPos exit = head.offset(side);
				if (safeExit(world, exit) && keeper.getDistanceSqToCenter(head) < 3) {
					keeper.setPositionAndUpdate(exit.getX() + 0.5D, exit.getY(), exit.getZ() + 0.5D);
					break;
				}
			}
		}

		data.removeTag(BED);
		data.removeTag(FACING);
		InnkeeperMessage.broadcast(keeper);
	}
}
