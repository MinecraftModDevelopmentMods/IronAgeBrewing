package zone.moddev.mc.ironagebrewing.client.render;

import org.lwjgl.opengl.GL11;

import zone.moddev.mc.ironagebrewing.api.Blocks.PotStill;
import zone.moddev.mc.ironagebrewing.api.tile.TileEntityPotStill;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.VertexBuffer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

public class TileEntityPotStillRenderer extends TileEntitySpecialRenderer<TileEntityPotStill> {
	// The two burner_ember faces meet at x=16. Draw one continuous fire just ahead of their z=-1.05 plane.
	private static final double FIREBOX_Z = -1.08D;
	private static final double BOTTOM = 3.5D;
	private static final double TOP = 6.55D;

	@Override
	public void renderTileEntityAt(TileEntityPotStill still, double x, double y, double z, float partialTicks,
			int destroyStage) {
		if (!still.isDistilling()) {
			return;
		}

		IBlockState state = still.getWorld().getBlockState(still.getPos());
		if (!(state.getBlock() instanceof PotStill)) {
			return;
		}

		this.bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
		TextureAtlasSprite fire = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite("minecraft:blocks/furnace_front_on");

		GlStateManager.pushMatrix();
		GlStateManager.translate(x + 0.5D, y, z + 0.5D);
		GlStateManager.rotate(-state.getValue(PotStill.FACING).getHorizontalAngle(), 0, 1, 0);
		GlStateManager.scale(1.0D / 16, 1.0D / 16, 1.0D / 16);
		GlStateManager.translate(-8, 0, -8);
		GlStateManager.disableLighting();

		Tessellator tessellator = Tessellator.getInstance();
		VertexBuffer buffer = tessellator.getBuffer();
		buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_LMAP_COLOR);
		vertex(buffer, fire, 12, BOTTOM, 12, 16);
		vertex(buffer, fire, 12, TOP, 12, 12);
		vertex(buffer, fire, 20, TOP, 4, 12);
		vertex(buffer, fire, 20, BOTTOM, 4, 16);
		tessellator.draw();

		GlStateManager.enableLighting();
		GlStateManager.popMatrix();
	}

	private static void vertex(VertexBuffer buffer, TextureAtlasSprite sprite, double x, double y, int u, int v) {
		buffer.pos(x, y, FIREBOX_Z).tex(sprite.getInterpolatedU(u), sprite.getInterpolatedV(v))
			.lightmap(240, 240).color(255, 255, 255, 255).endVertex();
	}
}
