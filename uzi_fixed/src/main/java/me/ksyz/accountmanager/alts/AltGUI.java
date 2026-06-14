// not rat bro XD
package me.ksyz.accountmanager.alts;

import com.snipinko.SnipinkoConfig;
import myau.util.RoundedUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.awt.*;

/**
 * Draws a single alt card in uzi/snipinko style.
 * No Skija — pure GL11 + RoundedUtils.
 */
public class AltGUI {

    // Card dimensions (matched to AltManagerScreen layout)
    public static final int W = 150;
    public static final int H = 50;

    // Per-card cached skin
    private ResourceLocation cachedSkin     = null;
    private String           cachedSkinName = null;

    public void drawAlt(Alt alt, float x, float y, boolean hovered) {
        int theme   = SnipinkoConfig.theme.argb(0xFF);
        int themeR  = (theme >> 16) & 0xFF;
        int themeG  = (theme >>  8) & 0xFF;
        int themeB  =  theme        & 0xFF;

        // ── Background ──────────────────────────────────────────────────────
        int bgColor  = 0xFF111111;
        int hovColor = 0x18FFFFFF;
        int tintA    = Math.min(255, Math.max(0, SnipinkoConfig.guiOpacity));
        int tintColor = (tintA << 24) | (theme & 0x00FFFFFF);

        boolean rounded = "glass".equals(SnipinkoConfig.guiStyle);
        if (rounded) {
            RoundedUtils.drawRoundedRect(x, y, W, H, 4f, 0xAA000000);
        } else {
            drawRect(x, y, x + W, y + H, bgColor);
        }

        // Tint overlay (very subtle theme wash)
        drawRect(x, y, x + W, y + H, (0x14 << 24) | (theme & 0x00FFFFFF));

        // Left accent bar (2px, full height)
        drawRect(x, y, x + 2, y + H, theme);

        // Hover highlight
        if (hovered) drawRect(x, y, x + W, y + H, hovColor);

        // ── Player head ─────────────────────────────────────────────────────
        ResourceLocation skin = getSkin(alt.getName());
        if (skin != null) {
            GlStateManager.pushMatrix();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GlStateManager.color(1f, 1f, 1f, 1f);
            Minecraft.getMinecraft().getTextureManager().bindTexture(skin);
            // Base face layer (8,8 region on 64x64 sheet → 32x32 pixels)
            Gui.drawScaledCustomSizeModalRect(
                (int) x + 9, (int) y + 9,
                8f, 8f, 8, 8, 32, 32, 64f, 64f
            );
            // Helm overlay layer (40,8 region)
            Gui.drawScaledCustomSizeModalRect(
                (int) x + 9, (int) y + 9,
                40f, 8f, 8, 8, 32, 32, 64f, 64f
            );
            GlStateManager.disableBlend();
            GlStateManager.popMatrix();
        } else {
            // Fallback: grey placeholder square
            drawRect(x + 9, y + 9, x + 41, y + 41, 0xFF303030);
            // Question mark centered
            Minecraft mc = Minecraft.getMinecraft();
            int qw = mc.fontRendererObj.getStringWidth("?");
            mc.fontRendererObj.drawStringWithShadow("?",
                x + 9 + (32 - qw) / 2f, y + 9 + (32 - mc.fontRendererObj.FONT_HEIGHT) / 2f,
                0xFFAAAAAA);
        }

        // ── Text ─────────────────────────────────────────────────────────────
        Minecraft mc = Minecraft.getMinecraft();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        // Name — white, bold feel using shadow
        String displayName = alt.getName().isEmpty() ? "???" : alt.getName();
        // Truncate if too wide
        int maxW = W - 50;  // after head (41px) + margin
        if (mc.fontRendererObj.getStringWidth(displayName) > maxW) {
            displayName = mc.fontRendererObj.trimStringToWidth(displayName, maxW) + "\u2026";
        }
        mc.fontRendererObj.drawStringWithShadow(displayName, x + 46, y + 13, 0xFFFFFFFF);

        // Type label — coloured
        String typeLabel = alt.isPremium() ? "Premium" : "Offline";
        int typeColor = alt.isPremium()
            ? (0xFF000000 | (themeR << 16) | (themeG << 8) | themeB)  // theme colour
            : 0xFF888888;
        mc.fontRendererObj.drawStringWithShadow(typeLabel, x + 46, y + 26, typeColor);

        // Active indicator: if this is the current logged-in account
        String current = Minecraft.getMinecraft().getSession().getUsername();
        if (current != null && current.equals(alt.getName())) {
            // Small green dot + "Active"
            drawRect(x + 46, y + 37, x + 52, y + 43, 0xFF55FF55);
            mc.fontRendererObj.drawStringWithShadow("\u00a7aActive", x + 54, y + 36, -1);
        }

        GlStateManager.disableBlend();
        GlStateManager.resetColor();
    }

    // ── Skin loading (mirrors TargetHudOverlay approach) ──────────────────
    private ResourceLocation getSkin(String name) {
        if (name == null || name.isEmpty()) return null;
        if (name.equals(cachedSkinName) && cachedSkin != null) return cachedSkin;
        try {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.getNetHandler() == null) return null;
            NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(name);
            if (info != null && info.getLocationSkin() != null) {
                cachedSkin     = info.getLocationSkin();
                cachedSkinName = name;
                return cachedSkin;
            }
        } catch (Exception ignored) {}
        return null;
    }

    // ── GL helpers ────────────────────────────────────────────────────────
    private static void drawRect(float x1, float y1, float x2, float y2, int argb) {
        if ((argb >>> 24) == 0) return;
        float a = ((argb >> 24) & 0xFF) / 255f;
        float r = ((argb >> 16) & 0xFF) / 255f;
        float g = ((argb >>  8) & 0xFF) / 255f;
        float b = ( argb        & 0xFF) / 255f;
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableTexture2D();
        GL11.glColor4f(r, g, b, a);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x1, y1); GL11.glVertex2f(x1, y2);
        GL11.glVertex2f(x2, y2); GL11.glVertex2f(x2, y1);
        GL11.glEnd();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.resetColor();
    }
}
