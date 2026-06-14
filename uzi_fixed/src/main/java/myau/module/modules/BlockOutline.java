// not rat bro XD
package myau.module.modules;

import com.snipinko.SnipinkoConfig;
import myau.Myau;
import myau.event.EventTarget;
import myau.events.Render3DEvent;
import myau.events.TickEvent;
import myau.event.types.EventType;
import myau.mixin.IAccessorRenderManager;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ModeProperty;
import myau.util.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public class BlockOutline extends Module {

    private static final Minecraft mc = Minecraft.getMinecraft();

    
    private final Map<BlockPos, Long> placedBlocks = new LinkedHashMap<>();

    
    public final BooleanProperty bedNukerOverlay = new BooleanProperty("bednuker-overlay", false);
    public final ModeProperty    bedNukerStyle   = new ModeProperty("bednuker-style", 0,
            new String[]{"OUTLINE", "FILLED", "BOTH"}, () -> bedNukerOverlay.getValue());

    public BlockOutline() {
        super("BlockOutline", false, true);
    }

    
    public void registerBlock(BlockPos pos) {
        placedBlocks.put(pos, System.currentTimeMillis());
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (event.getType() != EventType.PRE) return;
        long fadeMs = (long)(SnipinkoConfig.blockOutlineFadeMs * 1000L);
        long now = System.currentTimeMillis();
        placedBlocks.entrySet().removeIf(e -> now - e.getValue() > fadeMs);
    }

    @EventTarget
    public void onRender3D(Render3DEvent event) {
        if (!isEnabled()) return;

        int base = SnipinkoConfig.blockOutlineUseTheme
                ? SnipinkoConfig.theme.argb(0xFF)
                : SnipinkoConfig.blockOutlineColor;
        int r = (base >> 16) & 0xFF;
        int g = (base >>  8) & 0xFF;
        int b =  base        & 0xFF;
        int opacity = SnipinkoConfig.blockOutlineOpacity;
        long fadeMs  = (long)(SnipinkoConfig.blockOutlineFadeMs * 1000L);
        boolean doFill = "fill".equals(SnipinkoConfig.blockOutlineRenderStyle);

        RenderUtil.enableRenderState();

        
        if (bedNukerOverlay.getValue()) {
            BedNuker bn = (BedNuker) Myau.moduleManager.modules.get(BedNuker.class);
            if (bn != null && bn.isEnabled()) {
                BlockPos target = bn.getTargetBed();
                if (target != null && mc.theWorld != null && !mc.theWorld.isAirBlock(target)) {
                    double h = bn.isTargetBed()
                            ? ((BedESP) Myau.moduleManager.modules.get(BedESP.class)).getHeight()
                            : 1.0;
                    int style = bedNukerStyle.getValue();
                    IAccessorRenderManager arm = (IAccessorRenderManager) mc.getRenderManager();
                    if (style == 1 || style == 2) {
                        
                        AxisAlignedBB aabb = new AxisAlignedBB(
                                target.getX() - arm.getRenderPosX(),
                                target.getY() - arm.getRenderPosY(),
                                target.getZ() - arm.getRenderPosZ(),
                                target.getX() + 1 - arm.getRenderPosX(),
                                target.getY() + h - arm.getRenderPosY(),
                                target.getZ() + 1 - arm.getRenderPosZ());
                        drawFilledBoxAlpha(aabb, r, g, b, opacity);
                    }
                    if (style == 0 || style == 2) {
                        
                        RenderUtil.drawBlockBoundingBox(target, h, r, g, b, opacity, 2.0f);
                    }
                }
            }
        }

        
        if (!SnipinkoConfig.blockOutlineOnlyScaffold) {
            MovingObjectPosition mop = mc.objectMouseOver;
            if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
                BlockPos look = mop.getBlockPos();
                if (mc.theWorld != null && !mc.theWorld.isAirBlock(look)) {
                    drawBlock(look, r, g, b, opacity, doFill, 2.0f);
                }
            }
        }

        
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<BlockPos, Long>> it = placedBlocks.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, Long> e = it.next();
            long age = now - e.getValue();
            if (age > fadeMs) { it.remove(); continue; }
            int alpha = fadeMs > 0 ? (int)(opacity * (1.0 - (double) age / fadeMs)) : 0;
            if (alpha <= 0) { it.remove(); continue; }
            drawBlock(e.getKey(), r, g, b, alpha, doFill, 1.5f);
        }

        RenderUtil.disableRenderState();
    }

    private static void drawBlock(BlockPos pos, int r, int g, int b, int alpha, boolean fill, float lineWidth) {
        if (fill) {
            IAccessorRenderManager arm = (IAccessorRenderManager) Minecraft.getMinecraft().getRenderManager();
            double ox = -arm.getRenderPosX();
            double oy = -arm.getRenderPosY();
            double oz = -arm.getRenderPosZ();
            AxisAlignedBB aabb = new AxisAlignedBB(
                    pos.getX() + ox, pos.getY() + oy, pos.getZ() + oz,
                    pos.getX() + 1 + ox, pos.getY() + 1 + oy, pos.getZ() + 1 + oz);
            drawFilledBoxAlpha(aabb, r, g, b, alpha);
        } else {
            RenderUtil.drawBlockBoundingBox(pos, 1.0, r, g, b, alpha, lineWidth);
        }
    }

    
    private static void drawFilledBoxAlpha(AxisAlignedBB bb, int r, int g, int b, int a) {
        net.minecraft.client.renderer.Tessellator tess = net.minecraft.client.renderer.Tessellator.getInstance();
        net.minecraft.client.renderer.WorldRenderer wr = tess.getWorldRenderer();
        wr.begin(7, net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION_COLOR);
        wr.pos(bb.minX,bb.minY,bb.minZ).color(r,g,b,a).endVertex();
        wr.pos(bb.minX,bb.minY,bb.maxZ).color(r,g,b,a).endVertex();
        wr.pos(bb.maxX,bb.minY,bb.maxZ).color(r,g,b,a).endVertex();
        wr.pos(bb.maxX,bb.minY,bb.minZ).color(r,g,b,a).endVertex();
        wr.pos(bb.minX,bb.maxY,bb.minZ).color(r,g,b,a).endVertex();
        wr.pos(bb.minX,bb.maxY,bb.maxZ).color(r,g,b,a).endVertex();
        wr.pos(bb.maxX,bb.maxY,bb.maxZ).color(r,g,b,a).endVertex();
        wr.pos(bb.maxX,bb.maxY,bb.minZ).color(r,g,b,a).endVertex();
        wr.pos(bb.minX,bb.minY,bb.minZ).color(r,g,b,a).endVertex();
        wr.pos(bb.minX,bb.maxY,bb.minZ).color(r,g,b,a).endVertex();
        wr.pos(bb.maxX,bb.maxY,bb.minZ).color(r,g,b,a).endVertex();
        wr.pos(bb.maxX,bb.minY,bb.minZ).color(r,g,b,a).endVertex();
        wr.pos(bb.minX,bb.minY,bb.maxZ).color(r,g,b,a).endVertex();
        wr.pos(bb.minX,bb.maxY,bb.maxZ).color(r,g,b,a).endVertex();
        wr.pos(bb.maxX,bb.maxY,bb.maxZ).color(r,g,b,a).endVertex();
        wr.pos(bb.maxX,bb.minY,bb.maxZ).color(r,g,b,a).endVertex();
        wr.pos(bb.minX,bb.minY,bb.minZ).color(r,g,b,a).endVertex();
        wr.pos(bb.minX,bb.maxY,bb.minZ).color(r,g,b,a).endVertex();
        wr.pos(bb.minX,bb.maxY,bb.maxZ).color(r,g,b,a).endVertex();
        wr.pos(bb.minX,bb.minY,bb.maxZ).color(r,g,b,a).endVertex();
        wr.pos(bb.maxX,bb.minY,bb.minZ).color(r,g,b,a).endVertex();
        wr.pos(bb.maxX,bb.maxY,bb.minZ).color(r,g,b,a).endVertex();
        wr.pos(bb.maxX,bb.maxY,bb.maxZ).color(r,g,b,a).endVertex();
        wr.pos(bb.maxX,bb.minY,bb.maxZ).color(r,g,b,a).endVertex();
        tess.draw();
    }
}
