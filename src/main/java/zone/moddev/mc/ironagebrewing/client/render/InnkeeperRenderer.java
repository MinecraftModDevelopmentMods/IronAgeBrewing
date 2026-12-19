package zone.moddev.mc.ironagebrewing.client.render;

import javax.annotation.Nullable;

import zone.moddev.mc.ironagebrewing.IronAgeBrewing;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelVillager;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Only replace the renderer of the individual on duty. Other villagers keep their mod's renderer. */
public final class InnkeeperRenderer {
	private final Outfit villager = new Outfit(false);
	private final Outfit human = new Outfit(true);

	public static void onAssignment(@Nullable EntityVillager keeper) {
		if (keeper == null || !keeper.getEntityData().getBoolean("InnHuman")) return;

		// MCA draws the profession label after Forge's living render event, even when cancelled.
		// Choose the renderer before that call and leave other humans entirely in MCA's hands.
		RenderManager manager = Minecraft.getMinecraft().getRenderManager();
		Render<EntityVillager> original = manager.getEntityRenderObject(keeper);
		if (original != null && original.getClass().getName().equals("mca.client.render.RenderHuman")) {
			manager.entityRenderMap.replace(keeper.getClass(), original, new HumanRenderer(original));
		}
	}

	@SubscribeEvent
	public void draw(RenderLivingEvent.Pre<?> event) {
		if (!(event.getEntity() instanceof EntityVillager) || event.getRenderer() instanceof Outfit) return;
		EntityVillager keeper = (EntityVillager)event.getEntity();
		NBTTagCompound data = keeper.getEntityData();
		if (!data.getBoolean("IronAgeInnkeeper")) return;

		event.setCanceled(true);
		Outfit outfit = data.getBoolean("InnHuman") ? human : villager;
		outfit.doRender(keeper, event.getX(), event.getY(), event.getZ(), keeper.rotationYaw,
			Minecraft.getMinecraft().getRenderPartialTicks());
	}

	private static final class HumanRenderer extends Outfit {
		private final Render<EntityVillager> original;

		HumanRenderer(Render<EntityVillager> original) {
			super(true);
			this.original = original;
		}

		@Override
		public void doRender(EntityVillager villager, double x, double y, double z, float yaw, float ticks) {
			if (villager.getEntityData().getBoolean("IronAgeInnkeeper")) {
				super.doRender(villager, x, y, z, yaw, ticks);
			} else {
				original.doRender(villager, x, y, z, yaw, ticks);
			}
		}

		@Override
		public void setRenderOutlines(boolean enabled) {
			super.setRenderOutlines(enabled);
			original.setRenderOutlines(enabled);
		}

		@Override
		public void doRenderShadowAndFire(Entity entity, double x, double y, double z, float yaw, float ticks) {
			original.doRenderShadowAndFire(entity, x, y, z, yaw, ticks);
		}
	}

	private static class Outfit extends RenderLiving<EntityVillager> {
		private static final ResourceLocation ROBE = skin("innkeeper");
		private static final ResourceLocation SHIRT = skin("innkeeper_male");
		private static final ResourceLocation DRESS = skin("innkeeper_female");
		private final boolean human;

		Outfit(boolean human) {
			super(Minecraft.getMinecraft().getRenderManager(), human ? new ModelBiped(0) : new ModelVillager(0), 0);
			this.human = human;
		}

		private static ResourceLocation skin(String name) {
			return new ResourceLocation(IronAgeBrewing.MODID, "textures/entity/" + name + ".png");
		}

		@Override
		protected ResourceLocation getEntityTexture(EntityVillager keeper) {
			if (!human) return ROBE;
			return keeper.getEntityData().getBoolean("InnMale") ? SHIRT : DRESS;
		}

		@Override
		protected void preRenderCallback(EntityVillager keeper, float partialTicks) {
			if (!human) GlStateManager.scale(0.9375F, 0.9375F, 0.9375F);
		}

		@Override
		protected void applyRotations(EntityVillager keeper, float age, float yaw, float partialTicks) {
			int facing = keeper.getEntityData().getInteger("InnFacing");
			if (facing < 0) {
				super.applyRotations(keeper, age, yaw, partialTicks);
				return;
			}

			// Turn the head towards the pillow and centre the body across the two bed cells.
			GlStateManager.translate(0, human ? 0.165F : 0.19F, 0);
			GlStateManager.rotate(-EnumFacing.getHorizontal(facing).getHorizontalAngle(), 0, 1, 0);
			GlStateManager.translate(0, 0, -0.98F);
			GlStateManager.rotate(90, 1, 0, 0);
		}

		@Override
		public void renderName(EntityVillager keeper, double x, double y, double z) {
			if (!Minecraft.isGuiEnabled() || keeper.isInvisible() || renderManager.pointedEntity != keeper) return;

			String name = keeper.getEntityData().getString("InnName");
			String title = I18n.format("entity.Villager.ironagebrewing.innkeeper");
			renderLivingLabel(keeper, name.isEmpty() ? title : name + " · " + title, x, y, z, 32);
		}
	}
}
