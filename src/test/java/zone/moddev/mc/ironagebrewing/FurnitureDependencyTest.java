package zone.moddev.mc.ironagebrewing;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.versioning.ArtifactVersion;
import net.minecraftforge.fml.common.versioning.DefaultArtifactVersion;
import net.minecraftforge.fml.common.versioning.VersionParser;

import org.junit.Test;

import static org.junit.Assert.*;

public class FurnitureDependencyTest {

	@Test
	public void acceptsFurniturePatchesWithinTheSameMinecraftRelease() {
		Mod brewing = IronAgeBrewing.class.getAnnotation(Mod.class);
		assertEquals("[1.10.2]", brewing.acceptedMinecraftVersions());

		String prefix = "required-after:ironagefurniture@";
		for (String rule : brewing.dependencies().split(";")) {
			if (rule.startsWith(prefix)) {
				ArtifactVersion furniture = VersionParser.parseVersionReference(rule.substring("required-after:".length()));

				assertTrue(accepts(furniture, "0.5.0.110021"));
				assertTrue(accepts(furniture, "0.5.1.110021"));
				assertTrue(accepts(furniture, "0.5.12.110021"));
				assertFalse(accepts(furniture, "0.4.9.110021"));
				assertFalse(accepts(furniture, "0.6.0.110021"));
				return;
			}
		}

		fail("Brewing must require Iron Age Furniture");
	}

	private static boolean accepts(ArtifactVersion requirement, String version) {
		return requirement.containsVersion(new DefaultArtifactVersion("ironagefurniture", version));
	}
}
