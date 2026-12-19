package zone.moddev.mc.ironagebrewing.api.network;

import java.util.UUID;

import javax.annotation.Nullable;

import io.netty.buffer.ByteBuf;
import zone.moddev.mc.ironagebrewing.IronAgeBrewing;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Only the visible job and sleeping pose travel to observers. Trade history stays on the server. */
public final class InnkeeperMessage implements IMessage {
	private int id;
	private UUID uuid;
	private boolean working;
	private boolean human;
	private boolean male;
	private String name;
	private int facing;

	public InnkeeperMessage() { }

	private InnkeeperMessage(EntityVillager villager) {
		id = villager.getEntityId();
		uuid = villager.getUniqueID();

		NBTTagCompound data = villager.getEntityData();
		NBTTagCompound previous = data.getCompoundTag("IronAgeFormerCareer");
		working = data.getBoolean("IronAgeInnkeeper");
		human = previous.hasKey("Male");
		male = previous.getBoolean("Male");
		name = human ? previous.getString("Name") : villager.getCustomNameTag();
		facing = data.hasKey("IronAgeInnFacing") ? data.getInteger("IronAgeInnFacing") : -1;
	}

	public static void broadcast(EntityVillager villager) {
		WorldServer world = (WorldServer)villager.world;
		for (EntityPlayer player : world.getEntityTracker().getTrackingPlayers(villager)) {
			send(villager, (EntityPlayerMP)player);
		}
	}

	public static void send(EntityVillager villager, EntityPlayerMP player) {
		IronAgeBrewingNetwork.channel.sendTo(new InnkeeperMessage(villager), player);
	}

	@Override
	public void toBytes(ByteBuf buf) {
		buf.writeInt(id);
		buf.writeLong(uuid.getMostSignificantBits());
		buf.writeLong(uuid.getLeastSignificantBits());
		buf.writeBoolean(working);
		buf.writeBoolean(human);
		buf.writeBoolean(male);
		ByteBufUtils.writeUTF8String(buf, name);
		buf.writeByte(facing);
	}

	@Override
	public void fromBytes(ByteBuf buf) {
		id = buf.readInt();
		uuid = new UUID(buf.readLong(), buf.readLong());
		working = buf.readBoolean();
		human = buf.readBoolean();
		male = buf.readBoolean();
		name = ByteBufUtils.readUTF8String(buf);
		facing = buf.readByte();
	}

	@Nullable
	public EntityVillager apply(net.minecraft.world.World world) {
		if (world == null || !world.isRemote) return null;
		Entity villager = world.getEntityByID(id);
		if (!(villager instanceof EntityVillager) || !uuid.equals(villager.getUniqueID())) return null;

		NBTTagCompound data = villager.getEntityData();
		data.setBoolean("IronAgeInnkeeper", working);
		data.setBoolean("InnHuman", human);
		data.setBoolean("InnMale", male);
		data.setString("InnName", name);
		data.setInteger("InnFacing", facing);
		return (EntityVillager)villager;
	}

	public static final class Handler implements IMessageHandler<InnkeeperMessage, IMessage> {
		@Override
		public IMessage onMessage(InnkeeperMessage message, MessageContext context) {
			IronAgeBrewing.proxy.updateInnkeeper(message);
			return null;
		}
	}
}
