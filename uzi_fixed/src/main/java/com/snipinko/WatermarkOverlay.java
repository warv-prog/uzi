// not rat bro XD
package com.snipinko;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import org.lwjgl.input.Mouse;
import java.awt.image.BufferedImage;
import java.io.InputStream;

public class WatermarkOverlay {

    private long  lastFrameMs = -1;
    private float wavePhase   = 0f;
    private boolean drag = false;
    private int     dox, doy;

    // Logo texture (loaded once)
    private static ResourceLocation logoTexture = null;
    private static int logoTexW = 512, logoTexH = 512;
    private static boolean logoLoadAttempted = false;

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new WatermarkOverlay());
    }

    /** Load the logo texture lazily on first use (must be called on render thread). */
    private static void ensureLogoLoaded() {
        if (logoLoadAttempted) return;
        logoLoadAttempted = true;
        try {
            Minecraft mc = Minecraft.getMinecraft();
            InputStream is = mc.getClass().getResourceAsStream(
                    "/assets/snipinko/textures/logo.png");
            if (is == null) return;
            BufferedImage img = ImageIO.read(is);
            is.close();
            if (img == null) return;
            logoTexW = img.getWidth();
            logoTexH = img.getHeight();
            DynamicTexture dt = new DynamicTexture(img);
            logoTexture = mc.getTextureManager().getDynamicTextureLocation("snipinko_logo", dt);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (!SnipinkoConfig.watermarkEnabled) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return;

        // Advance fade wave
        long now = System.currentTimeMillis();
        if (lastFrameMs >= 0) {
            float dt = (now - lastFrameMs) / 1000f;
            wavePhase += dt * SnipinkoConfig.watermarkFadeSpeed * 2f * (float) Math.PI;
            if (wavePhase > 100000f) wavePhase -= 100000f;
        }
        lastFrameMs = now;

        // Resolve color
        int baseArgb = SnipinkoConfig.watermarkUseTheme
                ? SnipinkoConfig.theme.argb(0xFF)
                : (0xFF000000 | SnipinkoConfig.watermarkColor);
        int argb;
        if (SnipinkoConfig.watermarkFade) {
            int secondArgb = ArrayListOverlay.resolve2ndColor(SnipinkoConfig.watermarkFade2ndColorIdx);
            float t = (float)(0.5 + 0.5 * Math.sin(wavePhase));
            argb = lerpColor(secondArgb, baseArgb, t);
        } else {
            argb = baseArgb;
        }

        boolean isLogo = "logo".equals(SnipinkoConfig.watermarkStyle);

        // ── Drag (chat only) ──────────────────────────────────────────────────
        boolean chatOpen = mc.currentScreen instanceof net.minecraft.client.gui.GuiChat;
        if (chatOpen) {
            net.minecraft.client.gui.ScaledResolution sr = new net.minecraft.client.gui.ScaledResolution(mc);
            int sf = sr.getScaleFactor();
            int mx2 = Mouse.getX() / sf;
            int my2 = sr.getScaledHeight() - Mouse.getY() / sf - 1;
            // Estimate box dimensions for hit detection
            float wScale = Math.max(0.5f, Math.min(4.0f, SnipinkoConfig.watermarkSize));
            float hEst = (isLogo ? 32f : 9f) * wScale + 6f;
            float wEst = (isLogo ? 32f : 80f) * wScale + 6f;
            int bx = SnipinkoConfig.watermarkX, by = SnipinkoConfig.watermarkY;
            boolean over = mx2 >= bx && mx2 <= bx + wEst && my2 >= by && my2 <= by + hEst;
            if (Mouse.isButtonDown(0)) {
                if (!drag && over) { drag = true; dox = mx2 - bx; doy = my2 - by; }
                else if (drag) {
                    SnipinkoConfig.watermarkX = Math.max(0, Math.min(sr.getScaledWidth()  - (int)wEst, mx2 - dox));
                    SnipinkoConfig.watermarkY = Math.max(0, Math.min(sr.getScaledHeight() - (int)hEst, my2 - doy));
                }
            } else {
                if (drag) SnipinkoConfig.save();
                drag = false;
            }
        } else { drag = false; }

        if (isLogo) {
            ensureLogoLoaded();
            if (logoTexture != null) {
                drawLogo(argb);
            }
        } else {
            drawText(argb, mc);
        }
    }

    // ── Logo rendering ────────────────────────────────────────────────────────
    private void drawLogo(int argb) {
        float scale   = Math.max(0.1f, Math.min(4.0f, SnipinkoConfig.logoSize));
        int   opacity = Math.max(0, Math.min(255, SnipinkoConfig.logoOpacity));
        // Combine configured opacity with fade alpha
        int   fadeA   = (argb >> 24) & 0xFF;
        int   finalA  = (opacity * fadeA) / 255;

        float drawW = logoTexW * scale;
        float drawH = logoTexH * scale;
        float x = SnipinkoConfig.watermarkX, y = SnipinkoConfig.watermarkY;

        float r = ((argb >> 16) & 0xFF) / 255f;
        float g = ((argb >>  8) & 0xFF) / 255f;
        float b = ( argb        & 0xFF) / 255f;
        float a = finalA / 255f;

        // Background — draw BEFORE texture so it's behind the logo
        int themeRGB = SnipinkoConfig.theme.argb(0xFF);
        String bgMode = SnipinkoConfig.watermarkBg;
        float bx1 = x - 2, by1 = y - 1, bx2 = x + drawW + 2, by2 = y + drawH + 1;

        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        switch (bgMode) {
            case "full":
                drawRect(bx1, by1, bx2, by2, (themeRGB & 0x00FFFFFF) | (0x99 << 24));
                break;
            case "blur":
                drawRect(bx1,   by1,   bx2,   by2,   0x44000000);
                drawRect(bx1-1, by1-1, bx2+1, by2+1, 0x22000000);
                drawRect(bx1-2, by1-2, bx2+2, by2+2, 0x11000000);
                drawRect(bx1,   by1,   bx2,   by2,   (themeRGB & 0x00FFFFFF) | (0x18 << 24));
                break;
        }

        // Outline
        if (SnipinkoConfig.watermarkOutline) {
            int outCol = (themeRGB & 0x00FFFFFF) | (0xFF << 24);
            drawRect(bx1, by1,     bx2, by1 + 1, outCol);
            drawRect(bx1, by2 - 1, bx2, by2,     outCol);
            drawRect(bx1,     by1, bx1 + 1, by2, outCol);
            drawRect(bx2 - 1, by1, bx2,     by2, outCol);
        }

        // Draw logo texture with GL_LINEAR for smooth scaling (no pixelation)
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.enableTexture2D();
        GlStateManager.color(r, g, b, a);
        Minecraft.getMinecraft().getTextureManager().bindTexture(logoTexture);
        // Enable bilinear filtering so it scales smoothly
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0f, 0f); GL11.glVertex2f(x,        y);
        GL11.glTexCoord2f(0f, 1f); GL11.glVertex2f(x,        y + drawH);
        GL11.glTexCoord2f(1f, 1f); GL11.glVertex2f(x + drawW, y + drawH);
        GL11.glTexCoord2f(1f, 0f); GL11.glVertex2f(x + drawW, y);
        GL11.glEnd();
        // Restore default nearest filter so other textures aren't affected
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    // ── Text rendering (unchanged) ────────────────────────────────────────────
    private void drawText(int argb, Minecraft mc) {
        String raw  = SnipinkoConfig.watermarkShowClient ? "UZI Client" : "UZI";
        String text = SnipinkoConfig.watermarkLowercase ? raw.toLowerCase() : raw;

        float scale     = Math.max(0.5f, Math.min(4.0f, SnipinkoConfig.watermarkSize));
        int   thickness = Math.max(1, Math.min(4, SnipinkoConfig.watermarkThickness));

        boolean useTrench   = TrenchFontRenderer.INSTANCE.isReady();
        boolean useSansBold = !useTrench && SansBoldFontRenderer.INSTANCE.isReady();

        float x = SnipinkoConfig.watermarkX, y = SnipinkoConfig.watermarkY;
        float textW = measureW(text, scale, useTrench, useSansBold, mc);
        float textH = measureH(scale, useTrench, useSansBold);

        float x1 = x - 2, y1 = y - 1;
        float x2 = x + textW + 2, y2 = y + textH + 1;
        int themeRGB = SnipinkoConfig.theme.argb(0xFF);
        String bgMode = SnipinkoConfig.watermarkBg;

        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        switch (bgMode) {
            case "full":
                drawRect(x1, y1, x2, y2, (themeRGB & 0x00FFFFFF) | (0x99 << 24));
                break;
            case "blur":
                drawRect(x1,   y1,   x2,   y2,   0x44000000);
                drawRect(x1-1, y1-1, x2+1, y2+1, 0x22000000);
                drawRect(x1-2, y1-2, x2+2, y2+2, 0x11000000);
                drawRect(x1,   y1,   x2,   y2,   (themeRGB & 0x00FFFFFF) | (0x18 << 24));
                break;
        }

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        if (SnipinkoConfig.watermarkOutline) {
            int outCol = (themeRGB & 0x00FFFFFF) | (0xFF << 24);
            drawRect(x1, y1,     x2, y1 + 1f, outCol);
            drawRect(x1, y2 - 1, x2, y2,      outCol);
            drawRect(x1,     y1, x1 + 1f, y2, outCol);
            drawRect(x2 - 1, y1, x2,      y2, outCol);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        }

        if (thickness > 1) {
            float d = thickness == 2 ? 0.3f : thickness == 3 ? 0.5f : 0.7f;
            float[][] passes = (thickness == 2)
                    ? new float[][]{{d,0},{-d,0},{0,d},{0,-d}}
                    : new float[][]{{d,0},{-d,0},{0,d},{0,-d},{d,d},{-d,d},{d,-d},{-d,-d}};
            for (float[] off : passes) {
                drawStrBlur(text, x + off[0], y + off[1], argb, scale, useTrench, useSansBold, mc);
            }
        }

        if (SnipinkoConfig.watermarkTextGlow)
            drawTextGlow(text, x, y, argb, scale, useTrench, useSansBold, mc);
        drawStr(text, x, y, argb, scale, useTrench, useSansBold, mc);

        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static float measureW(String text, float scale, boolean trench, boolean sansBold, Minecraft mc) {
        float w = trench ? TrenchFontRenderer.INSTANCE.getStringWidth(text)
                : sansBold ? SansBoldFontRenderer.INSTANCE.getStringWidth(text)
                : mc.fontRendererObj.getStringWidth(text);
        return w * scale;
    }

    private static float measureH(float scale, boolean trench, boolean sansBold) {
        float h = trench ? TrenchFontRenderer.INSTANCE.getLineHeight()
                : sansBold ? SansBoldFontRenderer.INSTANCE.getLineHeight()
                : 9f;
        return h * scale;
    }

    private static void drawTextGlow(String text, float x, float y, int argb, float scale,
                                     boolean trench, boolean sansBold, Minecraft mc) {
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        // 3 expanding passes: closest/brightest → farthest/faintest
        // Radius comes from config so user can tune the spread
        float baseOff = Math.max(0.5f, SnipinkoConfig.watermarkGlowRadius / 8f);
        float[] offMul  = { 1.0f, 1.8f, 2.8f };
        int[]   alphas  = { 60, 38, 20 };
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(org.lwjgl.opengl.GL11.GL_SRC_ALPHA,
                                 org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA);
        for (int p = 0; p < 3; p++) {
            int gc = (alphas[p] << 24) | (r << 16) | (g << 8) | b;
            float off = baseOff * offMul[p];
            float[] dx = { off, -off,  0,    0,    off, -off,  off, -off };
            float[] dy = {   0,    0, off, -off,   off, -off, -off,  off };
            for (int d = 0; d < 8; d++) {
                if (trench)        TrenchFontRenderer.INSTANCE.drawString(text, x+dx[d], y+dy[d], gc, scale);
                else if (sansBold) SansBoldFontRenderer.INSTANCE.drawString(text, x+dx[d], y+dy[d], gc, scale);
                else {
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(x+dx[d], y+dy[d], 0);
                    GlStateManager.scale(scale, scale, 1f);
                    mc.fontRendererObj.drawString(text, 0, 0, gc, false);
                    GlStateManager.popMatrix();
                    GlStateManager.resetColor();
                }
            }
        }
    }

    private static void drawStrBlur(String text, float x, float y, int argb, float scale,
                                     boolean trench, boolean sansBold, Minecraft mc) {
        if (trench) {
            TrenchFontRenderer.INSTANCE.drawString(text, x, y, argb, scale);
        } else if (sansBold) {
            SansBoldFontRenderer.INSTANCE.drawString(text, x, y, argb, scale);
        } else {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, 0);
            GlStateManager.scale(scale, scale, 1f);
            mc.fontRendererObj.drawString(text, 0, 0, argb);
            GlStateManager.popMatrix();
            GlStateManager.resetColor();
        }
    }

    private static void drawStr(String text, float x, float y, int argb, float scale,
                                 boolean trench, boolean sansBold, Minecraft mc) {
        if (trench) {
            TrenchFontRenderer.INSTANCE.drawString(text, x, y, argb, scale);
        } else if (sansBold) {
            SansBoldFontRenderer.INSTANCE.drawString(text, x, y, argb, scale);
        } else {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, 0);
            GlStateManager.scale(scale, scale, 1f);
            mc.fontRendererObj.drawStringWithShadow(text, 0, 0, argb);
            GlStateManager.popMatrix();
            GlStateManager.resetColor();
        }
    }

    private static int lerpColor(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF, aa = (a >> 24) & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF, ba = (b >> 24) & 0xFF;
        return ((int)(aa + (ba - aa) * t) << 24)
             | ((int)(ar + (br - ar) * t) << 16)
             | ((int)(ag + (bg - ag) * t) << 8)
             |  (int)(ab + (bb - ab) * t);
    }

    private static void drawRect(float x1, float y1, float x2, float y2, int argb) {
        if ((argb >>> 24) == 0) return;
        GlStateManager.disableTexture2D();
        GlStateManager.disableAlpha();
        GlStateManager.color(((argb>>16)&0xFF)/255f, ((argb>>8)&0xFF)/255f,
                              (argb&0xFF)/255f,       ((argb>>24)&0xFF)/255f);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x1, y1); GL11.glVertex2f(x1, y2);
        GL11.glVertex2f(x2, y2); GL11.glVertex2f(x2, y1);
        GL11.glEnd();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.resetColor();
    }
}
