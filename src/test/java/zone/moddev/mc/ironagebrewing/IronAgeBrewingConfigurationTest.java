package zone.moddev.mc.ironagebrewing;

import java.io.File;
import java.lang.reflect.Field;

import net.minecraftforge.fml.relauncher.FMLInjectionData;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.*;

public class IronAgeBrewingConfigurationTest {
	@Rule public TemporaryFolder temporary = new TemporaryFolder();

	@Test
	public void settingsAreCreatedSavedAndAppliedOnReload() throws Exception {
		int previousMultiplier = IronAgeBrewingConfiguration.DRINK_TIME_MULTIPLIER;
		// Forge normally supplies the game directory before constructing a Configuration.
		Field home = FMLInjectionData.class.getDeclaredField("minecraftHome");
		home.setAccessible(true);
		Object previousHome = home.get(null);
		home.set(null, temporary.getRoot());
		try {
			File file = new File(temporary.getRoot(), "ironagebrewing.cfg");
			IronAgeBrewingConfiguration.load(file);
			assertTrue(file.isFile());
			assertEquals(24000, IronAgeBrewingConfiguration.scaleDrinkTicks(24000));
			assertTrue(IronAgeBrewingConfiguration.getConfiguration().getCategory("wood_integrations").requiresMcRestart());

			IronAgeBrewingConfiguration.getConfiguration().get("brewing", "drinkTimeMultiplier", 10).set(1);
			IronAgeBrewingConfiguration.getConfiguration().save();
			IronAgeBrewingConfiguration.load(file);
			assertEquals(2400, IronAgeBrewingConfiguration.scaleDrinkTicks(24000));

			IronAgeBrewingConfiguration.getConfiguration().get("brewing", "drinkTimeMultiplier", 10).set(0);
			IronAgeBrewingConfiguration.getConfiguration().save();
			IronAgeBrewingConfiguration.load(file);
			assertEquals(1, IronAgeBrewingConfiguration.DRINK_TIME_MULTIPLIER);
		} finally {
			IronAgeBrewingConfiguration.DRINK_TIME_MULTIPLIER = previousMultiplier;
			home.set(null, previousHome);
		}
	}
}
