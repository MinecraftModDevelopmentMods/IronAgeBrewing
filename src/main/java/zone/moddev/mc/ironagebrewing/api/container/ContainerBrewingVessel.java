package zone.moddev.mc.ironagebrewing.api.container;

import java.util.function.BooleanSupplier;

import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.IInventory;

/** Some networks only synchronise their fluid mode to players viewing the network device. */
public abstract class ContainerBrewingVessel extends Container {
	private static final int INLET = 1;
	private static final int OUTLET = 2;
	private final IInventory vessel;
	private final BooleanSupplier inlet;
	private final BooleanSupplier outlet;
	private int connections;

	protected ContainerBrewingVessel(IInventory vessel, BooleanSupplier inlet, BooleanSupplier outlet) {
		this.vessel = vessel;
		this.inlet = inlet;
		this.outlet = outlet;
	}

	@Override
	public void detectAndSendChanges() {
		super.detectAndSendChanges();

		int current = (this.inlet.getAsBoolean() ? INLET : 0) | (this.outlet.getAsBoolean() ? OUTLET : 0);
		if (current != this.connections) {
			this.connections = current;

			// The first field after the inventory fields belongs to the open screen only.
			for (IContainerListener listener : this.listeners) {
				listener.sendProgressBarUpdate(this, this.vessel.getFieldCount(), current);
			}
		}
	}

	@Override
	public void updateProgressBar(int id, int data) {
		if (id == this.vessel.getFieldCount()) {
			this.connections = data;
		} else {
			this.vessel.setField(id, data);
		}
	}

	public boolean hasConnectedInlet() {
		return (this.connections & INLET) != 0;
	}

	public boolean hasConnectedOutlet() {
		return (this.connections & OUTLET) != 0;
	}
}
