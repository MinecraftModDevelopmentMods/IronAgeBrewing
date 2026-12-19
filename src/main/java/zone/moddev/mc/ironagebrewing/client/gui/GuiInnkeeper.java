package zone.moddev.mc.ironagebrewing.client.gui;

import java.io.IOException;

import zone.moddev.mc.ironagebrewing.api.container.ContainerInnkeeper;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityHangingInnSign;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;

public class GuiInnkeeper extends GuiContainer {
	private static final int WIDTH = 176;
	private static final int HEIGHT = 224;
	private static final int WOOD_DARK = 0xFF2E170A;
	private static final int WOOD_MID = 0xFF6B3A1B;
	private static final int PANEL = 0xFFD4B789;
	private static final int PANEL_DARK = 0xFFC19761;
	private static final int TEXT = 0xFF2F1C10;
	private GuiButton sell;
	private final ContainerInnkeeper container;
	private final TileEntityHangingInnSign sign;

	public GuiInnkeeper(TileEntityHangingInnSign sign, InventoryPlayer playerInventory) {
		super(new ContainerInnkeeper(playerInventory, sign));
		this.container = (ContainerInnkeeper)this.inventorySlots;
		this.sign = sign;
		this.xSize = WIDTH;
		this.ySize = HEIGHT;
	}

	@Override
	public void initGui() {
		super.initGui();
		sell = addButton(new GuiButton(ContainerInnkeeper.ACTION_SELL, guiLeft + 52, guiTop + 75, 72, 20, label("sell")));
		addButton(new GuiButton(ContainerInnkeeper.ACTION_BUY_BOTTLES, guiLeft + 8, guiTop + 108, 52, 16, label("bottles")));
		addButton(new GuiButton(ContainerInnkeeper.ACTION_BUY_GLASSES, guiLeft + 62, guiTop + 108, 52, 16, label("glasses")));
		addButton(new GuiButton(ContainerInnkeeper.ACTION_BUY_MUGS, guiLeft + 116, guiTop + 108, 52, 16, label("mugs")));
	}

	private String label(String key, Object... args) {
		return I18n.format("gui.ironagebrewing.inn." + key, args);
	}

	@Override
	protected void actionPerformed(GuiButton button) throws IOException {
		mc.playerController.sendEnchantPacket(container.windowId, button.id);
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		sell.enabled = container.getOffer() > 0 && container.getOffer() <= container.getPurse();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	private void centered(String text, int y) {
		String visible = fontRendererObj.trimStringToWidth(text, WIDTH - 18);
		fontRendererObj.drawString(visible, (WIDTH - fontRendererObj.getStringWidth(visible)) / 2, y, TEXT);
	}

	@Override
	protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
		String name = sign.getInnName();
		centered(name.isEmpty() ? label("default") : name, 10);
		centered(I18n.format("gui.ironagebrewing.innkeeper"), 20);
		centered(label("purse", container.getPurse()), 31);

		int payout = container.getOffer();
		String offer = label("offer", payout);
		if (payout == 0) offer = label("minimum");
		else if (payout > container.getPurse()) offer = label("over");

		centered(offer, 63);
		centered(label("supplies"), 98);
		fontRendererObj.drawString(I18n.format("container.inventory"), 8, 128, TEXT);
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
		drawRect(this.guiLeft, this.guiTop, this.guiLeft + this.xSize, this.guiTop + this.ySize, WOOD_DARK);
		drawRect(this.guiLeft + 3, this.guiTop + 3, this.guiLeft + this.xSize - 3, this.guiTop + this.ySize - 3, WOOD_MID);
		drawRect(this.guiLeft + 7, this.guiTop + 7, this.guiLeft + this.xSize - 7, this.guiTop + 128, PANEL);
		drawRect(this.guiLeft + 7, this.guiTop + 128, this.guiLeft + this.xSize - 7, this.guiTop + this.ySize - 7, PANEL_DARK);
		for (Slot slot : container.inventorySlots) {
			drawSlot(guiLeft + slot.xPos - 1, guiTop + slot.yPos - 1);
		}
	}

	private void drawSlot(int x, int y) {
		drawRect(x, y, x + 18, y + 18, 0xFF3B2111);
		drawRect(x + 1, y + 1, x + 17, y + 17, 0xFF626058);
	}
}
