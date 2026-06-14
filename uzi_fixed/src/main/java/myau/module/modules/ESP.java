// not rat bro XD
package myau.module.modules;

import myau.Myau;
import myau.enums.ChatColors;
import myau.event.EventTarget;
import myau.event.types.Priority;
import myau.events.Render2DEvent;
import myau.events.Render3DEvent;
import myau.events.ResizeEvent;
import myau.mixin.IAccessorEntityRenderer;
import myau.mixin.IAccessorRenderManager;
import myau.module.Module;
import myau.util.ColorUtil;
import myau.util.RenderUtil;
import myau.util.TeamUtil;
import myau.util.shader.GlowShader;
import myau.util.shader.OutlineShader;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ModeProperty;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.entity.player.EntityPlayer;

import javax.vecmath.Vector4d;
import java.awt.*;
import java.util.List;
import java.util.stream.Collectors;

public class ESP extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private final OutlineShader outlineRenderer = new OutlineShader();
    private final GlowShader glowShader = new GlowShader();
    private Framebuffer framebuffer = null;
    private boolean outline = true;
    private boolean glow = true;
    public final ModeProperty mode = new ModeProperty("mode", 2, new String[]{"NONE", "2D", "3D", "OUTLINE", "FAKECORNER", "FAKE2D", "HAT"});
    public final ModeProperty color = new ModeProperty("color", 1, new String[]{"TEAMS", "THEME"});
    public final ModeProperty healthBar = new ModeProperty("health-bar", 0, new String[]{"NONE", "2D", "RAVEN"});
    public final BooleanProperty players = new BooleanProperty("players", true);
    public final BooleanProperty friends = new BooleanProperty("friends", true);
    public final BooleanProperty enemies = new BooleanProperty("enemies", true);
    public final BooleanProperty self = new BooleanProperty("self", false);
    public final BooleanProperty bots = new BooleanProperty("bots", false);

    // ── Fade + hat properties (shown in Renders panel) ───────────────────────
    private static final String[] FADE2ND_NAMES = {
        "Gray","White","Red","Orange","Yellow","Green","Sky","Indigo","Purple"
    };
    public final myau.property.properties.BooleanProperty espFadeProp =
        new myau.property.properties.BooleanProperty("fade", false);
    public final myau.property.properties.FloatProperty espFadeSpeedProp =
        new myau.property.properties.FloatProperty("fade-spd", 1.8f, 0.1f, 10.0f,
            () -> espFadeProp.getValue());
    public final myau.property.properties.ModeProperty espFade2ndProp =
        new myau.property.properties.ModeProperty("fade-2nd", 0, FADE2ND_NAMES,
            () -> espFadeProp.getValue());
    public final myau.property.properties.FloatProperty hatSizeProp =
        new myau.property.properties.FloatProperty("hat-size", 1.0f, 0.1f, 3.0f,
            () -> mode.getValue() == 6);
    public final myau.property.properties.FloatProperty hatOpacityProp =
        new myau.property.properties.FloatProperty("hat-opacity", 0.85f, 0.05f, 1.0f,
            () -> mode.getValue() == 6);

    // Fade wave state
    private long lastFadeMs = -1;
    private float fadePhase = 0f;

    private boolean shouldRenderPlayer(EntityPlayer entityPlayer) {
        if (entityPlayer.deathTime > 0) {
            return false;
        } else if (mc.getRenderViewEntity().getDistanceToEntity(entityPlayer) > 512.0F) {
            return false;
        } else if (!entityPlayer.ignoreFrustumCheck && !RenderUtil.isInViewFrustum(entityPlayer.getEntityBoundingBox(), 0.1F)) {
            return false;
        } else if (entityPlayer != mc.thePlayer && entityPlayer != mc.getRenderViewEntity()) {
            if (TeamUtil.isBot(entityPlayer)) {
                return this.bots.getValue();
            } else if (TeamUtil.isFriend(entityPlayer)) {
                return this.friends.getValue();
            } else {
                return TeamUtil.isTarget(entityPlayer) ? this.enemies.getValue() : this.players.getValue();
            }
        } else {
            return this.self.getValue() && mc.gameSettings.thirdPersonView != 0;
        }
    }

    private Color getBaseESPColor(EntityPlayer entityPlayer) {
        if (TeamUtil.isFriend(entityPlayer)) {
            return Myau.friendManager.getColor();
        } else if (TeamUtil.isTarget(entityPlayer)) {
            return Myau.targetManager.getColor();
        } else {
            switch (this.color.getValue()) {
                case 0: // TEAMS
                    int teamColor = TeamUtil.isSameTeam(entityPlayer) ? ChatColors.BLUE.toAwtColor() : ChatColors.RED.toAwtColor();
                    return new Color(teamColor);
                case 1: // THEME
                default:
                    return new Color(com.snipinko.SnipinkoConfig.theme.argb(0xFF));
            }
        }
    }

    private Color getEntityColor(EntityPlayer entityPlayer) {
        Color base = getBaseESPColor(entityPlayer);
        if (!espFadeProp.getValue()) return base;
        // Fade: oscillate between base color and 2nd color (using in-module property)
        int secondArgb = com.snipinko.ArrayListOverlay.resolve2ndColor(espFade2ndProp.getValue());
        Color second = new Color(secondArgb, true);
        float t = (float)(0.5 + 0.5 * Math.sin(fadePhase));
        int r = (int)(second.getRed()   + (base.getRed()   - second.getRed())   * t);
        int g = (int)(second.getGreen() + (base.getGreen() - second.getGreen()) * t);
        int b = (int)(second.getBlue()  + (base.getBlue()  - second.getBlue())  * t);
        return new Color(r, g, b, base.getAlpha());
    }

    private void tickFade() {
        long now = System.currentTimeMillis();
        if (lastFadeMs >= 0) {
            float dt = (now - lastFadeMs) / 1000f;
            fadePhase += dt * espFadeSpeedProp.getValue() * 2f * (float)Math.PI;
            if (fadePhase > 100000f) fadePhase -= 100000f;
        }
        lastFadeMs = now;
    }

    public ESP() {
        super("ESP", false);
    }

    public boolean isOutlineEnabled() {
        return this.outline;
    }

    public boolean isGlowEnabled() {
        return this.glow;
    }

    @EventTarget
    public void onResize(ResizeEvent event) {
        if (this.framebuffer != null) {
            this.framebuffer.deleteFramebuffer();
        }
        this.framebuffer = new Framebuffer(mc.displayWidth, mc.displayHeight, false);
    }

    @EventTarget(Priority.HIGH)
    public void onRender(Render2DEvent event) {
        if (this.isEnabled() && (this.mode.getValue() == 1 || this.mode.getValue() == 3 || this.healthBar.getValue() == 1)) {
            tickFade();
            List<EntityPlayer> renderedEntities = TeamUtil.getLoadedEntitiesSorted().stream().filter(entity -> entity instanceof EntityPlayer && this.shouldRenderPlayer((EntityPlayer) entity)).map(EntityPlayer.class::cast).collect(Collectors.toList());
            if (!renderedEntities.isEmpty()) {
                if (this.mode.getValue() == 3) {
                    GlStateManager.pushMatrix();
                    GlStateManager.pushAttrib();
                    if (this.framebuffer == null) {
                        this.framebuffer = new Framebuffer(mc.displayWidth, mc.displayHeight, false);
                    }
                    this.framebuffer.bindFramebuffer(false);
                    ((IAccessorEntityRenderer) mc.entityRenderer).callSetupCameraTransform(event.getPartialTicks(), 0);
                    boolean shadow = mc.gameSettings.entityShadows;
                    mc.gameSettings.entityShadows = false;
                    this.outline = false;
                    this.glow = false;
                    this.glowShader.use();
                    for (EntityPlayer player : renderedEntities) {
                        Color entityColor = this.getEntityColor(player);
                        this.glowShader.W(entityColor);
                        boolean invisible = player.isInvisible();
                        player.setInvisible(false);
                        mc.getRenderManager().renderEntityStatic(player, event.getPartialTicks(), true);
                        player.setInvisible(invisible);
                    }
                    this.glowShader.stop();
                    this.glow = true;
                    this.outline = true;
                    mc.gameSettings.entityShadows = shadow;
                    mc.entityRenderer.disableLightmap();
                    mc.entityRenderer.setupOverlayRendering();
                    mc.getFramebuffer().bindFramebuffer(false);
                    this.outlineRenderer.use();
                    RenderUtil.drawFramebuffer(this.framebuffer);
                    this.outlineRenderer.stop();
                    this.framebuffer.framebufferClear();
                    mc.getFramebuffer().bindFramebuffer(false);
                    GlStateManager.popAttrib();
                    GlStateManager.popMatrix();
                }
                if (this.mode.getValue() == 1 || this.healthBar.getValue() == 1) {
                    RenderUtil.enableRenderState();
                    double scaleFactor = new ScaledResolution(mc).getScaleFactor();
                    double scale = scaleFactor / Math.pow(scaleFactor, 2.0);
                    GlStateManager.pushMatrix();
                    GlStateManager.scale(scale, scale, scale);
                    for (EntityPlayer player : renderedEntities) {
                        ((IAccessorEntityRenderer) mc.entityRenderer).callSetupCameraTransform(event.getPartialTicks(), 0);
                        Vector4d screenPosition = RenderUtil.projectToScreen(player, scaleFactor);
                        mc.entityRenderer.setupOverlayRendering();
                        if (screenPosition != null) {
                            float x = (float) screenPosition.x;
                            float y = (float) screenPosition.y;
                            float z = (float) screenPosition.z;
                            float w = (float) screenPosition.w;
                            if (this.mode.getValue() == 1) {
                                int color = this.getEntityColor(player).getRGB();
                                RenderUtil.drawOutlineRect(x, y, z, w, 3.0F, 0, (color & 16579836) >> 2 | color & 0xFF000000);
                                RenderUtil.drawOutlineRect(x, y, z, w, 1.5F, 0, color);
                            }
                            if (this.healthBar.getValue() == 1) {
                                float heal = player.getHealth() + player.getAbsorptionAmount();
                                float percent = Math.min(Math.max(heal / player.getMaxHealth(), 0.0F), 1.0F);
                                float box = (z - x) * 0.08F;
                                Color healthColor = ColorUtil.getHealthBlend(percent);
                                RenderUtil.drawLine(x - box, y, x - box, w, 3.0F, ColorUtil.darker(healthColor, 0.2F).getRGB());
                                RenderUtil.drawLine(x - box, w, x - box, w + (y - w) * percent, 1.5F, healthColor.getRGB());
                            }
                        }
                    }
                    GlStateManager.popMatrix();
                    RenderUtil.disableRenderState();
                }
            }
        }
    }

    @EventTarget
    public void onRender(Render3DEvent event) {
        if (!this.isEnabled()) return;
        boolean needsRU = this.mode.getValue() == 2 || this.mode.getValue() == 4
                       || this.mode.getValue() == 5 || this.healthBar.getValue() == 2;
        boolean needsHat = this.mode.getValue() == 6;
        if (!needsRU && !needsHat) return;

        tickFade();
        List<EntityPlayer> players = TeamUtil.getLoadedEntitiesSorted().stream()
                .filter(e -> e instanceof EntityPlayer && this.shouldRenderPlayer((EntityPlayer) e))
                .map(EntityPlayer.class::cast).collect(Collectors.toList());

        if (needsRU) {
            RenderUtil.enableRenderState();
            for (EntityPlayer player : players) {
                if (!player.ignoreFrustumCheck && !RenderUtil.isInViewFrustum(player.getEntityBoundingBox(), 0.1F)) continue;
                Color color = this.getEntityColor(player);
                if (this.mode.getValue() == 2) {
                    RenderUtil.drawEntityBoundingBox(player, color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha(), 1.5F, 0.1F);
                    GlStateManager.resetColor();
                }
                if (this.mode.getValue() == 4)
                    RenderUtil.drawCornerESP(player, color.getRed()/255f, color.getGreen()/255f, color.getBlue()/255f);
                if (this.mode.getValue() == 5)
                    RenderUtil.drawFake2DESP(player, color.getRed()/255f, color.getGreen()/255f, color.getBlue()/255f);
                if (this.healthBar.getValue() == 2) {
                    double x = RenderUtil.lerpDouble(player.posX, player.lastTickPosX, event.getPartialTicks())
                            - ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosX();
                    double y = RenderUtil.lerpDouble(player.posY, player.lastTickPosY, event.getPartialTicks())
                            - ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosY() - 0.1F;
                    double z = RenderUtil.lerpDouble(player.posZ, player.lastTickPosZ, event.getPartialTicks())
                            - ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosZ();
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(x, y, z);
                    GlStateManager.rotate(mc.getRenderManager().playerViewY * -1.0F, 0.0F, 1.0F, 0.0F);
                    float heal = player.getHealth() + player.getAbsorptionAmount();
                    float percent = Math.min(Math.max(heal / player.getMaxHealth(), 0.0F), 1.0F);
                    Color healthColor = ColorUtil.getHealthBlend(percent);
                    float height = player.height + 0.2F;
                    RenderUtil.drawRect3D(0.57250005F, -0.027500002F, 0.7275F, height + 0.027500002F, Color.black.getRGB());
                    RenderUtil.drawRect3D(0.6F, 0.0F, 0.70000005F, height, Color.darkGray.getRGB());
                    RenderUtil.drawRect3D(0.6F, 0.0F, 0.70000005F, height * percent, healthColor.getRGB());
                    GlStateManager.popMatrix();
                }
            }
            RenderUtil.disableRenderState();
        }

        if (needsHat) {
            for (EntityPlayer player : players) {
                if (!player.ignoreFrustumCheck && !RenderUtil.isInViewFrustum(player.getEntityBoundingBox(), 0.1F)) continue;
                Color color = this.getEntityColor(player);
                renderEspHat(player, color, event.getPartialTicks());
            }
        }
    }

    /** Mirrors TargetESP's renderHat() — pure GL11, no RenderUtil state */
    private void renderEspHat(EntityPlayer player, Color color, float partialTicks) {
        double ex  = lerp(player.posX, player.lastTickPosX, partialTicks)
                   - ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosX();
        double top = player.getEntityBoundingBox().maxY
                   - ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosY()
                   + (lerp(player.posY, player.lastTickPosY, partialTicks) - player.posY);
        double ez  = lerp(player.posZ, player.lastTickPosZ, partialTicks)
                   - ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosZ();

        float fr = color.getRed() / 255f, fg = color.getGreen() / 255f, fb = color.getBlue() / 255f;
        float hatSize  = hatSizeProp.getValue();
        float hatAlpha = hatOpacityProp.getValue();
        double hw = (player.width / 2.0 + 0.15) * hatSize;

        GL11.glPushMatrix();
        GL11.glTranslated(ex, top, ez);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);  // fix4: all faces visible from any angle
        GL11.glLineWidth(1.5f);

        drawChinaHat(hw, fr, fg, fb, hatAlpha, hatSize);

        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glPopMatrix();
    }

    /** Exact copy of TargetESP's drawChinaHat */
    private void drawChinaHat(double hw, float r, float g, float b, float hatAlphaIn, float hatSz) {
        float hatSize = hatSz;
        int segments = 24;
        double gap    = 0.04;
        double tip    = 0.22 * hatSize;
        double brimR  = hw * 2.0;
        double brimDrop = -0.08 * hatSize;
        double brimH  = 0.025 * hatSize;
        double innerR = hw * 0.85;

        GL11.glColor4f(r, g, b, hatAlphaIn * 0.72f);
        GL11.glBegin(GL11.GL_TRIANGLES);
        for (int i = 0; i < segments; i++) {
            double a1 = 2 * Math.PI * i       / segments;
            double a2 = 2 * Math.PI * (i + 1) / segments;
            GL11.glVertex3d(0, gap + tip, 0);
            GL11.glVertex3d(brimR * Math.cos(a1), gap + brimDrop, brimR * Math.sin(a1));
            GL11.glVertex3d(brimR * Math.cos(a2), gap + brimDrop, brimR * Math.sin(a2));
        }
        GL11.glEnd();

        GL11.glColor4f(r, g, b, hatAlphaIn * 0.65f);
        GL11.glBegin(GL11.GL_QUAD_STRIP);
        for (int i = 0; i <= segments; i++) {
            double ang = 2 * Math.PI * i / segments;
            double cx = Math.cos(ang), cz = Math.sin(ang);
            GL11.glVertex3d(innerR * cx, gap + brimDrop + brimH, innerR * cz);
            GL11.glVertex3d(brimR  * cx, gap + brimDrop,          brimR  * cz);
        }
        GL11.glEnd();

        GL11.glColor4f(r, g, b, 1.0f);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < segments; i++) {
            double ang = 2 * Math.PI * i / segments;
            GL11.glVertex3d(brimR * Math.cos(ang), gap + brimDrop, brimR * Math.sin(ang));
        }
        GL11.glEnd();
    }

    private double lerp(double a, double b, float t) { return b + (a - b) * t; }
}