// not rat bro XD
package com.snipinko;

import myau.Myau;
import myau.module.modules.ScoreboardEdit;
import myau.util.RoundedUtils;
import myau.util.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Client-side scoreboard overlay that:
 *  - Is draggable while chat is open
 *  - Respects ScoreboardEdit.Show ON/OFF
 *  - Respects SnipinkoConfig.scoreboardScale for sizing
 */
public class ScoreboardOverlay {

    private static final Minecraft mc = Minecraft.getMinecraft();

    private boolean drag = false;
    private int     dox, doy;

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new ScoreboardOverlay());
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (mc.theWorld == null || mc.thePlayer == null) return;

        // Visibility gate - respect ScoreboardEdit.Show setting (Show=OFF hides everything)
        if (Myau.moduleManager != null) {
            ScoreboardEdit sbe = (ScoreboardEdit) Myau.moduleManager.modules.get(ScoreboardEdit.class);
            if (sbe != null && !sbe.shouldShowSidebar()) return;
            // If ScoreboardEdit module isn't loaded, don't render our overlay (vanilla handles it)
            if (sbe == null) return;
        } else {
            return; // Module manager not ready, skip
        }

        // Collect scoreboard entries
        Scoreboard sb = mc.theWorld.getScoreboard();
        ScoreObjective obj = sb.getObjectiveInDisplaySlot(1); // sidebar slot
        if (obj == null) return;

        Collection<Score> rawScores = sb.getSortedScores(obj);
        if (rawScores == null || rawScores.isEmpty()) return;

        // Build display lines (cap at 15 like vanilla)
        List<String[]> lines = new ArrayList<>(); // [0]=name [1]=value
        int count = 0;
        for (Score score : rawScores) {
            if (count >= 15) break;
            String name = score.getPlayerName();
            if (name == null || name.startsWith("#")) continue;
            // Apply ScoreboardEdit text replacements
            String disp = name;
            if (Myau.moduleManager != null) {
                ScoreboardEdit sbe = (ScoreboardEdit) Myau.moduleManager.modules.get(ScoreboardEdit.class);
                if (sbe != null) disp = sbe.apply(disp);
            }
            lines.add(0, new String[]{disp, String.valueOf(score.getScorePoints())});
            count++;
        }
        if (lines.isEmpty()) return;

        ScaledResolution sr = new ScaledResolution(mc);
        float scale = Math.max(0.4f, Math.min(3.0f, SnipinkoConfig.scoreboardScale));
        int theme   = SnipinkoConfig.theme.argb(0xFF);

        // Measure
        float lineH    = mc.fontRendererObj.FONT_HEIGHT * scale + 1f;
        float headerH  = lineH + 2f;
        float padH     = 5f * scale;
        float padV     = 3f * scale;

        // Title
        String title = obj.getDisplayName();

        float titleW = mc.fontRendererObj.getStringWidth(title) * scale;
        float maxLineW = titleW;
        for (String[] l : lines) {
            float lw = mc.fontRendererObj.getStringWidth(l[0]) * scale
                     + 4f * scale
                     + mc.fontRendererObj.getStringWidth(l[1]) * scale;
            if (lw > maxLineW) maxLineW = lw;
        }

        float boxW = maxLineW + padH * 2f;
        float boxH = headerH + lines.size() * lineH + padV * 2f;

        // Default position: top-right
        int sw = sr.getScaledWidth(), sh = sr.getScaledHeight();
        if (SnipinkoConfig.scoreboardX < 0)
            SnipinkoConfig.scoreboardX = sw - (int) boxW - 2;
        if (SnipinkoConfig.scoreboardY < 0)
            SnipinkoConfig.scoreboardY = sh / 2 - (int)(boxH / 2f);

        float bx = SnipinkoConfig.scoreboardX;
        float by = SnipinkoConfig.scoreboardY;

        // Drag (chat only)
        boolean chatOpen = mc.currentScreen instanceof net.minecraft.client.gui.GuiChat;
        if (chatOpen) {
            int sf = sr.getScaleFactor();
            int mx = Mouse.getX() / sf;
            int my = sh - Mouse.getY() / sf - 1;
            boolean over = mx >= bx && mx <= bx + boxW && my >= by && my <= by + boxH;
            if (Mouse.isButtonDown(0)) {
                if (!drag && over) { drag = true; dox = mx - (int)bx; doy = my - (int)by; }
                else if (drag) {
                    SnipinkoConfig.scoreboardX = Math.max(0, Math.min(sw - (int)boxW, mx - dox));
                    SnipinkoConfig.scoreboardY = Math.max(0, Math.min(sh - (int)boxH, my - doy));
                    bx = SnipinkoConfig.scoreboardX;
                    by = SnipinkoConfig.scoreboardY;
                }
            } else {
                if (drag) SnipinkoConfig.save();
                drag = false;
            }
        } else { drag = false; }

        // Draw
        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        RenderUtil.enableRenderState();
        // Background
        RoundedUtils.drawRoundedRect(bx, by, boxW, boxH, 5f * scale, 0xCC111111);
        // Header bar
        RoundedUtils.drawRoundedRect(bx, by, boxW, headerH + padV, 5f * scale, (theme & 0x00FFFFFF) | (0xBB << 24));
        RenderUtil.disableRenderState();

        // Outline
        RenderUtil.enableRenderState();
        float t = 1.2f;
        int outCol = (theme & 0x00FFFFFF) | (0xFF << 24);
        RoundedUtils.drawRoundedRect(bx,              by,             boxW, t,    3f, outCol);
        RoundedUtils.drawRoundedRect(bx,              by + boxH - t,  boxW, t,    3f, outCol);
        RoundedUtils.drawRoundedRect(bx,              by,             t,    boxH, 3f, outCol);
        RoundedUtils.drawRoundedRect(bx + boxW - t,   by,             t,    boxH, 3f, outCol);
        RenderUtil.disableRenderState();

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableDepth();
        GlStateManager.enableTexture2D();

        // Title centred in header
        float titleX = bx + (boxW - titleW) / 2f;
        float titleY = by + padV / 2f;
        drawScaledStr(title, titleX, titleY, 0xFFFFFFFF, scale, true);

        // Lines
        float ly = by + headerH + padV;
        for (String[] l : lines) {
            drawScaledStr(l[0], bx + padH, ly, 0xFFFFFFFF, scale, false);
            float numW = mc.fontRendererObj.getStringWidth(l[1]) * scale;
            drawScaledStr(l[1], bx + boxW - padH - numW, ly, (theme & 0x00FFFFFF) | (0xFF << 24), scale, false);
            ly += lineH;
        }

        // Drag hint
        if (chatOpen) {
            drawScaledStr("drag to move", bx + 2f, by + boxH + 1f, 0x88FFFFFF, scale * 0.7f, false);
        }

        GlStateManager.enableDepth();
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    private static void drawScaledStr(String s, float x, float y, int color, float scale, boolean shadow) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0f);
        GlStateManager.scale(scale, scale, 1f);
        if (shadow) mc.fontRendererObj.drawStringWithShadow(s, 0, 0, color);
        else        mc.fontRendererObj.drawString(s, 0, 0, color, false);
        GlStateManager.popMatrix();
        GlStateManager.resetColor();
    }
}
