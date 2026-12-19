package zone.moddev.mc.ironagebrewing.api;

import java.util.UUID;

import javax.annotation.Nullable;

import zone.moddev.mc.ironagebrewing.IronAgeBrewing;
import zone.moddev.mc.ironagebrewing.IronAgeBrewingConfiguration;
import zone.moddev.mc.ironagebrewing.api.network.InnkeeperMessage;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityHangingInnSign;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** The sign and its keeper must agree on the assignment before either can authorise a sale. */
public final class InnkeeperManager {
	private static final String ROLE = "IronAgeInnkeeper";
	private static final String X = "IronAgeInnSignX";
	private static final String Y = "IronAgeInnSignY";
	private static final String Z = "IronAgeInnSignZ";
	private static final String DIMENSION = "IronAgeInnSignDimension";

	private InnkeeperManager() { }

	public static void registerProfession() {
		InnkeeperProfession.register();
	}

	public static void init() {
		McaInnkeeper.init();
		MinecraftForge.EVENT_BUS.register(new InnkeeperManager());
	}

	public static boolean assignNearest(TileEntityHangingInnSign sign) {
		World world = sign.getWorld();
		if (world.isRemote || !IronAgeBrewingConfiguration.ENABLE_INNKEEPERS || sign.getKeeperUuid() != null) return false;

		BlockPos pos = sign.getPos();
		int horizontal = IronAgeBrewingConfiguration.INN_RADIUS_HORIZONTAL;
		int vertical = IronAgeBrewingConfiguration.INN_RADIUS_VERTICAL;
		AxisAlignedBB area = new AxisAlignedBB(pos).expand(horizontal, vertical, horizontal);
		EntityVillager nearest = null;
		double distance = Double.MAX_VALUE;

		for (EntityVillager villager : world.getEntitiesWithinAABB(EntityVillager.class, area)) {
			if (villager.isTrading() || !eligible(villager) || !isInsideInn(villager, sign)) continue;

			// A keeper may be standing in a loaded chunk while its sign is unloaded.
			// Only release an old assignment if we can actually inspect that sign.
			if (villager.getEntityData().getBoolean(ROLE)) {
				assignedSign(villager);
				if (villager.getEntityData().getBoolean(ROLE)) continue;
			}

			double candidate = villager.getDistanceSqToCenter(pos);

			if (candidate < distance) {
				nearest = villager;
				distance = candidate;
			}
		}

		if (nearest == null) return false;

		NBTTagCompound data = nearest.getEntityData();
		data.setBoolean(ROLE, true);
		data.setInteger(X, pos.getX());
		data.setInteger(Y, pos.getY());
		data.setInteger(Z, pos.getZ());
		data.setInteger(DIMENSION, world.provider.getDimension());
		sign.setKeeper(nearest.getUniqueID());
		startWork(nearest);
		return true;
	}

	public static void release(TileEntityHangingInnSign sign) {
		UUID id = sign.getKeeperUuid();
		if (id == null || !(sign.getWorld() instanceof WorldServer)) return;

		Entity keeper = ((WorldServer)sign.getWorld()).getEntityFromUuid(id);

		if (keeper instanceof EntityVillager && pointsTo(keeper, sign)) {
			endWork((EntityVillager)keeper);
		}

		sign.setKeeper(null);
	}

	private static void startWork(EntityVillager villager) {
		InnkeeperProfession.employ(villager);
		villager.getNavigator().clearPathEntity();
		villager.tasks.addTask(1, new InnkeeperRoutine(villager, signPosition(villager.getEntityData())));
		InnkeeperMessage.broadcast(villager);
	}

	private static InnkeeperRoutine routine(EntityVillager villager) {
		for (EntityAITasks.EntityAITaskEntry entry : villager.tasks.taskEntries) {
			if (entry.action instanceof InnkeeperRoutine) return (InnkeeperRoutine)entry.action;
		}

		return null;
	}

	private static void dismiss(EntityVillager villager) {
		TileEntityHangingInnSign sign = assignedSign(villager);
		if (sign != null) sign.setKeeper(null);
		if (villager.getEntityData().getBoolean(ROLE)) endWork(villager);
	}

	private static void endWork(EntityVillager villager) {
		InnkeeperRoutine job = routine(villager);
		if (job != null) villager.tasks.removeTask(job);
		InnkeeperRoutine.wake(villager);
		InnkeeperProfession.restore(villager);

		NBTTagCompound data = villager.getEntityData();
		data.removeTag(ROLE);
		data.removeTag(X);
		data.removeTag(Y);
		data.removeTag(Z);
		data.removeTag(DIMENSION);
		InnkeeperMessage.broadcast(villager);
	}

	private static boolean eligible(EntityVillager villager) {
		if (!villager.isEntityAlive() || villager.isChild()) return false;
		if (villager.getClass() == EntityVillager.class) return true;

		return IronAgeBrewingConfiguration.INTEGRATION_MCA && McaInnkeeper.isHuman(villager)
			&& McaInnkeeper.available(villager);
	}

	private static BlockPos signPosition(NBTTagCompound data) {
		return new BlockPos(data.getInteger(X), data.getInteger(Y), data.getInteger(Z));
	}

	private static boolean pointsTo(Entity keeper, TileEntityHangingInnSign sign) {
		NBTTagCompound data = keeper.getEntityData();
		return data.getBoolean(ROLE) && keeper.world == sign.getWorld()
			&& data.getInteger(DIMENSION) == keeper.world.provider.getDimension()
			&& signPosition(data).equals(sign.getPos());
	}

	@Nullable
	private static TileEntityHangingInnSign assignedSign(EntityVillager villager) {
		NBTTagCompound data = villager.getEntityData();
		if (!data.getBoolean(ROLE) || data.getInteger(DIMENSION) != villager.world.provider.getDimension()) return null;

		BlockPos pos = signPosition(data);
		if (!villager.world.isBlockLoaded(pos)) return null;

		TileEntity tile = villager.world.getTileEntity(pos);

		if (tile instanceof TileEntityHangingInnSign) {
			TileEntityHangingInnSign sign = (TileEntityHangingInnSign)tile;
			if (villager.getUniqueID().equals(sign.getKeeperUuid())) return sign;
		}

		endWork(villager);
		return null;
	}

	private static boolean isInsideInn(Entity entity, TileEntityHangingInnSign sign) {
		BlockPos pos = sign.getPos();
		return entity.world == sign.getWorld()
			&& Math.abs(entity.posX - (pos.getX() + 0.5D)) <= IronAgeBrewingConfiguration.INN_RADIUS_HORIZONTAL
			&& Math.abs(entity.posY - (pos.getY() + 0.5D)) <= IronAgeBrewingConfiguration.INN_RADIUS_VERTICAL
			&& Math.abs(entity.posZ - (pos.getZ() + 0.5D)) <= IronAgeBrewingConfiguration.INN_RADIUS_HORIZONTAL;
	}

	public static boolean canTrade(EntityPlayer player, TileEntityHangingInnSign sign, @Nullable UUID keeperId) {
		if (!IronAgeBrewingConfiguration.ENABLE_INNKEEPERS || player.isSpectator() || !player.isEntityAlive()
				|| keeperId == null || !keeperId.equals(sign.getKeeperUuid()) || !isInsideInn(player, sign)) return false;

		World world = sign.getWorld();
		if (!(world instanceof WorldServer) || !world.isBlockLoaded(sign.getPos()) || world.getTileEntity(sign.getPos()) != sign) return false;

		Entity keeper = ((WorldServer)world).getEntityFromUuid(keeperId);
		return keeper instanceof EntityVillager && eligible((EntityVillager)keeper) && !InnkeeperRoutine.asleep(keeper) && pointsTo(keeper, sign)
			&& isInsideInn(keeper, sign) && player.getDistanceSqToEntity(keeper) <= 64;
	}

	@SubscribeEvent
	public void onJoin(EntityJoinWorldEvent event) {
		if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityVillager)) return;

		EntityVillager villager = (EntityVillager)event.getEntity();
		if (villager.getClass() == EntityVillager.class && !villager.getEntityData().getBoolean(ROLE)) {
			InnkeeperProfession.rerollUnemployed(villager);
		}
	}

	@SubscribeEvent
	public void update(LivingUpdateEvent event) {
		if (!(event.getEntityLiving() instanceof EntityVillager) || event.getEntityLiving().world.isRemote) return;
		EntityVillager villager = (EntityVillager)event.getEntityLiving();
		NBTTagCompound data = villager.getEntityData();
		if (!data.getBoolean(ROLE)) return;

		if (villager.ticksExisted % 20 == 1) {
			if (data.getInteger(DIMENSION) != villager.world.provider.getDimension()
					|| !IronAgeBrewingConfiguration.ENABLE_INNKEEPERS || !eligible(villager)) {
				dismiss(villager);
				return;
			}

			if (assignedSign(villager) != null && routine(villager) == null) startWork(villager);
		}

		if (data.getBoolean(ROLE) && McaInnkeeper.isHuman(villager) && !McaInnkeeper.stayAtInn(villager)) {
			dismiss(villager);
		}
	}

	@SubscribeEvent
	public void onTracking(PlayerEvent.StartTracking event) {
		Entity target = event.getTarget();
		if (target instanceof EntityVillager && target.getEntityData().getBoolean(ROLE)
				&& event.getEntityPlayer() instanceof EntityPlayerMP) {
			InnkeeperMessage.send((EntityVillager)target, (EntityPlayerMP)event.getEntityPlayer());
		}
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onDeath(LivingDeathEvent event) {
		if (!(event.getEntityLiving() instanceof EntityVillager) || event.getEntityLiving().world.isRemote) return;
		EntityVillager villager = (EntityVillager)event.getEntityLiving();
		if (!villager.getEntityData().getBoolean(ROLE)) return;

		dismiss(villager);
	}

	@SubscribeEvent
	public void onSleep(PlayerSleepInBedEvent event) {
		if (InnkeeperRoutine.claimed(event.getEntityPlayer().world, event.getPos())) {
			event.setResult(EntityPlayer.SleepResult.OTHER_PROBLEM);
		}
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void interact(PlayerInteractEvent.EntityInteract event) {
		if (!(event.getTarget() instanceof EntityVillager)) return;
		EntityVillager target = (EntityVillager)event.getTarget();
		if (!target.getEntityData().getBoolean(ROLE)) return;

		// Never fall through to the former career while asleep or outside the inn.
		event.setCanceled(true);
		if (target.world.isRemote || event.getHand() != EnumHand.MAIN_HAND) return;

		EntityPlayer player = event.getEntityPlayer();
		TileEntityHangingInnSign sign = assignedSign(target);
		if (sign == null || !canTrade(player, sign, target.getUniqueID())) return;

		BlockPos pos = sign.getPos();
		player.openGui(IronAgeBrewing.instance, IronAgeBrewing.GUI_INNKEEPER, sign.getWorld(), pos.getX(), pos.getY(), pos.getZ());
	}
}
