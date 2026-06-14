// not rat bro XD
package com.snipinko;

import myau.event.EventManager;
import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.events.AttackEvent;
import myau.events.PacketEvent;
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.entity.projectile.EntityEgg;
import net.minecraft.entity.projectile.EntityArrow;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.awt.*;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class TargetHudOverlay {

    private static final DecimalFormat HP_FMT   = new DecimalFormat("0.0",    new DecimalFormatSymbols(Locale.US));
    private static final DecimalFormat DIFF_FMT = new DecimalFormat("+0.0;-0.0", new DecimalFormatSymbols(Locale.US));

    
    private static final String[] STYLES = { "uzi", "myau", "raven", "acrimony" };

    
    public static EntityLivingBase lastTarget   = null;
    public static long             lastAttackMs = 0L;
    private static final long      FADE_AFTER    = 2000L;
    private static final long      FADE_DURATION = 500L;

    
    private float oldHealth = 0f, newHealth = 0f;
    private long  animStart = 0L;
    private static final long ANIM_MS = 150L;

    // HUD entry/exit animation state
    private long  hudAppearMs  = -1L;
    private float hudAnimScale = 0f;
    private float hudAnimAlpha = 0f;
    private EntityLivingBase prevTarget = null;

    
    private boolean drag; private int dox, doy;

    
    private boolean prevRMB = false;

    
    private ResourceLocation cachedSkin; private String cachedSkinName;

    
    private static final float W = 130f, H = 27f;

    public static void register() {
        TargetHudOverlay instance = new TargetHudOverlay();
        MinecraftForge.EVENT_BUS.register(instance);
        
        EventManager.register(instance);
    }

    
    @EventTarget
    public void onAttack(AttackEvent event) {
        if (event.getTarget() instanceof EntityLivingBase) {
            notifyAttack((EntityLivingBase) event.getTarget());
        }
    }

    
    @EventTarget
    public void onPacket(PacketEvent event) {
        if (!SnipinkoConfig.targetHudEnabled) return;
        if (event.getType() == EventType.SEND && event.getPacket() instanceof C02PacketUseEntity) {
            C02PacketUseEntity pkt = (C02PacketUseEntity) event.getPacket();
            if (pkt.getAction() == C02PacketUseEntity.Action.ATTACK) {
                net.minecraft.entity.Entity ent = pkt.getEntityFromWorld(Minecraft.getMinecraft().theWorld);
                if (ent instanceof EntityLivingBase) {
                    notifyAttack((EntityLivingBase) ent);
                }
            }
        }
    }

    
    public static void notifyAttack(EntityLivingBase target) {
        lastTarget   = target;
        lastAttackMs = System.currentTimeMillis();
    }

    
    public static void updateTarget(EntityLivingBase target) {
        
        if (target != lastTarget) {
            lastTarget   = target;
            lastAttackMs = System.currentTimeMillis();
        } else {
            lastTarget = target; 
        }
    }

    
    public static void clearTarget() {
        lastTarget   = null;
        lastAttackMs = 0L;
    }

    
    
    

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (!SnipinkoConfig.targetHudEnabled) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return;
        if (mc.currentScreen instanceof GuiSnipinko) return;

        boolean chatOpen = mc.currentScreen instanceof net.minecraft.client.gui.GuiChat;
        ScaledResolution sr = new ScaledResolution(mc);

        
        EntityLivingBase target;
        float alpha = 1f;
        if (chatOpen) {
            
            
            
            target = lastTarget;
        } else {
            long sinceAttack = System.currentTimeMillis() - lastAttackMs;
            if (lastTarget == null || lastTarget.isDead || lastTarget.getHealth() <= 0f) {
                oldHealth = 0f; newHealth = 0f; return;
            }
            if (sinceAttack > FADE_AFTER + FADE_DURATION) {
                oldHealth = 0f; newHealth = 0f; return;
            }
            target = lastTarget;
            if (sinceAttack > FADE_AFTER)
                alpha = 1f - (float)(sinceAttack - FADE_AFTER) / FADE_DURATION;
        }
        if (target == null) { oldHealth = 0f; newHealth = 0f; return; }

        
        float myHealth  = (mc.thePlayer.getHealth() + mc.thePlayer.getAbsorptionAmount()) / 2.0f;
        float abs       = target.getAbsorptionAmount() / 2.0f;
        float heal      = target.getHealth() / 2.0f + abs;
        float maxHealth = Math.max(1f, target.getMaxHealth() / 2.0f);

        if (oldHealth == 0f && newHealth == 0f) { oldHealth = heal; newHealth = heal; }
        if (newHealth != heal) { oldHealth = newHealth; newHealth = heal; animStart = System.currentTimeMillis(); }
        float elapsed     = (float) Math.min(System.currentTimeMillis() - animStart, ANIM_MS);
        float dispHealth  = lerpFloat(newHealth, oldHealth, elapsed / ANIM_MS);
        float healthRatio = Math.min(Math.max(dispHealth / maxHealth, 0f), 1f);

        
        int sf = sr.getScaleFactor();
        int mx = Mouse.getX() / sf;
        int my = sr.getScaledHeight() - Mouse.getY() / sf - 1;
        float posX = SnipinkoConfig.targetHudX;
        float posY = SnipinkoConfig.targetHudY;

        if (chatOpen) {
            boolean overHud = mx >= posX && mx <= posX + W && my >= posY && my <= posY + H;

            
            if (Mouse.isButtonDown(0)) {
                if (!drag && overHud) {
                    drag = true; dox = (int)(mx - posX); doy = (int)(my - posY);
                } else if (drag) {
                    SnipinkoConfig.targetHudX = Math.max(0, Math.min(sr.getScaledWidth() - (int)W, mx - dox));
                    SnipinkoConfig.targetHudY = Math.max(0, Math.min(sr.getScaledHeight() - (int)H, my - doy));
                    posX = SnipinkoConfig.targetHudX;
                    posY = SnipinkoConfig.targetHudY;
                }
            } else {
                if (drag) SnipinkoConfig.save();
                drag = false;
            }

            
            boolean rmb = Mouse.isButtonDown(1);
            if (rmb && !prevRMB && overHud) {
                cycleStyle();
                SnipinkoConfig.save();
                
                mc.thePlayer.addChatMessage(new net.minecraft.util.ChatComponentText(
                    SnipinkoConfig.theme.prefix("HUD") +
                    net.minecraft.util.EnumChatFormatting.GRAY + " Style: " +
                    net.minecraft.util.EnumChatFormatting.WHITE + SnipinkoConfig.targetHudStyle));
            }
            prevRMB = rmb;
        } else {
            drag = false; prevRMB = false;
        }

        ResourceLocation skin = getSkin(mc, target);
        String style = SnipinkoConfig.targetHudStyle;
        float scale = Math.max(0.5f, Math.min(2.0f, SnipinkoConfig.targetHudScale));

        // ── Entry/exit animation ──────────────────────────────────────────────
        boolean targetChanged = (target != prevTarget);
        if (targetChanged) {
            prevTarget    = target;
            hudAppearMs   = System.currentTimeMillis();
            hudAnimScale  = 0f;
            hudAnimAlpha  = 0f;
        }
        float animAlpha = alpha;  // start with fade-out alpha
        float animScaleX = 1f, animScaleY = 1f;
        if (hudAppearMs >= 0) {
            float inDuration = Math.max(0.05f, SnipinkoConfig.targetHudAnimDelay);
            float elapsedSec = (System.currentTimeMillis() - hudAppearMs) / 1000f;
            float t = Math.min(1f, elapsedSec / inDuration);
            String animIn = SnipinkoConfig.targetHudAnimIn;
            if ("fade".equals(animIn)) {
                animAlpha = Math.min(alpha, t);
            } else if ("pop".equals(animIn)) {
                float s = easeOutBack(t);
                animScaleX = s; animScaleY = s;
                animAlpha  = Math.min(alpha, t);
            }
            // "none" → no modification
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate(posX + W * scale * 0.5f, posY + H * scale * 0.5f, 0);
        GlStateManager.scale(scale * animScaleX, scale * animScaleY, 1f);
        GlStateManager.translate(-(W * 0.5f), -(H * 0.5f), 0);

        if ("raven".equals(style)) {
            drawRaven(mc, target, skin, heal, myHealth, healthRatio, abs, 0, 0, animAlpha);
        } else if ("uzi".equals(style)) {
            drawUzi(mc, target, skin, heal, myHealth, healthRatio, abs, 0, 0, animAlpha);
        } else if ("acrimony".equals(style)) {
            drawAcrimony(mc, target, skin, heal, myHealth, healthRatio, abs, 0, 0, animAlpha);
        } else {
            drawMyau(mc, target, skin, heal, myHealth, healthRatio, abs, 0, 0, animAlpha);
        }

        GlStateManager.popMatrix();
        
        
        
        GlStateManager.resetColor();
    }

    private void cycleStyle() {
        String cur = SnipinkoConfig.targetHudStyle;
        for (int i = 0; i < STYLES.length; i++) {
            if (STYLES[i].equals(cur)) {
                SnipinkoConfig.targetHudStyle = STYLES[(i + 1) % STYLES.length];
                return;
            }
        }
        SnipinkoConfig.targetHudStyle = STYLES[0];
    }

    
    
    
    
    

    // ── ACRIMONY style ───────────────────────────────────────────────────────
    // Dark rounded panel · rounded head · theme-color gradient health bar
    // Name (bold) · "Target HP: x.x" · "Distance: x.xx m"
    private void drawAcrimony(Minecraft mc, EntityLivingBase target, ResourceLocation skin,
                              float heal, float myHealth, float healthRatio, float abs,
                              float posX, float posY, float alpha) {

        int iAlpha = (int)(alpha * 255f);

        // Panel dims  (matches Acrimony source: width=140, height=42)
        final float PW = 140f, PH = 42f;
        final float headSize = 34f;   // head rendered at 34×34
        final float headPad  = 4f;    // gap from panel edge
        final float textX    = headPad + headSize + 4f; // text starts after head

        int theme     = SnipinkoConfig.theme.argb(0xFF);
        int themeShift = shiftHue(theme, 30);

        // ── Background ───────────────────────────────────────────────────────
        int bgColor = applyAlpha(0xFF000000, iAlpha); // solid black-ish like Acrimony
        myau.util.RoundedUtils.drawRoundedRect(posX, posY, PW, PH, 3f, bgColor);

        // ── Head (clipped to rounded square via scissor-free approach) ────────
        if (skin != null) {
            // Clip head to rounded square using a simple quad clip rectangle
            // We use the GL scissor trick scaled for the HUD scale
            net.minecraft.client.gui.ScaledResolution sr2 =
                new net.minecraft.client.gui.ScaledResolution(mc);
            int sf = sr2.getScaleFactor();

            // Head bg (rounded square backdrop behind the skin)
            myau.util.RoundedUtils.drawRoundedRect(
                posX + headPad, posY + headPad,
                headSize, headSize, 2f,
                applyAlpha(0xFF222222, iAlpha));

            // Scissor-clip the head texture to the rounded area
            // Convert GUI coords → framebuffer coords
            float hx = posX + headPad, hy = posY + headPad;
            int scX  = Math.round(hx * sf);
            int scY  = Math.round((sr2.getScaledHeight() - hy - headSize) * sf);
            int scW  = Math.round(headSize * sf);
            int scH  = Math.round(headSize * sf);

            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(scX, scY, scW, scH);

            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GlStateManager.color(1f, 1f, 1f, alpha);
            mc.getTextureManager().bindTexture(skin);
            // Base layer (8,8 → 16,16 region, face)
            net.minecraft.client.gui.Gui.drawScaledCustomSizeModalRect(
                (int)(posX + headPad), (int)(posY + headPad),
                8f, 8f, 8, 8,
                (int)headSize, (int)headSize, 64f, 64f);
            // Overlay layer (40,8 → 48,16 region, hat)
            net.minecraft.client.gui.Gui.drawScaledCustomSizeModalRect(
                (int)(posX + headPad), (int)(posY + headPad),
                40f, 8f, 8, 8,
                (int)headSize, (int)headSize, 64f, 64f);
            GlStateManager.color(1f, 1f, 1f, 1f);

            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        } else {
            // No skin — draw a placeholder rounded square
            myau.util.RoundedUtils.drawRoundedRect(
                posX + headPad, posY + headPad,
                headSize, headSize, 2f,
                applyAlpha(0xFF333333, iAlpha));
        }

        // ── Health bar (thin bar below everything, full width minus padding) ──
        final float barH  = 3f;
        final float barX1 = posX + headPad + headSize + 4f;
        final float barX2 = posX + PW - headPad;
        final float barY  = posY + PH - headPad - barH;
        final float barW  = barX2 - barX1;

        // Track
        enableRect();
        drawRect2(barX1, barY, barX2, barY + barH,
            applyAlpha(0xFF1a1a1a, iAlpha));

        // Gradient fill — left=theme, right=shifted theme
        float fillX2 = barX1 + healthRatio * barW;
        if (fillX2 > barX1 + 0.5f) {
            int cL = applyAlpha(theme, iAlpha);
            int cR = applyAlpha(themeShift, iAlpha);
            drawGradientH(barX1, barY, fillX2, barY + barH, cL, cR);
        }
        disableRect();

        // ── Text ─────────────────────────────────────────────────────────────

        // Distance calculation
        double dx = mc.thePlayer.posX - target.posX;
        double dy = mc.thePlayer.posY - target.posY;
        double dz = mc.thePlayer.posZ - target.posZ;
        double dist = Math.sqrt(dx*dx + dy*dy + dz*dz);

        float rawHp = (float)Math.round(target.getHealth() * 10f) / 10f;
        String nameStr  = target.getName();
        String hpStr    = "Target HP : " + HP_FMT.format(rawHp);
        String distStr  = "Distance : " + String.format("%.2f", dist) + " m";

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.enableTexture2D();

        int white = applyAlpha(0xFFFFFFFF, iAlpha);
        int gray  = applyAlpha(0xFFAAAAAA, iAlpha);

        // Name — bold via double-draw offset trick
        drawHudString(mc, nameStr, posX + textX + 1, posY + headPad + 1,    applyAlpha(0xFF000000, iAlpha >> 1), false);
        drawHudString(mc, nameStr, posX + textX,     posY + headPad,        white, false);
        // HP
        drawHudString(mc, hpStr,   posX + textX,     posY + headPad + 10f,  gray, false);
        // Distance
        drawHudString(mc, distStr, posX + textX,     posY + headPad + 19f,  gray, false);

        GlStateManager.resetColor();
    }

    /** Draw a horizontal gradient rect (no texture) */
    private static void drawGradientH(float x1, float y1, float x2, float y2, int colorLeft, int colorRight) {
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glBegin(GL11.GL_QUADS);
        glColorARGB(colorLeft);
        GL11.glVertex2f(x1, y1);
        GL11.glVertex2f(x1, y2);
        glColorARGB(colorRight);
        GL11.glVertex2f(x2, y2);
        GL11.glVertex2f(x2, y1);
        GL11.glEnd();
        GL11.glShadeModel(GL11.GL_FLAT);
    }

    private void drawRaven(Minecraft mc, EntityLivingBase target, ResourceLocation skin,
                           float heal, float myHealth, float healthRatio, float abs,
                           float posX, float posY, float alpha) {

        int iAlpha = (int)(alpha * 255f);
        int themeColor = SnipinkoConfig.theme.argb(0xFF);

        
        int gradLeft  = applyAlpha(themeColor, iAlpha);
        
        int gradRight = applyAlpha(shiftHue(themeColor, 30), iAlpha);

        
        double healthRatio01 = target.getHealth() / target.getMaxHealth();
        String healthColor = (healthRatio01 < 0.3) ? "\u00a7c" : (healthRatio01 < 0.5) ? "\u00a76" : (healthRatio01 < 0.7) ? "\u00a7e" : "\u00a7a";
        float completeHealth = target.getHealth() + target.getAbsorptionAmount();
        String hpStr = healthColor + HP_FMT.format(completeHealth / 2f);

        
        boolean winning = completeHealth <= (mc.thePlayer.getHealth() + mc.thePlayer.getAbsorptionAmount());
        String wlStr = winning ? " \u00a7aW" : " \u00a7cL";

        String playerInfo = target.getDisplayName().getFormattedText() + " " + hpStr;
        if (SnipinkoConfig.targetHudStyle.equals("raven")) {
            playerInfo += wlStr;
        }

        
        final int padding = 8;
        final int MAX_STR_WIDTH = 150; // cap panel width; font scales down if text is wider
        float rawStrWidth = hudStringWidthF(mc, playerInfo) + padding;
        float ravenFontScale = (rawStrWidth > MAX_STR_WIDTH)
                ? Math.max(0.4f, (MAX_STR_WIDTH - padding) / (rawStrWidth - padding))
                : 1.0f;
        final int strWidth = (int) Math.min(rawStrWidth, MAX_STR_WIDTH);
        final int x = (int)(posX);
        final int y = (int)(posY);
        final int n6 = x - padding / 2;
        final int n7 = y - padding / 2;
        final int n8 = x + strWidth;
        final int n9 = y + (mc.fontRendererObj.FONT_HEIGHT + 5) - 6 + padding;
        
        final int barX1 = n6 + 6;
        final int barX2 = n8 - 6;
        final int barY  = n9;

        
        final int panelBottom = barY + 5 + 4; 

        
        int darkBg   = applyAlpha(Color.black.getRGB(), (iAlpha * 210) / 255);
        int darkOut  = applyAlpha(Color.black.getRGB(), (iAlpha * 110) / 255);

        ravenDrawRoundedGradientOutlinedRectangle(
            n6, n7, n8, panelBottom,
            10.0f,
            darkOut,
            applyAlpha(gradLeft & 0xFFFFFF | 0xFF000000, iAlpha),
            applyAlpha(gradRight & 0xFFFFFF | 0xFF000000, iAlpha)
        );

        
        ravenDrawRoundedRectangle(barX1, barY, barX2, barY + 5, 4.0f,
            applyAlpha(Color.black.getRGB(), (iAlpha * 110) / 255));

        
        float healthFill = barX1 + healthRatio * (barX2 - barX1);
        if (healthFill > barX1 + 0.5f) {
            ravenDrawRoundedGradientRect(
                barX1, barY, healthFill, barY + 5, 4.0f,
                applyAlpha(gradLeft & 0xFFFFFF | 0xFF000000, iAlpha),
                applyAlpha(gradLeft & 0xFFFFFF | 0xFF000000, iAlpha),
                applyAlpha(gradRight & 0xFFFFFF | 0xFF000000, iAlpha),
                applyAlpha(gradRight & 0xFFFFFF | 0xFF000000, iAlpha)
            );
        }

        
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.enableTexture2D();
        int textColor = (new Color(220, 220, 220, 255).getRGB() & 0xFFFFFF) | (clampAlpha(iAlpha + 15) << 24);
        drawHudStringScaled(mc, playerInfo, (float)x, (float)y, textColor, true, ravenFontScale);
        GlStateManager.resetColor();

        
        
        
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1f, 1f, 1f, 1f);
        
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.resetColor();
    }

    
    
    

    private void drawMyau(Minecraft mc, EntityLivingBase target, ResourceLocation skin,
                          float heal, float myHealth, float healthRatio, float abs,
                          float posX, float posY, float alpha) {

        int iAlpha = (int)(alpha * 255f);
        int bgColor      = applyAlpha(0x3F000000, iAlpha);
        int outlineColor = applyAlpha(SnipinkoConfig.theme.argb(0xFF), iAlpha);
        int hbColor      = applyAlpha(getHealthBlend(healthRatio), iAlpha);

        String statusText = heal == myHealth ? "D" : (heal < myHealth ? "W" : "L");
        float deltaRatio  = Math.min(Math.max((myHealth - heal + 1f) / 2f, 0f), 1f);
        int statusColor   = applyAlpha(getHealthBlend(deltaRatio), iAlpha);
        int diffColor     = applyAlpha(darker(getHealthBlend(deltaRatio), 0.8f), iAlpha);

        String nameText   = target.getName();
        String healthText = HP_FMT.format(heal) + (abs > 0f ? "\u00a76" : "\u00a7c") + "\u2764\u00a7r";
        String diffText   = heal == myHealth ? "0.0" : DIFF_FMT.format(myHealth - heal);

        int nW = hudStringWidth(mc, nameText), hW = hudStringWidth(mc, healthText);
        int sW = hudStringWidth(mc, statusText), dW = hudStringWidth(mc, diffText);

        float headOff = skin != null ? 25f : 0f;
        // Max overlay width — text scales down instead of expanding the box
        final float MAX_TW = 160f;
        float twUncapped = Math.max(headOff + 70f, Math.max(
            headOff + 2f + nW + 2f + sW + 2f,
            headOff + 2f + hW + 2f + dW + 2f));
        float tw = Math.min(twUncapped, MAX_TW);

        // Compute font scale so text fits inside the capped width
        float availText = tw - headOff - 4f;
        float rowLeft  = (float)(nW + 2 + sW);   // name + status on row 1
        float rowRight = (float)(hW + 2 + dW);   // hp + diff on row 2
        float worstRow = Math.max(rowLeft, rowRight);
        float myauFontScale = (worstRow > 0f) ? Math.max(0.4f, Math.min(1.0f, availText / worstRow)) : 1.0f;

        // Recalculate label positions using scaled widths
        float snW = nW  * myauFontScale, shW = hW  * myauFontScale;
        float ssW = sW  * myauFontScale, sdW = dW  * myauFontScale;

        GlStateManager.pushMatrix();
        GlStateManager.translate(posX, posY, -450f);
        enableRect();
        drawRect2(0, 0, tw, H, bgColor);
        setColor(outlineColor);
        GL11.glLineWidth(1.5f);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glVertex2f(0,0); GL11.glVertex2f(0,H);
        GL11.glVertex2f(tw,H); GL11.glVertex2f(tw,0);
        GL11.glVertex2f(0,0); GL11.glVertex2f(tw,0);
        GL11.glVertex2f(0,H); GL11.glVertex2f(tw,H);
        GL11.glEnd();
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        GL11.glLineWidth(2f);
        GlStateManager.resetColor();
        drawRect2(headOff+2, 22, tw-2, 25, darker(hbColor, 0.2f));
        drawRect2(headOff+2, 22, headOff+2+healthRatio*(tw-2-headOff-2), 25, hbColor);
        disableRect();

        GlStateManager.disableDepth(); GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        drawHudStringScaled(mc, nameText,   headOff+2,        2,  applyAlpha(0xFFFFFFFF, iAlpha), true,  myauFontScale);
        drawHudStringScaled(mc, healthText, headOff+2,        12, applyAlpha(0xFFFFFFFF, iAlpha), true,  myauFontScale);
        drawHudStringScaled(mc, statusText, tw - 2 - ssW,     2,  statusColor,                    true,  myauFontScale);
        drawHudStringScaled(mc, diffText,   tw - 2 - sdW,     12, diffColor,                      true,  myauFontScale);
        if (skin != null) {
            GlStateManager.color(1,1,1,alpha);
            mc.getTextureManager().bindTexture(skin);
            Gui.drawScaledCustomSizeModalRect(2,2,8f,8f,8,8,23,23,64f,64f);
            Gui.drawScaledCustomSizeModalRect(2,2,40f,8f,8,8,23,23,64f,64f);
            GlStateManager.color(1,1,1,1);
        }
        GlStateManager.disableBlend(); GlStateManager.enableDepth();
        GlStateManager.popMatrix();
    }

    
    
    

    // ── UZI style (neko-inspired clean HUD) ─────────────────────────────────
    private void drawUzi(Minecraft mc, EntityLivingBase target, ResourceLocation skin,
                         float heal, float myHealth, float healthRatio, float abs,
                         float posX, float posY, float alpha) {

        int iAlpha = (int)(alpha * 255f);
        int themeRgb  = SnipinkoConfig.theme.argb(0xFF);
        int bgColor   = applyAlpha(0x22000000, iAlpha);
        int outlineCol= applyAlpha(themeRgb, iAlpha);
        int hbColor   = applyAlpha(getHealthBlend(healthRatio), iAlpha);

        // W/L/D indicator
        boolean winning = heal < myHealth;
        boolean draw    = (heal == myHealth);
        String  statusStr = draw ? "D" : (winning ? "W" : "L");
        float   deltaRatio = Math.min(Math.max((myHealth - heal + 1f) / 2f, 0f), 1f);
        int statusColor = applyAlpha(getHealthBlend(deltaRatio), iAlpha);
        int diffColor   = applyAlpha(darker(getHealthBlend(deltaRatio), 0.8f), iAlpha);

        String nameText   = target.getName();
        String healthText = HP_FMT.format(heal) + (abs > 0f ? "\u00a76" : "\u00a7c") + "\u2764\u00a7r";
        String diffText   = draw ? "0.0" : DIFF_FMT.format(myHealth - heal);

        int nW = hudStringWidth(mc, nameText), hW = hudStringWidth(mc, healthText);
        int sW = hudStringWidth(mc, statusStr), dW = hudStringWidth(mc, diffText);

        float headOff = (skin != null) ? 25f : 0f;
        // Cap overlay width — font scales down instead of the box expanding
        final float MAX_TW_UZI = 160f;
        float twUncappedUzi = Math.max(headOff + 70f, Math.max(
            headOff + 2f + nW + 2f + sW + 2f,
            headOff + 2f + hW + 2f + dW + 2f));
        float tw = Math.min(twUncappedUzi, MAX_TW_UZI);
        float th = H;

        // Compute the font scale needed so both text rows fit
        float availUzi = tw - headOff - 4f;
        float worstUzi = Math.max((float)(nW + 2 + sW), (float)(hW + 2 + dW));
        float uziFontScale = (worstUzi > 0f) ? Math.max(0.4f, Math.min(1.0f, availUzi / worstUzi)) : 1.0f;

        // Scaled label widths for right-alignment
        float ssWU = sW * uziFontScale, sdWU = dW * uziFontScale;

        enableRect();
        // Background
        drawRect2(0, 0, tw, th, bgColor);
        // Theme accent bar on left
        drawRect2(0, 0, 2, th, outlineCol);
        // Health bar track
        drawRect2(headOff + 2, th - 5, tw - 2, th - 2, applyAlpha(0xFF1a1a1a, iAlpha));
        // Health bar fill
        drawRect2(headOff + 2, th - 5,
                  headOff + 2 + healthRatio * (tw - 2 - headOff - 2), th - 2, hbColor);
        // Thin top outline
        drawRect2(0, 0, tw, 1, applyAlpha(themeRgb & 0x00FFFFFF | 0x44000000, iAlpha));
        disableRect();

        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        drawHudStringScaled(mc, nameText,   headOff + 2,       2,  applyAlpha(0xFFFFFFFF, iAlpha), true,  uziFontScale);
        drawHudStringScaled(mc, statusStr,  tw - 2 - ssWU,     2,  statusColor,                    true,  uziFontScale);
        drawHudStringScaled(mc, healthText, headOff + 2,       12, applyAlpha(0xFFFFFFFF, iAlpha), true,  uziFontScale);
        drawHudStringScaled(mc, diffText,   tw - 2 - sdWU,     12, diffColor,                      true,  uziFontScale);

        if (skin != null) {
            GlStateManager.color(1f, 1f, 1f, alpha);
            mc.getTextureManager().bindTexture(skin);
            Gui.drawScaledCustomSizeModalRect(2, 2, 8f, 8f, 8, 8, 23, 23, 64f, 64f);
            Gui.drawScaledCustomSizeModalRect(2, 2, 40f, 8f, 8, 8, 23, 23, 64f, 64f);
            GlStateManager.color(1f, 1f, 1f, 1f);
        }
        GlStateManager.disableBlend();
        GlStateManager.enableDepth();
    }

    // ── easeOutBack for pop animation ──────────────────────────────────────
    private static float easeOutBack(float t) {
        float c1 = 1.70158f, c3 = c1 + 1f;
        return 1f + c3 * (float)Math.pow(t - 1, 3) + c1 * (float)Math.pow(t - 1, 2);
    }

    // ── Raven helper methods ────────────────────────────────────────────────
    private static void ravenDrawRoundedGradientOutlinedRectangle(
            float x, float y, float x2, float y2,
            float radius, int bgColor, int outlineLeft, int outlineRight) {
        ravenDrawRoundedRectangle(x, y, x2, y2, radius, bgColor);
        float fx = x * 2f, fy = y * 2f, fx2 = x2 * 2f, fy2 = y2 * 2f;
        GL11.glPushAttrib(1);
        GL11.glScaled(0.5, 0.5, 0.5);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glPushMatrix();
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glLineWidth(2.0f);
        GL11.glBegin(GL11.GL_LINE_LOOP);
        glColorARGB(outlineLeft);
        for (int i = 0; i <= 90; i += 3) { double a = i * 0.017453292f; GL11.glVertex2d((fx + radius) + Math.sin(a) * radius * -1.0, (fy + radius) + Math.cos(a) * radius * -1.0); }
        for (int i = 90; i <= 180; i += 3) { double a = i * 0.017453292f; GL11.glVertex2d((fx + radius) + Math.sin(a) * radius * -1.0, (fy2 - radius) + Math.cos(a) * radius * -1.0); }
        glColorARGB(outlineRight);
        for (int i = 0; i <= 90; i += 3) { double a = i * 0.017453292f; GL11.glVertex2d((fx2 - radius) + Math.sin(a) * radius, (fy2 - radius) + Math.cos(a) * radius); }
        for (int i = 90; i <= 180; i += 3) { double a = i * 0.017453292f; GL11.glVertex2d((fx2 - radius) + Math.sin(a) * radius, (fy + radius) + Math.cos(a) * radius); }
        GL11.glEnd();
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glPopMatrix();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        GL11.glScaled(2.0, 2.0, 2.0);
        GL11.glPopAttrib();
        GL11.glLineWidth(1.0f);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void ravenDrawRoundedRectangle(float x, float y, float x2, float y2, float radius, int color) {
        float width = x2 - x;
        if (width < 3) radius = Math.min(radius, width / 2.0f);
        radius = Math.min(radius, 4.0f);
        float fx = x * 2f, fy = y * 2f, fx2 = x2 * 2f, fy2 = y2 * 2f;
        GL11.glPushAttrib(0);
        GL11.glScaled(0.5, 0.5, 0.5);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glBegin(GL11.GL_POLYGON);
        glColorARGB(color);
        for (int i = 0; i <= 90; i += 3) { double a = i * 0.017453292f; GL11.glVertex2d((fx + radius) + Math.sin(a) * radius * -1.0, (fy + radius) + Math.cos(a) * radius * -1.0); }
        for (int i = 90; i <= 180; i += 3) { double a = i * 0.017453292f; GL11.glVertex2d((fx + radius) + Math.sin(a) * radius * -1.0, (fy2 - radius) + Math.cos(a) * radius * -1.0); }
        if (fx2 - fx >= 4.5) {
            for (int i = 0; i <= 90; i++) { double a = i * 0.017453292f; GL11.glVertex2d((fx2 - radius) + Math.sin(a) * radius, (fy2 - radius) + Math.cos(a) * radius); }
            for (int i = 90; i <= 180; i++) { double a = i * 0.017453292f; GL11.glVertex2d((fx2 - radius) + Math.sin(a) * radius, (fy + radius) + Math.cos(a) * radius); }
        }
        GL11.glEnd();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        GL11.glScaled(2.0, 2.0, 2.0);
        GL11.glPopAttrib();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void ravenDrawRoundedGradientRect(
            float x, float y, float x2, float y2, float radius,
            int n6, int n7, int n8, int n9) {
        if (x2 <= x) return;
        float width = x2 - x;
        if (width < 3) radius = Math.min(radius, width / 2.0f);
        radius = Math.min(radius, 4.0f);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glPushAttrib(0);
        GL11.glScaled(0.5, 0.5, 0.5);
        x *= 2f; y *= 2f; x2 *= 2f; y2 *= 2f;
        GL11.glBegin(GL11.GL_POLYGON);
        glColorARGB(n6);
        for (int i = 0; i <= 90; i += 3) { double a = i * 0.017453292f; GL11.glVertex2d((x + radius) + Math.sin(a) * radius * -1.0, (y + radius) + Math.cos(a) * radius * -1.0); }
        glColorARGB(n7);
        for (int i = 90; i <= 180; i += 3) { double a = i * 0.017453292f; GL11.glVertex2d((x + radius) + Math.sin(a) * radius * -1.0, (y2 - radius) + Math.cos(a) * radius * -1.0); }
        if (x2 - x >= 4.5) {
            glColorARGB(n8);
            for (int i = 0; i <= 90; i += 3) { double a = i * 0.017453292f; GL11.glVertex2d((x2 - radius) + Math.sin(a) * radius, (y2 - radius) + Math.cos(a) * radius); }
            glColorARGB(n9);
            for (int i = 90; i <= 180; i += 3) { double a = i * 0.017453292f; GL11.glVertex2d((x2 - radius) + Math.sin(a) * radius, (y + radius) + Math.cos(a) * radius); }
        }
        GL11.glEnd();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glScaled(2.0, 2.0, 2.0);
        GL11.glPopAttrib();
    }

    private EntityLivingBase findNearest(Minecraft mc) {
        EntityLivingBase best = null; double bd = 16.0;
        for (Object obj : mc.theWorld.loadedEntityList) {
            if (!(obj instanceof EntityPlayer)) continue;
            EntityLivingBase e = (EntityLivingBase) obj;
            if (e == mc.thePlayer || e.isDead || e.getHealth() <= 0f) continue;
            double d = mc.thePlayer.getDistanceToEntity(e);
            if (d < bd) { bd = d; best = e; }
        }
        return best;
    }

    private ResourceLocation getSkin(Minecraft mc, EntityLivingBase target) {
        if (!(target instanceof EntityPlayer)) return null;
        String name = target.getName();
        if (name != null && name.equals(cachedSkinName) && cachedSkin != null) return cachedSkin;
        try {
            NetworkPlayerInfo info = mc.getNetHandler() == null ? null : mc.getNetHandler().getPlayerInfo(name);
            if (info != null && info.getLocationSkin() != null) {
                cachedSkin = info.getLocationSkin(); cachedSkinName = name;
                return cachedSkin;
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static int getHealthBlend(float ratio) {
        return Color.HSBtoRGB(ratio * 0.33f, 1f, 1f) | 0xFF000000;
    }

    private static int shiftHue(int argb, float degrees) {
        float[] hsb = Color.RGBtoHSB((argb>>16)&0xFF, (argb>>8)&0xFF, argb&0xFF, null);
        hsb[0] = (hsb[0] + degrees / 360f) % 1f;
        return (argb & 0xFF000000) | (Color.HSBtoRGB(hsb[0], Math.min(1f, hsb[1]*1.1f), hsb[2]) & 0x00FFFFFF);
    }

    private static int darker(int argb, float f) {
        int a = (argb >> 24) & 0xFF;
        return (a << 24)
            | (Math.min(255,(int)(((argb>>16)&0xFF)*f)) << 16)
            | (Math.min(255,(int)(((argb>> 8)&0xFF)*f)) <<  8)
            |  Math.min(255,(int)(( argb     &0xFF)*f));
    }

    private static int applyAlpha(int argb, int iAlpha) {
        int origA = (argb >> 24) & 0xFF;
        int newA  = (origA * iAlpha) / 255;
        return (argb & 0x00FFFFFF) | (newA << 24);
    }

    /** Draw text using whichever font the user has selected in TargetHUD settings (scale=1.0). */
    private static void drawHudString(Minecraft mc, String text, float x, float y, int color, boolean shadow) {
        drawHudStringScaled(mc, text, x, y, color, shadow, 1.0f);
    }

    /**
     * Draw text with an explicit font scale so text can be shrunk to fit the overlay.
     * For scale < 1.0 the text is rendered smaller using GL matrix or the font renderer's
     * built-in scale parameter.
     */
    private static void drawHudStringScaled(Minecraft mc, String text, float x, float y,
                                            int color, boolean shadow, float fontScale) {
        if ("sans".equals(com.snipinko.SnipinkoConfig.targetHudFont) && SansBoldFontRenderer.INSTANCE.isReady()) {
            // Apply normalization so sans renders at MC-font scale inside the HUD
            SansBoldFontRenderer.INSTANCE.drawString(text, x, y, color, fontScale * hudNormScale());
        } else {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, 0f);
            GlStateManager.scale(fontScale, fontScale, 1f);
            if (shadow) mc.fontRendererObj.drawStringWithShadow(text, 0, 0, color);
            else        mc.fontRendererObj.drawString(text, 0, 0, color, false);
            GlStateManager.popMatrix();
        }
    }

    /** Normalization scale so sans font renders at the same visual size as MC font in the HUD. */
    private static float hudNormScale() {
        if ("sans".equals(com.snipinko.SnipinkoConfig.targetHudFont) && SansBoldFontRenderer.INSTANCE.isReady()) {
            float sansH = SansBoldFontRenderer.INSTANCE.getLineHeight();
            if (sansH > 0) return 8f / sansH; // shrink to match MC font height (8px)
        }
        return 1.0f;
    }

    /** Get string width as float using the currently selected HUD font, normalized to MC-font scale. */
    private static float hudStringWidthF(Minecraft mc, String text) {
        if ("sans".equals(com.snipinko.SnipinkoConfig.targetHudFont) && SansBoldFontRenderer.INSTANCE.isReady()) {
            return SansBoldFontRenderer.INSTANCE.getStringWidth(text) * hudNormScale();
        }
        return mc.fontRendererObj.getStringWidth(text);
    }

    /** Get string width using the currently selected HUD font. */
    private static int hudStringWidth(Minecraft mc, String text) {
        return (int) hudStringWidthF(mc, text);
    }

    private static int clampAlpha(int a) { return Math.min(255, Math.max(0, a)); }

    private static float lerpFloat(float cur, float prev, float t) { return prev + (cur - prev) * t; }

    
    private static void enableRect() {
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.disableAlpha();
        GlStateManager.disableDepth();
    }
    private static void disableRect() {
        GlStateManager.enableDepth();
        GlStateManager.enableAlpha();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        
        
        
        
        GlStateManager.resetColor();
    }
    private static void drawRect2(float x1, float y1, float x2, float y2, int argb) {
        if ((argb >>> 24) == 0) return;
        setColor(argb);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x1,y1); GL11.glVertex2f(x1,y2);
        GL11.glVertex2f(x2,y2); GL11.glVertex2f(x2,y1);
        GL11.glEnd();
        GlStateManager.resetColor();
    }
    private static void setColor(int argb) {
        GlStateManager.color(((argb>>16)&0xFF)/255f, ((argb>>8)&0xFF)/255f,
            (argb&0xFF)/255f, ((argb>>24)&0xFF)/255f);
    }
    
    private static void glColorARGB(int argb) {
        GL11.glColor4f(((argb>>16)&0xFF)/255f, ((argb>>8)&0xFF)/255f,
            (argb&0xFF)/255f, ((argb>>24)&0xFF)/255f);
    }
}
