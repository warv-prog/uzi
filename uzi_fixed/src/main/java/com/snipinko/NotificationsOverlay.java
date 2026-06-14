// not rat bro XD
package com.snipinko;

import myau.util.RenderUtil;
import myau.util.RoundedUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class NotificationsOverlay {

    

    public static void push(String moduleName, boolean nowEnabled) {
        if (!SnipinkoConfig.notificationsEnabled) return;
        String action = nowEnabled ? " was toggled!" : " was disabled!";
        long   dur    = Math.max(200, SnipinkoConfig.notificationsDuration);
        INSTANCE.entries.add(new Entry(moduleName, action, nowEnabled, dur));
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    

    private static final NotificationsOverlay INSTANCE = new NotificationsOverlay();
    private NotificationsOverlay() {}

    

    private static class Entry {
        final String  moduleName;  
        final String  action;      
        final String  fullText;    
        final boolean enabled;
        final long    startMs;
        final long    durationMs;

        Entry(String module, String act, boolean on, long dur) {
            this.moduleName  = module;
            this.action      = act;
            this.fullText    = module + act;
            this.enabled     = on;
            this.startMs     = System.currentTimeMillis();
            this.durationMs  = dur;
        }

        float age()     { return (System.currentTimeMillis() - startMs) / 1000f; }
        float progress(){ return Math.min(1f, (System.currentTimeMillis() - startMs) / (float) durationMs); }
        boolean done()  { return System.currentTimeMillis() - startMs >= durationMs; }
    }

    private final List<Entry> entries = new ArrayList<>();

    

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (!SnipinkoConfig.notificationsEnabled) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return;
        if (mc.currentScreen instanceof GuiSnipinko) return;

        
        Iterator<Entry> it = entries.iterator();
        while (it.hasNext()) if (it.next().done()) it.remove();
        if (entries.isEmpty()) return;

        ScaledResolution sr = new ScaledResolution(mc);
        int sw = sr.getScaledWidth();
        int sh = sr.getScaledHeight();

        float size = Math.max(0.3f, SnipinkoConfig.notificationsSize);
        
        String fontCfg = SnipinkoConfig.notificationsFont;
        boolean useTrench   = "poppins".equals(fontCfg) && TrenchFontRenderer.INSTANCE.isReady();
        boolean useSansBold = "sans".equals(fontCfg)    && SansBoldFontRenderer.INSTANCE.isReady();
        float fontScale = 0.9f * size;

        float padH  = 8f * size;
        float padV  = 4f * size;
        float outlineW = 1f * size;

        int themeArgb = SnipinkoConfig.theme.argb(0xFF);
        boolean right = "right".equals(SnipinkoConfig.notificationsDir);

        
        float maxBoxW = 0;
        for (Entry e : entries) {
            float tw = measureW(e.fullText, useTrench, useSansBold, fontScale, mc);
            float bw = tw + padH * 2f;
            if (bw > maxBoxW) maxBoxW = bw;
        }

        float fontH  = measureH(useTrench, useSansBold, fontScale, mc);
        float boxH   = fontH + padV * 2f;
        float spacing = 3f * size;

        
        float baseY = sh - 30f; 

        for (int i = entries.size() - 1; i >= 0; i--) {
            Entry e = entries.get(i);
            float prog = e.progress();

            
            float alpha = computeAlpha(e, prog);
            if (alpha <= 0.01f) continue;
            int baseAlpha = (int)(Math.min(255, Math.max(0, SnipinkoConfig.notificationsOpacity)) * alpha);

            
            float scaleX = 1f, scaleY = 1f;
            String animIn  = SnipinkoConfig.notificationsAnimIn;
            String animOut = SnipinkoConfig.notificationsAnimOut;
            float fadeInSec  = Math.max(0.05f, SnipinkoConfig.notificationsFadeIn);
            float fadeOutSec = Math.max(0.05f, SnipinkoConfig.notificationsFadeOut);
            float totalSec   = e.durationMs / 1000f;
            float ageSec     = e.age();
            boolean inPhase  = ageSec < fadeInSec;
            boolean outPhase = ageSec > totalSec - fadeOutSec;

            if ("pop".equals(animIn) && inPhase) {
                float t = ageSec / fadeInSec; 
                
                scaleX = scaleY = easeOutBack(t);
            } else if ("pop".equals(animOut) && outPhase) {
                float t = (ageSec - (totalSec - fadeOutSec)) / fadeOutSec; 
                scaleX = scaleY = 1f - t * t; 
            }

            
            float boxY = baseY - boxH;
            float boxX = right ? sw - maxBoxW - 4f : 4f;

            
            float slideOffset = 0f;
            if (("pop".equals(animIn) || "fade".equals(animIn)) && inPhase) {
                float t = ageSec / fadeInSec;
                slideOffset = (1f - easeOutQuad(t)) * (maxBoxW + 8f);
            } else if (("pop".equals(animOut) || "fade".equals(animOut)) && outPhase) {
                float t = (ageSec - (totalSec - fadeOutSec)) / fadeOutSec;
                slideOffset = easeInQuad(t) * (maxBoxW + 8f);
            }
            if (right) boxX += slideOffset;
            else        boxX -= slideOffset;

            float cx = boxX + maxBoxW / 2f;
            float cy = boxY + boxH / 2f;

            
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GlStateManager.pushMatrix();
            GlStateManager.translate(cx, cy, 0f);
            GlStateManager.scale(scaleX, scaleY, 1f);
            GlStateManager.translate(-cx, -cy, 0f);

            // ── Resolve accent color (outline + tint) ──────────────────────
            int notifColor = com.snipinko.ArrayListOverlay.resolveModuleColor(SnipinkoConfig.notificationsColorIdx);
            int notifRgb   = notifColor & 0x00FFFFFF;

            // Rounded bg + outline
            final float NOTIF_R = 4f;
            if (SnipinkoConfig.notificationsOutline) {
                int outCol = (baseAlpha << 24) | notifRgb;
                RenderUtil.enableRenderState();
                RoundedUtils.drawRoundedRect(boxX - 1f, boxY - 1f, maxBoxW + 2f, boxH + 2f, NOTIF_R + 1f, outCol);
                RenderUtil.disableRenderState();
            }
            if (!"none".equals(SnipinkoConfig.notificationsBg)) {
                RenderUtil.enableRenderState();
                RoundedUtils.drawRoundedRect(boxX - 2f, boxY - 2f, maxBoxW + 4f, boxH + 4f, NOTIF_R + 2f, 0x11000000);
                RoundedUtils.drawRoundedRect(boxX - 1f, boxY - 1f, maxBoxW + 2f, boxH + 2f, NOTIF_R + 1f, 0x22000000);
                RoundedUtils.drawRoundedRect(boxX, boxY, maxBoxW, boxH, NOTIF_R, (baseAlpha / 2 << 24) | 0x000000);
                int tint = ((int)(0x18 * alpha) << 24) | notifRgb;
                RoundedUtils.drawRoundedRect(boxX, boxY, maxBoxW, boxH, NOTIF_R, tint);
                RenderUtil.disableRenderState();
            }

            
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            int alphaI       = (int)(255 * alpha);
            int whiteCol     = (alphaI << 24) | 0xFFFFFF;
            int actionRgb    = e.enabled ? 0x55FF55 : 0xFF5555;
            int actionCol    = (alphaI << 24) | actionRgb;
            float textY      = boxY + padV;
            float textX      = boxX + padH;
            
            boolean doGlow = SnipinkoConfig.notificationsTextGlow;
            if (doGlow) drawTextGlow(e.moduleName, textX, textY, whiteCol, useTrench, useSansBold, fontScale, mc);
            drawStr(e.moduleName, textX, textY, whiteCol, useTrench, useSansBold, fontScale, mc);
            
            float moduleNameW = measureW(e.moduleName, useTrench, useSansBold, fontScale, mc);
            if (doGlow) drawTextGlow(e.action, textX + moduleNameW, textY, actionCol, useTrench, useSansBold, fontScale, mc);
            drawStr(e.action, textX + moduleNameW, textY, actionCol, useTrench, useSansBold, fontScale, mc);

            GlStateManager.popMatrix();
            GlStateManager.disableBlend();

            baseY -= boxH + spacing;
        }

        GlStateManager.resetColor();
    }

    

    private static float computeAlpha(Entry e, float prog) {
        String animIn  = SnipinkoConfig.notificationsAnimIn;
        String animOut = SnipinkoConfig.notificationsAnimOut;
        float totalSec   = e.durationMs / 1000f;
        float ageSec     = e.age();
        float fadeInSec  = Math.max(0.05f, SnipinkoConfig.notificationsFadeIn);
        float fadeOutSec = Math.max(0.05f, SnipinkoConfig.notificationsFadeOut);

        float alpha = 1f;

        
        if ("fade".equals(animIn) && ageSec < fadeInSec) {
            alpha = Math.min(alpha, ageSec / fadeInSec);
        } else if ("pop".equals(animIn) && ageSec < fadeInSec) {
            alpha = Math.min(alpha, ageSec / fadeInSec);
        } else if ("none".equals(animIn)) {
            
        }

        
        float outStart = totalSec - fadeOutSec;
        if ("fade".equals(animOut) && ageSec > outStart) {
            alpha = Math.min(alpha, 1f - (ageSec - outStart) / fadeOutSec);
        } else if ("pop".equals(animOut) && ageSec > outStart) {
            alpha = Math.min(alpha, 1f - (ageSec - outStart) / fadeOutSec);
        } else if ("none".equals(animOut) && prog >= 1f) {
            alpha = 0f;
        }

        return Math.max(0f, Math.min(1f, alpha));
    }

    

    private static float easeOutBack(float t) {
        float c1 = 1.70158f;
        float c3 = c1 + 1f;
        float tm = t - 1f;
        return 1f + c3 * tm * tm * tm + c1 * tm * tm;
    }

    private static float easeOutQuad(float t) { return 1f - (1f-t)*(1f-t); }
    private static float easeInQuad(float t)  { return t * t; }

    

    private static void drawRect(float x1, float y1, float x2, float y2, int argb) {
        if ((argb >>> 24) == 0) return;
        GlStateManager.disableTexture2D();
        GlStateManager.disableAlpha();
        GlStateManager.color(((argb>>16)&0xFF)/255f, ((argb>>8)&0xFF)/255f,
                              (argb&0xFF)/255f, ((argb>>24)&0xFF)/255f);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x1,y1); GL11.glVertex2f(x1,y2);
        GL11.glVertex2f(x2,y2); GL11.glVertex2f(x2,y1);
        GL11.glEnd();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.resetColor();
    }

    private static float measureW(String s, boolean trench, boolean sansBold, float scale, Minecraft mc) {
        float base = trench   ? TrenchFontRenderer.INSTANCE.getStringWidth(s)
                   : sansBold ? SansBoldFontRenderer.INSTANCE.getStringWidth(s)
                   :            mc.fontRendererObj.getStringWidth(s);
        return base * scale;
    }

    private static float measureH(boolean trench, boolean sansBold, float scale, Minecraft mc) {
        float base = trench   ? TrenchFontRenderer.INSTANCE.getLineHeight()
                   : sansBold ? SansBoldFontRenderer.INSTANCE.getLineHeight()
                   :            mc.fontRendererObj.FONT_HEIGHT;
        return base * scale;
    }

    private static void drawTextGlow(String s, float x, float y, int color,
                                     boolean trench, boolean sansBold, float scale, Minecraft mc) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        float baseOff = Math.max(0.3f, SnipinkoConfig.notificationsGlowRadius / 8f) * scale;
        float[] offMul  = { 1.0f, 1.8f, 2.8f };
        int[]   alphas  = { 60, 38, 20 };
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(org.lwjgl.opengl.GL11.GL_SRC_ALPHA, org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA);
        for (int p = 0; p < 3; p++) {
            int gc = (alphas[p] << 24) | (r << 16) | (g << 8) | b;
            float off = baseOff * offMul[p];
            float[] dx = { off, -off,  0,    0,    off, -off,  off, -off };
            float[] dy = {   0,    0, off, -off,   off, -off, -off,  off };
            for (int d = 0; d < 8; d++) {
                if (trench) TrenchFontRenderer.INSTANCE.drawString(s, x+dx[d], y+dy[d], gc, scale);
                else if (sansBold) SansBoldFontRenderer.INSTANCE.drawString(s, x+dx[d], y+dy[d], gc, scale);
                else {
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(x+dx[d], y+dy[d], 0f);
                    GlStateManager.scale(scale, scale, 1f);
                    mc.fontRendererObj.drawString(s, 0, 0, gc, false);
                    GlStateManager.popMatrix();
                    GlStateManager.resetColor();
                }
            }
        }
    }

    private static void drawStr(String s, float x, float y, int color,
                                 boolean trench, boolean sansBold, float scale, Minecraft mc) {
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        if (trench) {
            TrenchFontRenderer.INSTANCE.drawString(s, x, y, color, scale);
        } else if (sansBold) {
            SansBoldFontRenderer.INSTANCE.drawString(s, x, y, color, scale);
        } else {
            GlStateManager.enableTexture2D();
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, 0f);
            GlStateManager.scale(scale, scale, 1f);
            mc.fontRendererObj.drawStringWithShadow(s, 0, 0, color);
            GlStateManager.popMatrix();
        }
        GlStateManager.resetColor();
    }
}
