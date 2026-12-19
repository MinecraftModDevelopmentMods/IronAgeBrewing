package zone.moddev.mc.ironagebrewing.api.tile;

import java.util.Arrays;
import java.util.UUID;

import javax.annotation.Nullable;

import com.google.gson.JsonParseException;

import zone.moddev.mc.ironagebrewing.IronAgeBrewingConfiguration;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;

public class TileEntityHangingInnSign extends TileEntity {
	public static final int LINE_COUNT = 4;
	public static final int LINE_LENGTH = 32;

	private final String[] lines = new String[LINE_COUNT];
	private UUID owner;
	private UUID keeper;
	private int purse = IronAgeBrewingConfiguration.INNKEEPER_DAILY_PURSE;
	private long purseDay = -1;

	public TileEntityHangingInnSign() {
		Arrays.fill(lines, "");
	}

	public String getLine(int index) {
		return lines[index];
	}

	public String getInnName() {
		StringBuilder name = new StringBuilder();

		for (String line : lines) {
			if (!line.trim().isEmpty()) {
				if (name.length() > 0) name.append(' ');
				name.append(line.trim());
			}
		}

		return name.toString();
	}

	private static String clean(String text) {
		String plain = ChatAllowedCharacters.filterAllowedCharacters(text);
		return plain.substring(0, Math.min(LINE_LENGTH, plain.length()));
	}

	public void setLines(String[] text) {
		if (text.length != LINE_COUNT) return;

		for (int i = 0; i < LINE_COUNT; i++) {
			lines[i] = clean(text[i]);
		}

		sync();
	}

	public void place(UUID owner, String name) {
		this.owner = owner;
		keeper = null;
		lines[0] = clean(name);
		sync();
	}

	public boolean isOwner(UUID id) {
		return id != null && id.equals(owner);
	}

	public boolean canEdit(EntityPlayer player) {
		return isOwner(player.getUniqueID()) && !player.isSpectator() && world == player.world
			&& world.getTileEntity(pos) == this && player.getDistanceSqToCenter(pos) <= 64;
	}

	@Nullable
	public UUID getKeeperUuid() {
		return keeper;
	}

	public void setKeeper(@Nullable UUID id) {
		keeper = id;
		sync();
	}

	// The purse belongs to the inn. Dismissing a villager must not reset today's allowance.
	public int getPurse() {
		if (world != null && !world.isRemote) refreshPurse(world.getWorldTime());
		return purse;
	}

	void refreshPurse(long ticks) {
		long day = ticks / 24000L;

		if (day != purseDay) {
			purseDay = day;
			purse = IronAgeBrewingConfiguration.INNKEEPER_DAILY_PURSE;
			markDirty();
		}
	}

	public boolean spendPurse(int emeralds) {
		if (emeralds <= 0 || emeralds > getPurse()) return false;

		purse -= emeralds;
		markDirty();
		return true;
	}

	@Override
	public void readFromNBT(NBTTagCompound tag) {
		super.readFromNBT(tag);

		for (int i = 0; i < LINE_COUNT; i++) {
			String json = tag.getString("Text" + (i + 1));
			try {
				ITextComponent text = json.isEmpty() ? null : ITextComponent.Serializer.jsonToComponent(json);
				lines[i] = text == null ? "" : clean(text.getUnformattedText());
			} catch (JsonParseException plainText) {
				lines[i] = clean(json);
			}
		}

		if (!tag.hasKey("Text1")) lines[0] = clean(tag.getString("InnName"));
		owner = readId(tag, "OwnerId");
		keeper = readId(tag, "KeeperId");
		purse = Math.max(0, Math.min(tag.getInteger("Purse"), IronAgeBrewingConfiguration.INNKEEPER_DAILY_PURSE));
		purseDay = tag.hasKey("PurseDay") ? tag.getLong("PurseDay") : -1;
	}

	@Nullable
	private static UUID readId(NBTTagCompound tag, String key) {
		String value = tag.getString(key);

		try {
			return value.isEmpty() ? null : UUID.fromString(value);
		} catch (IllegalArgumentException invalidId) {
			return null;
		}
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound tag) {
		super.writeToNBT(tag);

		for (int i = 0; i < LINE_COUNT; i++) {
			tag.setString("Text" + (i + 1), ITextComponent.Serializer.componentToJson(new TextComponentString(lines[i])));
		}

		tag.setString("OwnerId", owner == null ? "" : owner.toString());
		tag.setString("KeeperId", keeper == null ? "" : keeper.toString());
		tag.setInteger("Purse", purse);
		tag.setLong("PurseDay", purseDay);
		return tag;
	}

	@Override
	public SPacketUpdateTileEntity getUpdatePacket() {
		return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
	}

	@Override
	public NBTTagCompound getUpdateTag() {
		return writeToNBT(new NBTTagCompound());
	}

	@Override
	public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
		readFromNBT(packet.getNbtCompound());
	}

	private void sync() {
		markDirty();

		if (world != null && !world.isRemote) {
			IBlockState state = world.getBlockState(pos);
			world.notifyBlockUpdate(pos, state, state, 3);
		}
	}
}
