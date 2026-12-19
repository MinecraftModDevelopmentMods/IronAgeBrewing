package zone.moddev.mc.ironagebrewing;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import zone.moddev.mc.ironagebrewing.api.tile.TileEntityFoudre;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityFoudrePort;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityHangingInnSign;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityPotStill;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityPotStillPort;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.FMLLog;
import net.minecraftforge.fml.common.event.FMLMissingMappingsEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;

/**
 * Narrow migration for saves made with the never-released IAF 1.0 development branch.
 * Published 0.4 worlds have none of these brewing identities. The target registry
 * names must not already be present in the donor snapshot: Forge 1.10 cannot safely
 * remap two old numeric IDs onto one target (it can fall back to level.dat_old).
 */
public final class DonorBrewingMigration {
	private static final String OLD = "ironagefurniture:";
	private static final String NEW = IronAgeBrewing.MODID + ":";
	private static final String[] WOODS = { "oak", "spruce", "birch", "jungle", "acacia", "big_oak" };
	private static final Map<String, String> IDS = makeIds();

	private DonorBrewingMigration() { }

	private static Map<String, String> makeIds() {
		Map<String, String> ids = new LinkedHashMap<String, String>();
		ids.put(OLD + "hanging_inn_sign", NEW + "hanging_inn_sign");
		ids.put(OLD + "drinkware", NEW + "drinkware");
		ids.put(OLD + "fluid_bottle", NEW + "fluid_bottle");
		for (String wood : WOODS) {
			for (String stem : new String[] { "foudre_wood_ironage_", "pot_still_wood_ironage_" }) {
				String name = stem + wood;
				ids.put(OLD + name, NEW + name);
				ids.put(OLD + name + "_upper", NEW + name + "_upper");
			}
		}
		return Collections.unmodifiableMap(ids);
	}

	public static Map<String, String> ids() { return IDS; }

	/** Register read aliases first, then the new IDs so fresh saves write the new IDs. */
	public static void registerTileEntities() {
		registerTile(TileEntityHangingInnSign.class, "hanging_inn_sign");
		registerTile(TileEntityFoudre.class, "foudre_wood_ironage");
		registerTile(TileEntityFoudrePort.class, "foudre_wood_ironage_port");
		registerTile(TileEntityPotStill.class, "pot_still_wood_ironage");
		registerTile(TileEntityPotStillPort.class, "pot_still_wood_ironage_port");
	}

	private static void registerTile(Class<? extends TileEntity> type, String id) {
		TileEntity.addMapping(type, OLD + id);
		GameRegistry.registerTileEntity(type, NEW + id);
	}

	public static void remap(FMLMissingMappingsEvent event) {
		for (FMLMissingMappingsEvent.MissingMapping mapping : event.getAll()) {
			String replacement = IDS.get(mapping.resourceLocation.toString());
			if (replacement == null) continue;
			ResourceLocation target = new ResourceLocation(replacement);
			if (mapping.type == GameRegistry.Type.BLOCK) {
				Block block = Block.REGISTRY.getObject(target);
				if (block == null || block == net.minecraft.init.Blocks.AIR) {
					FMLLog.warning("[ironagebrewing] Cannot migrate missing block %s", mapping.resourceLocation);
					continue;
				}
				mapping.remap(block);
			} else if (mapping.type == GameRegistry.Type.ITEM) {
				Item item = Item.REGISTRY.getObject(target);
				if (item == null) {
					// Hidden upper halves never had an ItemBlock.
					mapping.ignore();
					continue;
				}
				mapping.remap(item);
			}
			FMLLog.info("[ironagebrewing] Migrated unreleased donor mapping %s to %s",
				mapping.resourceLocation, replacement);
		}
	}
}
