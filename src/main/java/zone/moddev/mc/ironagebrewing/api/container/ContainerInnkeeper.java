package zone.moddev.mc.ironagebrewing.api.container;

import java.util.UUID;

import zone.moddev.mc.ironagebrewing.ItemObjectHolder;
import zone.moddev.mc.ironagebrewing.api.InnkeeperManager;
import zone.moddev.mc.ironagebrewing.api.DrinkProperties;
import zone.moddev.mc.ironagebrewing.api.Items.ItemDrinkware;
import zone.moddev.mc.ironagebrewing.api.Items.ItemDrinkware.MaterialType;
import zone.moddev.mc.ironagebrewing.api.Items.ItemDrinkware.VesselType;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityHangingInnSign;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.wrapper.PlayerMainInvWrapper;

public class ContainerInnkeeper extends Container {
	private static final int FIELD_PURSE = 0;
	private static final int FIELD_OFFER = 1;
	public static final int ACTION_SELL = 0;
	public static final int ACTION_BUY_BOTTLES = 1;
	public static final int ACTION_BUY_GLASSES = 2;
	public static final int ACTION_BUY_MUGS = 3;
	private static final int SALE_SLOTS = 4;

	private final TileEntityHangingInnSign sign;
	private final InventoryBasic appraisal = new InventoryBasic("Innkeeper Appraisal", false, SALE_SLOTS);
	private final UUID keeper;
	private int offer;
	private int lastOffer = -1;
	private int clientPurse;
	private int lastPurse = -1;

	public ContainerInnkeeper(InventoryPlayer playerInventory, TileEntityHangingInnSign sign) {
		this.sign = sign;
		this.keeper = sign.getKeeperUuid();

		for (int i = 0; i < SALE_SLOTS; i++) {
			this.addSlotToContainer(new AppraisalSlot(this.appraisal, i, 53 + i * 18, 42));
		}

		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				this.addSlotToContainer(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 138 + row * 18));
			}
		}

		for (int col = 0; col < 9; col++) {
			this.addSlotToContainer(new Slot(playerInventory, col, 8 + col * 18, 198));
		}
	}

	public int getPurse() {
		return sign.getWorld().isRemote ? clientPurse : sign.getPurse();
	}

	public int getOffer() {
		if (sign.getWorld().isRemote) return offer;

		long total = 0;

		for (int i = 0; i < SALE_SLOTS; i++) {
			ItemStack stack = appraisal.getStackInSlot(i);
			if (stack == null) continue;
			if (!DrinkProperties.isAppraisable(stack)) return 0;

			total += DrinkProperties.getStackValueUnits(stack);
		}

		// Container properties are signed shorts. Offers over the daily limit cannot be accepted.
		return (int)Math.min(Short.MAX_VALUE, total / DrinkProperties.VALUE_SCALE);
	}

	// In 1.10 the vanilla container button packet checks the window ID before calling this method.
	@Override
	public boolean enchantItem(EntityPlayer player, int action) {
		if (player.openContainer != this || !canInteractWith(player)) return false;

		switch (action) {
		case ACTION_SELL:
			return sell(player);
		case ACTION_BUY_BOTTLES:
			return buy(player, new ItemStack(Items.GLASS_BOTTLE, 8));
		case ACTION_BUY_GLASSES:
			return buy(player, new ItemStack(ItemObjectHolder.drinkware, 4,
				ItemDrinkware.getMetadata(VesselType.WINE_GLASS, MaterialType.GLASS, 0)));
		case ACTION_BUY_MUGS:
			return buy(player, new ItemStack(ItemObjectHolder.drinkware, 4,
				ItemDrinkware.getMetadata(VesselType.MUG, MaterialType.CLAY, 0)));
		default:
			return false;
		}
	}

	private boolean sell(EntityPlayer player) {
		int emeralds = getOffer();
		if (!sign.spendPurse(emeralds)) return false;

		for (int i = 0; i < SALE_SLOTS; i++) {
			ItemStack sold = appraisal.removeStackFromSlot(i);
			if (sold != null) give(player, DrinkProperties.createEmptyReturn(sold));
		}

		while (emeralds > 0) {
			int count = Math.min(emeralds, Items.EMERALD.getItemStackLimit());
			give(player, new ItemStack(Items.EMERALD, count));
			emeralds -= count;
		}

		return true;
	}

	private static boolean buy(EntityPlayer player, ItemStack goods) {
		for (int slot = 0; slot < player.inventory.mainInventory.length; slot++) {
			ItemStack stack = player.inventory.mainInventory[slot];

			if (stack != null && stack.getItem() == Items.EMERALD && stack.stackSize > 0) {
				player.inventory.decrStackSize(slot, 1);
				give(player, goods);
				return true;
			}
		}

		return false;
	}

	private static void give(EntityPlayer player, ItemStack stack) {
		ItemStack remainder = ItemHandlerHelper.insertItemStacked(new PlayerMainInvWrapper(player.inventory), stack, false);
		if (remainder != null) player.dropItem(remainder, false);
	}

	@Override
	public boolean canInteractWith(EntityPlayer player) {
		return InnkeeperManager.canTrade(player, sign, keeper);
	}

	@Override
	public void onContainerClosed(EntityPlayer player) {
		super.onContainerClosed(player);
		if (player.world.isRemote) return;

		for (int i = 0; i < SALE_SLOTS; i++) {
			ItemStack stack = appraisal.removeStackFromSlot(i);
			if (stack != null) give(player, stack);
		}
	}

	@Override
	public void detectAndSendChanges() {
		super.detectAndSendChanges();
		if (sign.getWorld().isRemote) return;

		int purse = sign.getPurse();
		int payout = getOffer();

		for (IContainerListener listener : listeners) {
			if (purse != lastPurse) listener.sendProgressBarUpdate(this, FIELD_PURSE, purse);
			if (payout != lastOffer) listener.sendProgressBarUpdate(this, FIELD_OFFER, payout);
		}

		lastPurse = purse;
		lastOffer = payout;
	}

	@Override
	public void updateProgressBar(int id, int data) {
		if (id == FIELD_PURSE) clientPurse = data;
		if (id == FIELD_OFFER) offer = data;
	}

	@Override
	public ItemStack transferStackInSlot(EntityPlayer player, int index) {
		if (index < 0 || index >= inventorySlots.size()) return null;

		Slot slot = inventorySlots.get(index);
		if (!slot.getHasStack()) return null;

		ItemStack stack = slot.getStack();
		ItemStack original = stack.copy();

		if (index < SALE_SLOTS) {
			if (!mergeItemStack(stack, SALE_SLOTS, inventorySlots.size(), true)) return null;
		} else if (!DrinkProperties.isAppraisable(stack) || !mergeItemStack(stack, 0, SALE_SLOTS, false)) {
			return null;
		}

		if (stack.stackSize == 0) slot.putStack(null);
		else slot.onSlotChanged();

		return original;
	}

	private static final class AppraisalSlot extends Slot {
		private AppraisalSlot(InventoryBasic inventory, int index, int x, int y) {
			super(inventory, index, x, y);
		}

		@Override
		public boolean isItemValid(ItemStack stack) {
			return DrinkProperties.isAppraisable(stack);
		}
	}
}
