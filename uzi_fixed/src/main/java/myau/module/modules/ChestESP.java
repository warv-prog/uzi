// not rat bro XD
package myau.module.modules;

import com.snipinko.ArrayListOverlay;
import com.snipinko.SnipinkoConfig;
import myau.event.EventTarget;
import myau.events.Render3DEvent;
import myau.mixin.IAccessorRenderManager;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.IntProperty;
import myau.property.properties.ModeProperty;
import myau.util.RenderUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.client.Minecraft;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityEnderChest;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EnumFacing;

import java.util.stream.Collectors;

public class ChestESP extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    public final ModeProperty style = new ModeProperty("style", 0, new String[]{"OUTLINE", "FILL"});
    public final ModeProperty color = new ModeProperty("color", 0,
            new String[]{"THEME","WHITE","RED","ORANGE","YELLOW","GREEN","SKY","INDIGO","PURPLE"});
    public final IntProperty opacity = new IntProperty("opacity", 80, 0, 255,
            () -> style.getValue() == 1);
    public final BooleanProperty fade = new BooleanProperty("fade", false);
    public final IntProperty fadeSpeed100 = new IntProperty("speed", 18, 1, 100,
            () -> fade.getValue());
    public final ModeProperty fade2nd = new ModeProperty("2ndColor", 0,
            new String[]{"GRAY","WHITE","RED","ORANGE","YELLOW","GREEN","SKY","INDIGO","PURPLE"},
            () -> fade.getValue());

    private long  lastFrameMs = -1;
    private float wavePhase   = 0f;

    public ChestESP() {
        super("ChestESP", false);
    }

    private int resolveBaseColor() {
        int themeRgb = SnipinkoConfig.theme.argb(0xFF);
        int idx = color.getValue();
        if (idx == 0) return themeRgb | 0xFF000000;
        return ArrayListOverlay.PALETTE[Math.min(idx - 1, ArrayListOverlay.PALETTE.length - 1)] | 0xFF000000;
    }

    private int resolveColor() {
        int base = resolveBaseColor();
        if (!fade.getValue()) return base;
        float t = (float)(0.5 + 0.5 * Math.sin(wavePhase));
        int idx2 = fade2nd.getValue();
        int second = (idx2 == 0)
                ? ArrayListOverlay.GRAY_COLOR
                : ArrayListOverlay.PALETTE[Math.min(idx2 - 1, ArrayListOverlay.PALETTE.length - 1)] | 0xFF000000;
        return lerpColor(second, base, t);
    }

    private static int lerpColor(int a, int b, float t) {
        int ar=(a>>16)&0xFF, ag=(a>>8)&0xFF, ab=a&0xFF;
        int br=(b>>16)&0xFF, bg=(b>>8)&0xFF, bb2=b&0xFF;
        return 0xFF000000
             | ((int)(ar + (br-ar)*t) << 16)
             | ((int)(ag + (bg-ag)*t) << 8)
             |  (int)(ab + (bb2-ab)*t);
    }

    @EventTarget
    public void onRender(Render3DEvent event) {
        if (!this.isEnabled()) return;

        long now = System.currentTimeMillis();
        if (lastFrameMs >= 0) {
            float dt  = (now - lastFrameMs) / 1000f;
            float spd = fadeSpeed100.getValue() / 10f;
            wavePhase += dt * spd * 2f * (float) Math.PI;
            if (wavePhase > 100000f) wavePhase -= 100000f;
        }
        lastFrameMs = now;

        int argb      = resolveColor();
        int r         = (argb >> 16) & 0xFF;
        int g         = (argb >>  8) & 0xFF;
        int b         =  argb        & 0xFF;
        boolean doFill = style.getValue() == 1;
        int fillAlpha  = opacity.getValue();

        RenderUtil.enableRenderState();
        for (TileEntity chest : mc.theWorld.loadedTileEntityList.stream()
                .filter(te -> te instanceof TileEntityChest || te instanceof TileEntityEnderChest)
                .collect(Collectors.toList())) {

            Block block = mc.theWorld.getBlockState(chest.getPos()).getBlock();
            double minX = 0.0625, minZ = 0.0625, maxX = 0.9375, maxZ = 0.9375;

            if (block instanceof BlockChest) {
                EnumFacing facing = mc.theWorld.getBlockState(chest.getPos()).getValue(BlockChest.FACING);
                switch (facing) {
                    case NORTH:
                        if (mc.theWorld.getBlockState(chest.getPos().east()).getBlock() == block) continue;
                        else if (mc.theWorld.getBlockState(chest.getPos().west()).getBlock() == block) minX -= 1;
                        break;
                    case SOUTH:
                        if (mc.theWorld.getBlockState(chest.getPos().west()).getBlock() == block) continue;
                        else if (mc.theWorld.getBlockState(chest.getPos().east()).getBlock() == block) maxX += 1;
                        break;
                    case WEST:
                        if (mc.theWorld.getBlockState(chest.getPos().north()).getBlock() == block) continue;
                        else if (mc.theWorld.getBlockState(chest.getPos().south()).getBlock() == block) maxZ += 1;
                        break;
                    case EAST:
                        if (mc.theWorld.getBlockState(chest.getPos().south()).getBlock() == block) continue;
                        else if (mc.theWorld.getBlockState(chest.getPos().north()).getBlock() == block) minZ -= 1;
                        break;
                    default:
                        continue;
                }
            }

            double ox = -((IAccessorRenderManager) mc.getRenderManager()).getRenderPosX();
            double oy = -((IAccessorRenderManager) mc.getRenderManager()).getRenderPosY();
            double oz = -((IAccessorRenderManager) mc.getRenderManager()).getRenderPosZ();
            AxisAlignedBB aabb = new AxisAlignedBB(
                    chest.getPos().getX() + minX, chest.getPos().getY() + 0.0,
                    chest.getPos().getZ() + minZ, chest.getPos().getX() + maxX,
                    chest.getPos().getY() + 0.875, chest.getPos().getZ() + maxZ
            ).offset(ox, oy, oz);

            if (doFill) {
                // Draw filled box inline (avoids RenderUtil version mismatch)
                net.minecraft.client.renderer.Tessellator tess = net.minecraft.client.renderer.Tessellator.getInstance();
                net.minecraft.client.renderer.WorldRenderer wr = tess.getWorldRenderer();
                wr.begin(7, net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION_COLOR);
                wr.pos(aabb.minX,aabb.minY,aabb.minZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.minX,aabb.minY,aabb.maxZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.maxX,aabb.minY,aabb.maxZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.maxX,aabb.minY,aabb.minZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.minX,aabb.maxY,aabb.minZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.minX,aabb.maxY,aabb.maxZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.maxX,aabb.maxY,aabb.maxZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.maxX,aabb.maxY,aabb.minZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.minX,aabb.minY,aabb.minZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.minX,aabb.maxY,aabb.minZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.maxX,aabb.maxY,aabb.minZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.maxX,aabb.minY,aabb.minZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.minX,aabb.minY,aabb.maxZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.minX,aabb.maxY,aabb.maxZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.maxX,aabb.maxY,aabb.maxZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.maxX,aabb.minY,aabb.maxZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.minX,aabb.minY,aabb.minZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.minX,aabb.maxY,aabb.minZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.minX,aabb.maxY,aabb.maxZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.minX,aabb.minY,aabb.maxZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.maxX,aabb.minY,aabb.minZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.maxX,aabb.maxY,aabb.minZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.maxX,aabb.maxY,aabb.maxZ).color(r,g,b,fillAlpha).endVertex();
                wr.pos(aabb.maxX,aabb.minY,aabb.maxZ).color(r,g,b,fillAlpha).endVertex();
                tess.draw();
                RenderUtil.drawBoundingBox(aabb, r, g, b, 255, 1.0f);
            } else {
                RenderUtil.drawBoundingBox(aabb, r, g, b, 255, 1.5f);
            }
        }
        RenderUtil.disableRenderState();
    }
}
