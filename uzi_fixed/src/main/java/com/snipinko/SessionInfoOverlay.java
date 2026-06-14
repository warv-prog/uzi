// not rat bro XD
package com.snipinko;

import myau.event.EventManager;
import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.events.PacketEvent;
import myau.util.RoundedUtils;
import myau.util.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.network.play.server.S01PacketJoinGame;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.network.play.server.S40PacketDisconnect;
import net.minecraft.network.handshake.client.C00Handshake;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

public class SessionInfoOverlay {

    private static final Minecraft mc = Minecraft.getMinecraft();

    private long killCount  = 0;
    private long timeJoined = System.currentTimeMillis();

    private boolean drag = false;
    private int dox, doy;

    public static void register() {
        SessionInfoOverlay inst = new SessionInfoOverlay();
        MinecraftForge.EVENT_BUS.register(inst);
        EventManager.register(inst);
    }

    @EventTarget
    public void onPacket(PacketEvent event) {
        if (event.getType() == EventType.RECEIVE) {
            try {
                if (event.getPacket() instanceof S02PacketChat) {
                    String msg  = ((S02PacketChat) event.getPacket()).getChatComponent().getUnformattedText();
                    String name = mc.getSession().getUsername();
                    if (msg.contains("by " + name) || msg.contains(name + " killed")) killCount++;
                }
                if (event.getPacket() instanceof S01PacketJoinGame
                        || event.getPacket() instanceof S40PacketDisconnect) {
                    killCount = 0; timeJoined = System.currentTimeMillis();
                }
            } catch (Exception ignored) {}
        }
        if (event.getType() == EventType.SEND && event.getPacket() instanceof C00Handshake) {
            killCount = 0; timeJoined = System.currentTimeMillis();
        }
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (!SnipinkoConfig.sessionInfoEnabled) return;
        if (mc.theWorld == null || mc.thePlayer == null) return;
        // NOTE: intentionally NOT skipping GuiSnipinko — we want preview while configuring

        ScaledResolution sr = new ScaledResolution(mc);
        // drag only works in chat, NOT while the clickgui is open
        boolean chatOpen = mc.currentScreen instanceof net.minecraft.client.gui.GuiChat;
        FontRenderer mcFr = mc.fontRendererObj;

        // ── Settings ─────────────────────────────────────────────────────────
        String  fontMode    = SnipinkoConfig.sessionInfoFont;
        boolean useSansBold = "sans".equals(fontMode)    && SansBoldFontRenderer.INSTANCE.isReady();
        boolean useTrench   = "poppins".equals(fontMode) && TrenchFontRenderer.INSTANCE.isReady();
        float   scale       = Math.max(0.1f, Math.min(3.0f, SnipinkoConfig.sessionInfoSize));
        boolean doOutline   = SnipinkoConfig.sessionInfoOutline;
        String  bgMode      = SnipinkoConfig.sessionInfoBg;
        int     accent      = SnipinkoConfig.theme.argb(0xFF);

        // text color from palette (index 0 = White)
        int ci        = Math.max(0, Math.min(ArrayListOverlay.PALETTE.length - 1, SnipinkoConfig.sessionInfoColorIdx));
        int textColor = ArrayListOverlay.PALETTE[ci] | 0xFF000000;

        // ── Font metrics ──────────────────────────────────────────────────────
        float glyphH = (useTrench    ? TrenchFontRenderer.INSTANCE.getLineHeight()
                       : useSansBold ? SansBoldFontRenderer.INSTANCE.getLineHeight()
                       : 8f) * scale;
        float lineH  = glyphH + 2f * scale;

        // ── Active data lines ─────────────────────────────────────────────────
        java.util.List<String> lines = new java.util.ArrayList<>();
        if (SnipinkoConfig.sessionInfoShowUser)  lines.add("User:  " + mc.getSession().getUsername());
        if (SnipinkoConfig.sessionInfoShowTime)  lines.add("Time:  " + formatTime());
        if (SnipinkoConfig.sessionInfoShowKills) lines.add("Kills: " + killCount);
        if (SnipinkoConfig.sessionInfoShowServer) {
            net.minecraft.client.multiplayer.ServerData sd = mc.getCurrentServerData();
            String ip = (sd != null) ? sd.serverIP : (mc.isSingleplayer() ? "Singleplayer" : "---");
            lines.add("IP:    " + ip);
        }

        if (chatOpen) lines.add("drag to move");

        // ── Box size ─────────────────────────────────────────────────────────
        float maxW = 0;
        for (String l : lines) {
            float w = strW(l, useTrench, useSansBold, scale, mcFr);
            if (w > maxW) maxW = w;
        }
        int W = (int) maxW + 20;
        int H = (int)(lines.size() * lineH + 6 * scale);

        // ── Position ─────────────────────────────────────────────────────────
        int posX = SnipinkoConfig.sessionInfoX;
        int posY = SnipinkoConfig.sessionInfoY < 0
                 ? sr.getScaledHeight() - H - 2
                 : SnipinkoConfig.sessionInfoY;

        // ── Drag (chat only) ─────────────────────────────────────────────────
        if (chatOpen) {
            int sf = sr.getScaleFactor();
            int mx = Mouse.getX() / sf;
            int my = sr.getScaledHeight() - Mouse.getY() / sf - 1;
            boolean over = mx >= posX && mx <= posX + W && my >= posY && my <= posY + H;
            if (Mouse.isButtonDown(0)) {
                if (!drag && over) { drag = true; dox = mx - posX; doy = my - posY; }
                else if (drag) {
                    posX = Math.max(0, Math.min(sr.getScaledWidth()  - W, mx - dox));
                    posY = Math.max(0, Math.min(sr.getScaledHeight() - H, my - doy));
                    SnipinkoConfig.sessionInfoX = posX;
                    SnipinkoConfig.sessionInfoY = posY;
                }
            } else {
                if (drag) SnipinkoConfig.save();
                drag = false;
            }
        } else {
            drag = false;
        }

        // ── Background ───────────────────────────────────────────────────────
        final float RADIUS = 5f;

        // Drop shadow (drawn first, behind everything)
        if (SnipinkoConfig.sessionInfoShadow) {
            RenderUtil.enableRenderState();
            RoundedUtils.drawRoundedRect(posX + 3, posY + 3, W, H, RADIUS, 0x55000000);
            RoundedUtils.drawRoundedRect(posX + 2, posY + 2, W, H, RADIUS, 0x33000000);
            RoundedUtils.drawRoundedRect(posX + 1, posY + 1, W, H, RADIUS, 0x18000000);
            RenderUtil.disableRenderState();
        }

        switch (bgMode) {
            case "shadow":
                RoundedUtils.drawRound(posX, posY, W, H, RADIUS, 0xA0000000);
                break;
            case "blur":
                // "blur" — same layered technique as ArrayListOverlay.drawBg
                // Uses triangle-fan rounded rects with proper GL state, ending
                // with a subtle theme-tinted layer (identical visual to the AL bg).
                RenderUtil.enableRenderState();
                RoundedUtils.drawRoundedRect(posX - 2, posY - 2, W + 4, H + 4, RADIUS + 2, 0x11000000);
                RoundedUtils.drawRoundedRect(posX - 1, posY - 1, W + 2, H + 2, RADIUS + 1, 0x22000000);
                RoundedUtils.drawRoundedRect(posX,     posY,     W,     H,     RADIUS,     0x44000000);
                RoundedUtils.drawRoundedRect(posX,     posY,     W,     H,     RADIUS,     (accent & 0x00FFFFFF) | (0x18 << 24));
                RenderUtil.disableRenderState();
                break;
            case "fill":
                RoundedUtils.drawRound(posX, posY, W, H, RADIUS, (accent&0x00FFFFFF)|(0xCC<<24));
                break;
            // "none" — nothing drawn
        }

        // ── Outline ──────────────────────────────────────────────────────────
        if (doOutline) {
            int oc = (accent & 0x00FFFFFF) | 0xFF000000;
            if ("none".equals(bgMode)) {
                // No bg — draw 4 sharp border lines
                drawRect(posX-1, posY-1,   posX+W+1, posY,     oc);
                drawRect(posX-1, posY+H,   posX+W+1, posY+H+1, oc);
                drawRect(posX-1, posY,     posX,     posY+H,   oc);
                drawRect(posX+W, posY,     posX+W+1, posY+H,   oc);
            } else if ("blur".equals(bgMode)) {
                // For blur: draw 1px rounded ring then redraw blur on top to punch out interior
                RenderUtil.enableRenderState();
                RoundedUtils.drawRoundedRect(posX - 1, posY - 1, W + 2, H + 2, RADIUS + 1, oc);
                // Redraw the blur interior to restore it over the outline ring
                RoundedUtils.drawRoundedRect(posX - 2, posY - 2, W + 4, H + 4, RADIUS + 2, 0x11000000);
                RoundedUtils.drawRoundedRect(posX - 1, posY - 1, W + 2, H + 2, RADIUS + 1, 0x22000000);
                RoundedUtils.drawRoundedRect(posX,     posY,     W,     H,     RADIUS,     0x44000000);
                RoundedUtils.drawRoundedRect(posX,     posY,     W,     H,     RADIUS,     (accent & 0x00FFFFFF) | (0x18 << 24));
                RenderUtil.disableRenderState();
            } else {
                // shadow / fill: SDF ring then repaint bg
                RoundedUtils.drawRound(posX-1, posY-1, W+2, H+2, RADIUS+1, oc);
                int bgCol = "shadow".equals(bgMode) ? 0xA0000000
                          : (accent&0x00FFFFFF)|(0xCC<<24);
                RoundedUtils.drawRound(posX, posY, W, H, RADIUS, bgCol);
            }
        }

        // drag border hint
        if (chatOpen) {
            int bc = (accent & 0x00FFFFFF) | (0x55 << 24);
            RoundedUtils.drawRound(posX-1, posY-1, W+2, H+2, RADIUS+1, bc);
        }

        // ── Text ─────────────────────────────────────────────────────────────
        float tx = posX + 5;
        float ty = posY + 3 * scale;

        for (int i = 0; i < lines.size(); i++) {
            String l = lines.get(i);
            int col;
            if (l.equals("drag to move")) {
                col = 0x88AAAAAA;                    // hint = gray
            } else {
                col = textColor;                      // all data lines = chosen color
            }
            if (SnipinkoConfig.sessionInfoTextGlow && !l.equals("drag to move"))
                drawTextGlow(l, tx, ty, col, useTrench, useSansBold, scale, mcFr);
            drawStr(l, tx, ty, col, useTrench, useSansBold, scale, mcFr);
            ty += lineH;
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private static float strW(String s, boolean trench, boolean sansBold, float scale, FontRenderer mcFr) {
        float base = trench    ? TrenchFontRenderer.INSTANCE.getStringWidth(s)
                   : sansBold  ? SansBoldFontRenderer.INSTANCE.getStringWidth(s)
                   :             mcFr.getStringWidth(s);
        return base * scale;
    }

    private static void drawTextGlow(String s, float x, float y, int color,
                                     boolean trench, boolean sansBold, float scale,
                                     FontRenderer mcFr) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        float baseOff = Math.max(0.3f, SnipinkoConfig.sessionInfoGlowRadius / 8f);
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
                if (sansBold) SansBoldFontRenderer.INSTANCE.drawString(s, x+dx[d], y+dy[d], gc, scale);
                else if (trench) TrenchFontRenderer.INSTANCE.drawString(s, x+dx[d], y+dy[d], gc, scale);
                else {
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(x+dx[d], y+dy[d], 0);
                    GlStateManager.scale(scale, scale, 1f);
                    mcFr.drawString(s, 0, 0, gc, false);
                    GlStateManager.popMatrix();
                    GlStateManager.resetColor();
                }
            }
        }
    }

    private static void drawStr(String s, float x, float y, int color,
                                boolean trench, boolean sansBold, float scale, FontRenderer mcFr) {
        if (sansBold) {
            SansBoldFontRenderer.INSTANCE.drawString(s, x, y, color, scale);
        } else if (trench) {
            TrenchFontRenderer.INSTANCE.drawString(s, x, y, color, scale);
        } else {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, 0);
            GlStateManager.scale(scale, scale, 1f);
            mcFr.drawStringWithShadow(s, 0, 0, color);
            GlStateManager.popMatrix();
            GlStateManager.resetColor();
        }
    }

    private static void drawRect(int x1, int y1, int x2, int y2, int argb) {
        if ((argb >>> 24) == 0) return;
        GlStateManager.disableTexture2D();
        GlStateManager.color(
            ((argb >> 16) & 0xFF) / 255f,
            ((argb >>  8) & 0xFF) / 255f,
             (argb        & 0xFF) / 255f,
            ((argb >> 24) & 0xFF) / 255f
        );
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x1, y1); GL11.glVertex2f(x1, y2);
        GL11.glVertex2f(x2, y2); GL11.glVertex2f(x2, y1);
        GL11.glEnd();
        GlStateManager.enableTexture2D();
        GlStateManager.resetColor();
    }

    private String formatTime() {
        long s   = (System.currentTimeMillis() - timeJoined) / 1000L;
        long h   = s / 3600L;
        long m   = s % 3600L / 60L;
        long sec = s % 60L;
        return (h > 0 ? h + "h " : "") + (m > 0 ? m + "m " : "") + sec + "s";
    }
}
