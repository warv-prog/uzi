// not rat bro XD
package myau.module.modules;

import myau.event.EventTarget;
import myau.events.Render3DEvent;
import myau.mixin.IAccessorPlayerControllerMP;
import myau.mixin.IAccessorRenderManager;
import myau.module.Module;
import myau.property.properties.ModeProperty;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;
import org.lwjgl.opengl.GL11;

public class BreakProgress extends Module {

    private static final Minecraft mc = Minecraft.getMinecraft();

    public final ModeProperty style = new ModeProperty("style", 0, new String[]{"NORMAL", "FADE"});

    public BreakProgress() {
        super("BreakProgress", false);
    }

    @EventTarget
    public void onRender3D(Render3DEvent event) {
        if (!isEnabled()) return;
        if (mc.theWorld == null || mc.thePlayer == null) return;

        IAccessorPlayerControllerMP pc =
                (IAccessorPlayerControllerMP) mc.playerController;
        if (!pc.getIsHittingBlock()) return;

        MovingObjectPosition mop = mc.objectMouseOver;
        if (mop == null || mop.typeOfHit != MovingObjectType.BLOCK) return;
        BlockPos pos = mop.getBlockPos();
        if (mc.theWorld.isAirBlock(pos)) return;

        float progress = Math.min(1f, Math.max(0f, pc.getCurBlockDamageMP()));
        String label   = Math.round(progress * 100f) + "%";

        int argb;
        if (style.getValue() == 1) {
            argb = fadeColor(progress);
        } else {
            // Use breakProgressColorIdx: 0=theme, else palette
            int rgb = com.snipinko.ArrayListOverlay.resolveModuleColor(
                    com.snipinko.SnipinkoConfig.breakProgressColorIdx) & 0x00FFFFFF;
            argb = 0xFF000000 | rgb;
        }

        IAccessorRenderManager arm = (IAccessorRenderManager) mc.getRenderManager();
        double rpX = arm.getRenderPosX();
        double rpY = arm.getRenderPosY();
        double rpZ = arm.getRenderPosZ();

        double cx = pos.getX() + 0.5 - rpX;
        double cy = pos.getY() + 1.08 - rpY;
        double cz = pos.getZ() + 0.5 - rpZ;

        float yaw   =  mc.getRenderManager().playerViewY;
        float pitch =  mc.getRenderManager().playerViewX;
        float flip  =  mc.gameSettings.thirdPersonView == 2 ? -1f : 1f;
        float scale = 0.025f;

        int fw = mc.fontRendererObj.getStringWidth(label);
        int fh = mc.fontRendererObj.FONT_HEIGHT;

        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, cy, cz);
        GlStateManager.rotate(-yaw, 0f, 1f, 0f);
        GlStateManager.rotate(pitch * flip, 1f, 0f, 0f);
        GlStateManager.scale(-scale, -scale, scale);
        GlStateManager.disableDepth();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        mc.fontRendererObj.drawString(
                label,
                -fw / 2f,
                -(float) fh / 2f,
                argb,
                true
        );

        GlStateManager.disableBlend();
        GlStateManager.enableDepth();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
        GlStateManager.resetColor();
    }

    
    private static int fadeColor(float t) {
        int r, g;
        if (t < 0.5f) { r = 255;                               g = Math.round(t / 0.5f * 255f); }
        else           { r = Math.round((1f-(t-0.5f)/0.5f)*255f); g = 255; }
        return (0xFF << 24) | (r << 16) | (g << 8);
    }
}
