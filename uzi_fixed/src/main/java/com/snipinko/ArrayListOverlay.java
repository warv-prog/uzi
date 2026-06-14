// not rat bro XD
package com.snipinko;

import myau.Myau;
import myau.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

import myau.util.RoundedUtils;
import myau.util.RenderUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ArrayListOverlay {

    // Map palette index to MC §color code for suffix display
    // 0=theme→§e (yellow, close to theme gold), but we'll just use the theme's §code
    // For simplicity: 0=§7(gray default), 1=§f, 2=§c, 3=§6, 4=§e, 5=§a, 6=§3, 7=§9, 8=§5
    private static final String[] SUF_MC_CODES = {
        "\u00a77",  // 0 = default gray
        "\u00a7f",  // 1 = White
        "\u00a7c",  // 2 = Red
        "\u00a76",  // 3 = Orange (gold)
        "\u00a7e",  // 4 = Yellow
        "\u00a7a",  // 5 = Green
        "\u00a73",  // 6 = Sky Blue (aqua)
        "\u00a79",  // 7 = Indigo (blue)
        "\u00a75",  // 8 = Purple (dark purple)
    };

    public static String sufColorCode(int idx) {
        if (idx < 0 || idx >= SUF_MC_CODES.length) return "\u00a77";
        return SUF_MC_CODES[idx];
    }

    // Shared color palette (index 0 = theme, 1-8 = fixed colors, for both moduleColor and fade 2nd color)
    public static final int[] PALETTE = {
        0xFFEEEEEE, // White
        0xFFFF6B6B, // Red
        0xFFFF8A65, // Orange
        0xFFFFD54F, // Yellow
        0xFF81C784, // Green
        0xFF4FC3F7, // Sky Blue
        0xFF5C6BC0, // Indigo
        0xFFBA68C8, // Purple
    };
    public static final String[] PALETTE_NAMES = {
        "White", "Red", "Orange", "Yellow", "Green", "Sky Blue", "Indigo", "Purple"
    };
    // For 2nd color: index 0 = Gray (default fade target)
    public static final int   GRAY_COLOR = 0xFFAAAAAA;
    public static final String GRAY_NAME = "Gray";

    // Stagger between adjacent entries (radians)
    private static final float STAGGER = 0.55f;

    private long  lastFrameMs = -1;
    private float wavePhase   = 0f;

    // ── Per-module pop animation ──────────────────────────────────────────────
    // Key = module name, value = AnimState
    private final Map<String, AnimState> animStates = new HashMap<>();
    // Track which modules were enabled last frame to detect toggle
    private final Map<String, Boolean> prevEnabled = new HashMap<>();

    private static final float ANIM_IN_MS  = 180f; // pop-in  duration
    private static final float ANIM_OUT_MS = 150f; // pop-out duration

    /** Tiny struct: direction + start time. scale=null means idle at 1.0 */
    private static class AnimState {
        boolean  in;        // true = popping in, false = popping out
        long     startMs;
        AnimState(boolean in, long now) { this.in = in; this.startMs = now; }
    }

    /**
     * Compute the current render scale for a module entry.
     * Returns 1.0 when no animation is active, 0.0 when fully popped out (should skip).
     */
    private float entryScale(String name, long now) {
        AnimState s = animStates.get(name);
        if (s == null) return 1f;
        float dur = s.in ? ANIM_IN_MS : ANIM_OUT_MS;
        float t   = Math.min(1f, (now - s.startMs) / dur);
        if (s.in) {
            // Done → remove state
            if (t >= 1f) { animStates.remove(name); return 1f; }
            // ease-out-back: overshoot to ~1.08 then settle at 1.0
            float eased = easeOutBack(t);
            return eased;
        } else {
            // Pop-out: scale from 1.0 → slight overshoot → 0
            if (t >= 1f) { animStates.remove(name); return 0f; }
            float eased = 1f - easeInBack(t);
            return Math.max(0f, eased);
        }
    }

    private static float easeOutBack(float t) {
        float c1 = 1.70158f, c3 = c1 + 1f;
        return 1f + c3 * (float) Math.pow(t - 1f, 3) + c1 * (float) Math.pow(t - 1f, 2);
    }

    private static float easeInBack(float t) {
        float c1 = 1.70158f, c3 = c1 + 1f;
        return c3 * t * t * t - c1 * t * t;
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new ArrayListOverlay());
    }

    // ── Resolve a color by palette index (0=theme) ────────────────────────────
    public static int resolveModuleColor(int idx) {
        if (idx == 0) return SnipinkoConfig.theme.argb(0xFF);
        return PALETTE[Math.min(idx - 1, PALETTE.length - 1)] | 0xFF000000;
    }

    public static String modulePaletteName(int idx) {
        if (idx == 0) return "Theme";
        return PALETTE_NAMES[Math.min(idx - 1, PALETTE.length - 1)];
    }

    // 2nd color: index 0 = Gray, 1-8 = palette
    public static int resolve2ndColor(int idx) {
        if (idx == 0) return GRAY_COLOR;
        return PALETTE[Math.min(idx - 1, PALETTE.length - 1)] | 0xFF000000;
    }

    public static String secondPaletteName(int idx) {
        if (idx == 0) return GRAY_NAME;
        return PALETTE_NAMES[Math.min(idx - 1, PALETTE.length - 1)];
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (!SnipinkoConfig.arrayListEnabled) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return;

        // Advance wave phase using configurable speed
        long now = System.currentTimeMillis();
        if (lastFrameMs >= 0) {
            float dt = (now - lastFrameMs) / 1000f;
            wavePhase += dt * SnipinkoConfig.arrayListFadeSpeed * 2f * (float) Math.PI;
            if (wavePhase > 100000f) wavePhase -= 100000f;
        }
        lastFrameMs = now;

        String   fontMode    = SnipinkoConfig.arrayListFont;
        boolean  useTrench   = "trench".equals(fontMode)    && TrenchFontRenderer.INSTANCE.isReady();
        boolean  useSansBold = "sans-bold".equals(fontMode) && SansBoldFontRenderer.INSTANCE.isReady();
        float    scale       = Math.max(0.5f, Math.min(2.0f, SnipinkoConfig.arrayListScale));
        FontRenderer mcFr    = mc.fontRendererObj;

        // ── Detect enable/disable toggles → start animations ─────────────────
        if (Myau.moduleManager != null) {
            for (Module m : Myau.moduleManager.modules.values()) {
                String  name  = m.getName();
                // A module counts as "on" only if enabled AND not hidden by any means
                boolean explicitlyHidden = m.isHidden()
                        || SnipinkoConfig.arrayListHidden.contains(name);
                boolean curOn = m.isEnabled() && !explicitlyHidden;
                Boolean wasOn = prevEnabled.get(name);
                if (wasOn == null) {
                    prevEnabled.put(name, curOn);
                    // If hidden from the start, ensure no stale anim state exists
                    if (explicitlyHidden) animStates.remove(name);
                } else if (!wasOn && curOn) {
                    animStates.put(name, new AnimState(true, now));
                    prevEnabled.put(name, true);
                } else if (wasOn && !curOn) {
                    if (explicitlyHidden) {
                        // Module is hidden (not just disabled) — kill anim immediately
                        // so it never shows as a poppingOut ghost entry
                        animStates.remove(name);
                    } else {
                        animStates.put(name, new AnimState(false, now));
                    }
                    prevEnabled.put(name, false);
                } else if (!curOn && explicitlyHidden) {
                    // Already tracked as off but may have a stale anim — purge it
                    animStates.remove(name);
                }
            }
        }

        // entries: [0]=display string (name+optSuffix), [1]=rawName, [2]=rawSuffix (or null)
        List<String[]> entries = new ArrayList<>();
        if (Myau.moduleManager != null) {
            for (Module m : Myau.moduleManager.modules.values()) {
                String  name  = m.getName();
                boolean curOn = m.isEnabled() && !m.isHidden()
                                && !SnipinkoConfig.arrayListHidden.contains(name);
                // Include if active OR currently animating out
                boolean poppingOut = !curOn && animStates.containsKey(name)
                                     && !animStates.get(name).in;
                if (!curOn && !poppingOut) continue;

                String rawName = name;
                String rawSuf  = null;
                if (SnipinkoConfig.arrayListSuffixes) {
                    String[] suf = m.getSuffix();
                    if (suf != null && suf.length > 0)
                        rawSuf = String.join(", ", suf);
                }
                String display = rawSuf != null ? rawName + " " + rawSuf : rawName;
                entries.add(new String[]{display, rawName, rawSuf});
            }
        }
        if (entries.isEmpty()) return;

        boolean moduleColor = SnipinkoConfig.arrayListModuleColor;
        boolean fade        = SnipinkoConfig.arrayListFade;

        boolean rightUp = "up".equals(SnipinkoConfig.arrayListDirection);
        if (rightUp) {
            entries.sort((a, b) -> Integer.compare(strW(b[0], useTrench, useSansBold, scale, mcFr),
                                                    strW(a[0], useTrench, useSansBold, scale, mcFr)));
        } else {
            entries.sort(Comparator.comparingInt(s -> strW(s[0], useTrench, useSansBold, scale, mcFr)));
        }

        ScaledResolution sr   = new ScaledResolution(mc);
        int  screenW   = sr.getScaledWidth();
        int  screenH   = sr.getScaledHeight();
        int  themeRGB  = SnipinkoConfig.theme.argb(0xFF);
        float glyphH   = (useTrench   ? TrenchFontRenderer.INSTANCE.getLineHeight()
                         : useSansBold ? SansBoldFontRenderer.INSTANCE.getLineHeight()
                         : 9f) * scale;
        float lineH    = glyphH + (useTrench ? 2f : 1f) * scale;
        int  rightEdge = screenW - 2;
        String  bgMode    = SnipinkoConfig.arrayListBg;
        boolean doOutline = SnipinkoConfig.arrayListOutline;

        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        if (rightUp) {
            float y = 2f;
            List<float[]> rects = new ArrayList<>();
            for (int idx = 0; idx < entries.size(); idx++) {
                String[] e = entries.get(idx);
                String display = e[0]; String rawName = e[1]; String rawSuf = e[2];
                float entSc = entryScale(rawName, now);
                if (entSc <= 0f) { y += lineH; continue; }
                float w  = strW(display, useTrench, useSansBold, scale, mcFr);
                float x  = rightEdge - w;
                float cx = (x + rightEdge + 1) * 0.5f;
                float cy = y + glyphH * 0.5f;
                float x1 = x - 2, x2 = rightEdge + 1, y1 = y - 1, y2 = y + glyphH + 1;
                int nameCol = resolveColor(moduleColor, fade, idx, themeRGB);
                boolean shadow = bgMode.equals("none");
                GlStateManager.pushMatrix();
                GlStateManager.translate(cx, cy, 0f);
                GlStateManager.scale(entSc, entSc, 1f);
                GlStateManager.translate(-cx, -cy, 0f);
                if (doOutline) drawEntryOutline(x1, y1, x2, y2, themeRGB);
                drawBg(x1, y1, x2, y2, bgMode, themeRGB);
                boolean doTextGlow = SnipinkoConfig.arrayListTextGlow;
                if (rawSuf != null) {
                    float nw = strW(rawName, useTrench, useSansBold, scale, mcFr);
                    if (doTextGlow) drawTextGlow(rawName, x, y, nameCol, useTrench, useSansBold, scale, mcFr);
                    drawStr(rawName, x, y, nameCol, useTrench, useSansBold, scale, mcFr, shadow);
                    int sufCol = fade ? resolveSufColorFade(idx, themeRGB) : resolveSufColorStatic(themeRGB);
                    if (doTextGlow) drawTextGlow(" " + rawSuf, x + nw, y, sufCol, useTrench, useSansBold, scale, mcFr);
                    drawStr(" " + rawSuf, x + nw, y, sufCol, useTrench, useSansBold, scale, mcFr, shadow);
                } else {
                    if (doTextGlow) drawTextGlow(display, x, y, nameCol, useTrench, useSansBold, scale, mcFr);
                    drawStr(display, x, y, nameCol, useTrench, useSansBold, scale, mcFr, shadow);
                }
                GlStateManager.popMatrix();
                rects.add(new float[]{x1, y1, x2, y2});
                y += lineH;
            }
        } else {
            int   n       = entries.size();
            float bottomY = screenH - 2f - glyphH;
            List<float[]> rects = new ArrayList<>();
            for (int i = n - 1; i >= 0; i--) {
                String[] e = entries.get(i);
                String display = e[0]; String rawName = e[1]; String rawSuf = e[2];
                float entSc = entryScale(rawName, now);
                if (entSc <= 0f) { rects.add(0, new float[]{0,0,0,0}); continue; }
                float w  = strW(display, useTrench, useSansBold, scale, mcFr);
                float x  = rightEdge - w;
                float y  = bottomY - (n - 1 - i) * lineH;
                float cx = (x + rightEdge + 1) * 0.5f;
                float cy = y + glyphH * 0.5f;
                float x1 = x - 2, x2 = rightEdge + 1, y1 = y - 1, y2 = y + glyphH + 1;
                int nameCol = resolveColor(moduleColor, fade, i, themeRGB);
                boolean shadow = bgMode.equals("none");
                GlStateManager.pushMatrix();
                GlStateManager.translate(cx, cy, 0f);
                GlStateManager.scale(entSc, entSc, 1f);
                GlStateManager.translate(-cx, -cy, 0f);
                if (doOutline) drawEntryOutline(x1, y1, x2, y2, themeRGB);
                drawBg(x1, y1, x2, y2, bgMode, themeRGB);
                boolean doTextGlow = SnipinkoConfig.arrayListTextGlow;
                if (rawSuf != null) {
                    float nw = strW(rawName, useTrench, useSansBold, scale, mcFr);
                    if (doTextGlow) drawTextGlow(rawName, x, y, nameCol, useTrench, useSansBold, scale, mcFr);
                    drawStr(rawName, x, y, nameCol, useTrench, useSansBold, scale, mcFr, shadow);
                    int sufCol = fade ? resolveSufColorFade(i, themeRGB) : resolveSufColorStatic(themeRGB);
                    if (doTextGlow) drawTextGlow(" " + rawSuf, x + nw, y, sufCol, useTrench, useSansBold, scale, mcFr);
                    drawStr(" " + rawSuf, x + nw, y, sufCol, useTrench, useSansBold, scale, mcFr, shadow);
                } else {
                    if (doTextGlow) drawTextGlow(display, x, y, nameCol, useTrench, useSansBold, scale, mcFr);
                    drawStr(display, x, y, nameCol, useTrench, useSansBold, scale, mcFr, shadow);
                }
                GlStateManager.popMatrix();
                rects.add(0, new float[]{x1, y1, x2, y2});
            }
        }

        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    // ── Color resolver ────────────────────────────────────────────────────────
    /** Returns the static suffix color based on the configured SufColor index.
     *  idx 0 = theme, 1 = White, 2-8 = palette entries. */
    private static int resolveSufColorStatic(int themeRGB) {
        int si = SnipinkoConfig.arrayListSufColorIdx;
        if (si == 0) return themeRGB | 0xFF000000;
        return PALETTE[Math.min(si - 1, PALETTE.length - 1)] | 0xFF000000;
    }

    /** Returns the animated suffix color when fade is ON.
     *  Animates between SufColor (main) and 2ndColor using a staggered wave. */
    private int resolveSufColorFade(int index, int themeRGB) {
        int mainColor = resolveSufColorStatic(themeRGB);
        float phase = wavePhase + index * STAGGER;
        float t = (float)(0.5 + 0.5 * Math.sin(phase));
        int secondColor = resolve2ndColor(SnipinkoConfig.arrayListFade2ndColorIdx);
        return lerpColor(secondColor, mainColor, t);
    }

    private int resolveColor(boolean moduleColor, boolean fade, int index, int themeRGB) {
        // Pick the "main" color:
        //   moduleColor ON  → chosen palette entry (idx 0 = theme, 1-8 = palette)
        //   moduleColor OFF → theme colour (matches watermark, outline, etc.)
        int mainColor = moduleColor
                ? resolveModuleColor(SnipinkoConfig.arrayListModuleColorIdx)
                : (themeRGB | 0xFF000000);

        if (!fade) return mainColor;

        // Staircase wave: each entry offset by STAGGER radians
        float phase = wavePhase + index * STAGGER;
        float t = (float)(0.5 + 0.5 * Math.sin(phase)); // 0 = 2nd color, 1 = main color

        int secondColor = resolve2ndColor(SnipinkoConfig.arrayListFade2ndColorIdx);
        return lerpColor(secondColor, mainColor, t);
    }

    private static int lerpColor(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF, aa = (a >> 24) & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF, ba = (b >> 24) & 0xFF;
        return ((int)(aa + (ba - aa) * t) << 24)
             | ((int)(ar + (br - ar) * t) << 16)
             | ((int)(ag + (bg - ag) * t) << 8)
             |  (int)(ab + (bb - ab) * t);
    }

    /** Per-entry rounded outline — 1px ring around each entry using theme colour. */
    private static void drawEntryOutline(float x1, float y1, float x2, float y2, int themeRGB) {
        float w = x2 - x1, h = y2 - y1, r = 3f;
        int outCol = (themeRGB & 0x00FFFFFF) | (0xCC << 24);
        RenderUtil.enableRenderState();
        // outer ring
        RoundedUtils.drawRoundedRect(x1 - 1f, y1 - 1f, w + 2f, h + 2f, r + 1f, outCol);
        // punch out centre so only the 1px border remains
        RoundedUtils.drawRoundedRect(x1, y1, w, h, r, 0xFF000000);
        RenderUtil.disableRenderState();
    }

    private static void drawBg(float x1, float y1, float x2, float y2, String mode, int themeRGB) {
        float w = x2 - x1, h = y2 - y1, r = 3f;
        RenderUtil.enableRenderState();
        switch (mode) {
            case "full":
                RoundedUtils.drawRoundedRect(x1, y1, w, h, r, (themeRGB & 0x00FFFFFF) | (0x99 << 24));
                break;
            case "blur":
                RoundedUtils.drawRoundedRect(x1-2, y1-2, w+4, h+4, r+2, 0x11000000);
                RoundedUtils.drawRoundedRect(x1-1, y1-1, w+2, h+2, r+1, 0x22000000);
                RoundedUtils.drawRoundedRect(x1,   y1,   w,   h,   r,   0x44000000);
                RoundedUtils.drawRoundedRect(x1,   y1,   w,   h,   r,   (themeRGB & 0x00FFFFFF) | (0x18 << 24));
                break;
            // "none" — nothing
        }
        RenderUtil.disableRenderState();
    }

    private static int strW(String s, boolean trench, boolean sansBold, float scale, FontRenderer mcFr) {
        float base = trench    ? TrenchFontRenderer.INSTANCE.getStringWidth(s)
                   : sansBold  ? SansBoldFontRenderer.INSTANCE.getStringWidth(s)
                   :             mcFr.getStringWidth(s);
        return (int)(base * scale);
    }

    /**
     * Draws a soft text glow behind the string by painting 3 increasingly faint
     * and slightly offset copies before the actual text.  Uses plain alpha blend
     * (no shader) so it's essentially free performance-wise.
     */
    private static void drawTextGlow(String s, float x, float y, int color,
                                      boolean trench, boolean sansBold, float scale,
                                      FontRenderer mcFr) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        float baseOff = Math.max(0.3f, SnipinkoConfig.arrayListGlowRadius / 10f) * scale;
        float[] offMul = { 1.0f, 1.8f, 2.8f };
        int[]   alphas = { 60, 38, 20 };
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(org.lwjgl.opengl.GL11.GL_SRC_ALPHA,
                                 org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA);
        for (int p = 0; p < 3; p++) {
            int glowCol = (alphas[p] << 24) | (r << 16) | (g << 8) | b;
            float off = baseOff * offMul[p];
            float[] dx = { off, -off,  0,    0,    off, -off,  off, -off };
            float[] dy = {   0,    0, off, -off,   off, -off, -off,  off };
            for (int d = 0; d < 8; d++) {
                float gx = x + dx[d];
                float gy = y + dy[d];
                if (sansBold) {
                    SansBoldFontRenderer.INSTANCE.drawString(s, gx, gy, glowCol, scale);
                } else if (trench) {
                    TrenchFontRenderer.INSTANCE.drawString(s, gx, gy, glowCol, scale);
                } else {
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(gx, gy, 0);
                    GlStateManager.scale(scale, scale, 1f);
                    mcFr.drawString(s, 0, 0, glowCol, false);
                    GlStateManager.popMatrix();
                    GlStateManager.resetColor();
                }
            }
        }
    }

    private static void drawStr(String s, float x, float y, int color,
                                 boolean trench, boolean sansBold, float scale, FontRenderer mcFr, boolean shadow) {
        if (sansBold) {
            SansBoldFontRenderer.INSTANCE.drawString(s, x, y, color, scale);
        } else if (trench) {
            TrenchFontRenderer.INSTANCE.drawString(s, x, y, color, scale);
        } else {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, 0);
            GlStateManager.scale(scale, scale, 1f);
            if (shadow) mcFr.drawStringWithShadow(s, 0, 0, color);
            else        mcFr.drawString(s, 0, 0, color);
            GlStateManager.popMatrix();
            GlStateManager.resetColor();
        }
    }

    private static void drawRect(float x1, float y1, float x2, float y2, int argb) {
        if ((argb >>> 24) == 0) return;
        GlStateManager.disableTexture2D();
        GlStateManager.color(((argb>>16)&0xFF)/255f, ((argb>>8)&0xFF)/255f,
                              (argb&0xFF)/255f, ((argb>>24)&0xFF)/255f);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x1,y1); GL11.glVertex2f(x1,y2);
        GL11.glVertex2f(x2,y2); GL11.glVertex2f(x2,y1);
        GL11.glEnd();
        GlStateManager.enableTexture2D();
        GlStateManager.resetColor();
    }
}
