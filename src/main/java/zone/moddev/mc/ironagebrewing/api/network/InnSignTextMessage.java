package zone.moddev.mc.ironagebrewing.api.network;

import zone.moddev.mc.ironagebrewing.api.container.ContainerInnSign;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityHangingInnSign;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** The open editor identifies the sign. Clients only submit the four lines of text. */
public final class InnSignTextMessage implements IMessage {
	private int window;
	private final String[] lines = new String[TileEntityHangingInnSign.LINE_COUNT];

	public InnSignTextMessage() { }

	public InnSignTextMessage(int window, String[] text) {
		this.window = window;
		System.arraycopy(text, 0, lines, 0, lines.length);
	}

	@Override
	public void fromBytes(ByteBuf buf) {
		window = buf.readInt();
		for (int i = 0; i < lines.length; i++) lines[i] = ByteBufUtils.readUTF8String(buf);
	}

	@Override
	public void toBytes(ByteBuf buf) {
		buf.writeInt(window);
		for (String line : lines) ByteBufUtils.writeUTF8String(buf, line);
	}

	public static final class Handler implements IMessageHandler<InnSignTextMessage, IMessage> {
		@Override
		public IMessage onMessage(InnSignTextMessage message, MessageContext context) {
			EntityPlayerMP player = context.getServerHandler().playerEntity;

			player.getServerWorld().addScheduledTask(() -> {
				if (player.openContainer instanceof ContainerInnSign && player.openContainer.windowId == message.window) {
					((ContainerInnSign)player.openContainer).save(player, message.lines);
				}
			});

			return null;
		}
	}
}
