package zone.moddev.mc.ironagebrewing.api;

import java.lang.reflect.Method;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fml.common.FMLLog;
import net.minecraftforge.fml.common.Loader;

/**
 * MCA 5.2 stores jobs in its own enum. Keep the human and its family records alive
 * and let the inn control movement while the human is employed.
 */
final class McaInnkeeper {
	private static McaInnkeeper bridge;

	private final Class<?> human = Class.forName("mca.entity.EntityHuman");
	private final Class<?> movement = Class.forName("mca.enums.EnumMovementState");
	private final Class<?> sleep = Class.forName("mca.ai.AISleep");
	private final Class<?> sleepState = Class.forName("mca.enums.EnumSleepingState");
	private final Class<?> bed = Class.forName("mca.tile.TileVillagerBed");
	private final Class<?> memory = Class.forName("mca.data.PlayerMemory");

	private final Method child = human.getMethod("getIsChild");
	private final Method male = human.getMethod("getIsMale");
	private final Method name = human.getMethod("getVillagerName");
	private final Method permanentId = human.getMethod("getPermanentId");
	private final Method playerMemory = human.getMethod("getPlayerMemory", EntityPlayer.class);
	private final Method greetingDelay = memory.getMethod("getTimeUntilGreeting");
	private final Method delayGreeting = memory.getMethod("setTimeUntilGreeting", int.class);
	private final Method getMovement = human.getMethod("getMovementState");
	private final Method setMovement = human.getMethod("setMovementState", movement);
	private final Method getAI = human.getMethod("getAI", Class.class);
	private final Method sleeping = sleep.getMethod("getIsSleeping");
	private final Method getSleep = sleep.getMethod("getSleepingState");
	private final Method setSleep = sleep.getMethod("setSleepingState", sleepState);
	private final Object interrupted = sleepState.getField("INTERRUPTED").get(null);
	private final Object awake = sleepState.getField("AWAKE").get(null);
	private final Object stay = movement.getField("STAY").get(null);
	private final Object move = movement.getField("MOVE").get(null);
	private final Method occupied = bed.getMethod("getIsVillagerSleepingIn");
	private final Method setOccupied = bed.getMethod("setIsVillagerSleepingIn", boolean.class);
	private final Method setSleeper = bed.getMethod("setSleepingVillagerId", int.class);
	private final Method sleeperId = bed.getMethod("getSleepingVillagerId");

	private McaInnkeeper() throws ReflectiveOperationException { }

	static void init() {
		if (!Loader.isModLoaded("MCA")) return;
		try {
			bridge = new McaInnkeeper();
		} catch (ReflectiveOperationException | LinkageError incompatible) {
			FMLLog.warning("[ironagebrewing] MCA innkeepers unavailable: %s", incompatible);
		}
	}

	static boolean isHuman(EntityVillager villager) {
		return villager.getClass().getName().startsWith("mca.entity.");
	}

	static boolean available(EntityVillager villager) {
		if (bridge == null || !bridge.human.isInstance(villager)) return false;
		try {
			Object rest = bridge.getAI.invoke(villager, bridge.sleep);
			return Boolean.FALSE.equals(bridge.child.invoke(villager)) && rest != null
				&& Boolean.FALSE.equals(bridge.sleeping.invoke(rest));
		} catch (ReflectiveOperationException failed) {
			FMLLog.warning("[ironagebrewing] Cannot check MCA villager: %s", failed);
			return false;
		}
	}

	static void begin(EntityVillager villager, NBTTagCompound original) {
		try {
			original.setString("Movement", ((Enum<?>)bridge.getMovement.invoke(villager)).name());
			original.setBoolean("Male", (Boolean)bridge.male.invoke(villager));
			original.setString("Name", (String)bridge.name.invoke(villager));
			bridge.setMovement.invoke(villager, bridge.stay);
		} catch (ReflectiveOperationException failed) {
			FMLLog.warning("[ironagebrewing] Cannot prepare MCA villager: %s", failed);
		}
	}

	// MCA clears every path in STAY, even paths set by a higher-priority Forge task.
	static void startWalking(EntityVillager villager) {
		if (bridge == null || !bridge.human.isInstance(villager)) return;
		try {
			bridge.setMovement.invoke(villager, bridge.move);
		} catch (ReflectiveOperationException failed) {
			FMLLog.warning("[ironagebrewing] Cannot start MCA path: %s", failed);
		}
	}

	static boolean stayAtInn(EntityVillager villager) {
		if (bridge == null || !bridge.human.isInstance(villager)) return false;
		try {
			bridge.holdGreeting(villager);
			if (villager.getNavigator().noPath() && bridge.getMovement.invoke(villager) != bridge.stay) {
				bridge.setMovement.invoke(villager, bridge.stay);
			}

			// Suppress the trip home at sunset so the keeper can serve evening customers.
			if (villager.world.isDaytime()) return true;
			Object rest = bridge.getAI.invoke(villager, bridge.sleep);
			if (bridge.getSleep.invoke(rest) != bridge.interrupted) {
				bridge.setSleep.invoke(rest, bridge.interrupted);
			}
			return true;
		} catch (ReflectiveOperationException failed) {
			FMLLog.warning("[ironagebrewing] Cannot update MCA innkeeper: %s", failed);
			return false;
		}
	}

	// MCA checks for a visitor within four blocks after movement. Allow one step here
	// so a keeper walking up to a guest cannot greet them under their former job title.
	private void holdGreeting(EntityVillager villager) throws ReflectiveOperationException {
		for (EntityPlayer visitor : villager.world.playerEntities) {
			if (visitor.isSpectator() || villager.getDistanceSqToEntity(visitor) > 25) continue;

			Object record = playerMemory.invoke(villager, visitor);
			if ((Integer)greetingDelay.invoke(record) <= 1) delayGreeting.invoke(record, 20);
		}
	}

	static void end(EntityVillager villager, NBTTagCompound original) {
		if (bridge == null || !original.hasKey("Movement")) return;
		try {
			Object movement = bridge.movement.getField(original.getString("Movement")).get(null);
			bridge.setMovement.invoke(villager, movement);
			bridge.setSleep.invoke(bridge.getAI.invoke(villager, bridge.sleep), bridge.awake);
		} catch (ReflectiveOperationException failed) {
			FMLLog.warning("[ironagebrewing] Cannot restore MCA movement: %s", failed);
		}
	}

	static boolean occupied(TileEntity tile, EntityVillager keeper) {
		if (bridge == null || !bridge.bed.isInstance(tile)) return false;
		try {
			return !bridge.human.isInstance(keeper) || (Boolean)bridge.occupied.invoke(tile);
		} catch (ReflectiveOperationException failed) {
			return true;
		}
	}

	// MCA stores a persistent human ID on the foot of the bed. The entity's network ID changes on reload.
	static void markBed(TileEntity tile, EntityVillager keeper, boolean occupied) {
		if (bridge == null || !bridge.bed.isInstance(tile) || !bridge.human.isInstance(keeper)) return;
		try {
			int id = (Integer)bridge.permanentId.invoke(keeper);
			if (!occupied && (Integer)bridge.sleeperId.invoke(tile) != id) return;
			bridge.setSleeper.invoke(tile, occupied ? id : -1);
			bridge.setOccupied.invoke(tile, occupied);
			tile.markDirty();
		} catch (ReflectiveOperationException failed) {
			FMLLog.warning("[ironagebrewing] Cannot update MCA bed: %s", failed);
		}
	}
}
