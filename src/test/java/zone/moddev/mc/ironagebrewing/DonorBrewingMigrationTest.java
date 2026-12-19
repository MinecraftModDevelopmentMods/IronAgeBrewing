package zone.moddev.mc.ironagebrewing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.Map;

import org.junit.Test;

public class DonorBrewingMigrationTest {
	@Test public void onlyUnreleasedBrewingIdentitiesMoveToAddon() {
		Map<String, String> ids = DonorBrewingMigration.ids();
		assertEquals(27, ids.size());
		assertEquals("ironagebrewing:hanging_inn_sign", ids.get("ironagefurniture:hanging_inn_sign"));
		assertEquals(ids.size(), new HashSet<String>(ids.values()).size());
		assertEquals("ironagebrewing:drinkware", ids.get("ironagefurniture:drinkware"));
		assertEquals("ironagebrewing:fluid_bottle", ids.get("ironagefurniture:fluid_bottle"));
		assertEquals("ironagebrewing:foudre_wood_ironage_oak_upper",
			ids.get("ironagefurniture:foudre_wood_ironage_oak_upper"));
		assertEquals("ironagebrewing:pot_still_wood_ironage_big_oak",
			ids.get("ironagefurniture:pot_still_wood_ironage_big_oak"));
		assertFalse(ids.containsKey("ironagefurniture:chair_wood_ironage_classic_oak"));
		for (Map.Entry<String, String> entry : ids.entrySet()) {
			assertTrue(entry.getKey().startsWith("ironagefurniture:"));
			assertEquals(entry.getKey().replace("ironagefurniture:", "ironagebrewing:"),
				entry.getValue());
		}
	}
}
