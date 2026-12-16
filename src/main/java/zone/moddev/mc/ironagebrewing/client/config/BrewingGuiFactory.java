package zone.moddev.mc.ironagebrewing.client.config;

import java.util.Collections;
import java.util.Set;

import zone.moddev.mc.ironagebrewing.IronAgeBrewing;
import zone.moddev.mc.ironagebrewing.IronAgeBrewingConfiguration;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.client.IModGuiFactory;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

/** Connects the Mods menu to Forge's configuration editor and persists accepted changes. */
@Mod.EventBusSubscriber(Side.CLIENT)
public final class BrewingGuiFactory implements IModGuiFactory {
	@Override
	public void initialize(Minecraft minecraft) { }

	@Override
	public Class<? extends GuiScreen> mainConfigGuiClass() {
		return GuiBrewingConfig.class;
	}

	@Override
	public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() {
		return Collections.emptySet();
	}

	@Override
	public RuntimeOptionGuiHandler getHandlerFor(RuntimeOptionCategoryElement element) {
		return null;
	}

	@SubscribeEvent
	public static void configChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
		if (IronAgeBrewing.MODID.equals(event.getModID())) {
			IronAgeBrewingConfiguration.getConfiguration().save();
		}
	}
}
