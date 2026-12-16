package zone.moddev.mc.ironagebrewing.client.config;

import java.util.ArrayList;
import java.util.List;

import zone.moddev.mc.ironagebrewing.IronAgeBrewing;
import zone.moddev.mc.ironagebrewing.IronAgeBrewingConfiguration;

import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.common.config.ConfigElement;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.IConfigElement;

public final class GuiBrewingConfig extends GuiConfig {
	public GuiBrewingConfig(GuiScreen parent) {
		super(parent, categories(), IronAgeBrewing.MODID, false, false, "Iron Age Brewing");
	}

	private static List<IConfigElement> categories() {
		List<IConfigElement> elements = new ArrayList<>();
		for (String name : IronAgeBrewingConfiguration.getConfiguration().getCategoryNames()) {
			elements.add(new ConfigElement(IronAgeBrewingConfiguration.getConfiguration().getCategory(name)));
		}
		return elements;
	}
}
