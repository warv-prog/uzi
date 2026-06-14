// not rat bro XD
package com.snipinko;

import myau.Myau;
import myau.module.modules.Scaffold;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import myau.util.RenderUtil;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

public class ScaffoldBlocksOverlay {

    private boolean drag;
    private int     dox, doy;

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new ScaffoldBlocksOverlay());
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (!SnipinkoConfig.scaffoldBlocksEnabled) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return;

        boolean inSnipinkoGui = mc.currentScreen instanceof GuiSnipinko;

        Scaffold scaffold = (Scaffold) Myau.moduleManager.getModule(Scaffold.class);
        boolean scaffoldOn = scaffold != null && scaffold.isEnabled();
        if (!scaffoldOn && !inSnipinkoGui) return;

        boolean hotbarMode = SnipinkoConfig.scaffoldBlocksHotbar;

        List<ItemStack> displayStacks = new ArrayList<>();
        List<Integer>   displayCounts = new ArrayList<>();

        if (hotbarMode && scaffoldOn) {
            for (int i = 0; i < 9; i++) {
                ItemStack s = mc.thePlayer.inventory.getStackInSlot(i);
                if (s == null || !(s.getItem() instanceof ItemBlock)) continue;
                boolean alreadyAdded = false;
                for (ItemStack existing : displayStacks) {
                    if (existing.getItem() == s.getItem() && existing.getItemDamage() == s.getItemDamage()) {
                        alreadyAdded = true;
                        break;
                    }
                }
                if (!alreadyAdded) {
                    int total = 0;
                    for (int j = 0; j < 9; j++) {
                        ItemStack t = mc.thePlayer.inventory.getStackInSlot(j);
                        if (t != null && t.getItem() == s.getItem() && t.getItemDamage() == s.getItemDamage())
                            total += t.stackSize;
                    }
                    displayStacks.add(s);
                    displayCounts.add(total);
                }
            }
        } else if (scaffoldOn) {
            int slot = scaffold.getSlot();
            ItemStack slotStack = (slot >= 0 && slot < 9)
                    ? mc.thePlayer.inventory.getStackInSlot(slot)
                    : mc.thePlayer.getHeldItem();
            if (slotStack != null && slotStack.getItem() instanceof ItemBlock) {
                displayStacks.add(slotStack);
                displayCounts.add(computeCount(mc, slotStack));
            }
        }

        if (displayStacks.isEmpty()) {
            if (inSnipinkoGui) {
                for (int i = 0; i < 9; i++) {
                    ItemStack s = mc.thePlayer.inventory.getStackInSlot(i);
                    if (s != null && s.getItem() instanceof ItemBlock) {
                        displayStacks.add(s);
                        displayCounts.add(64);
                        if (!hotbarMode) break;
                    }
                }
            }
            if (displayStacks.isEmpty()) {
                if (!inSnipinkoGui) return;
                displayStacks.add(null);
                displayCounts.add(64);
            }
        }

        ScaledResolution sr = new ScaledResolution(mc);
        int sw = sr.getScaledWidth();
        int sh = sr.getScaledHeight();

        float size     = Math.max(0.3f, SnipinkoConfig.scaffoldBlocksSize);
        float iconSize = 16f * size;

        String fontCfg    = SnipinkoConfig.scaffoldBlocksFont;
        boolean useTrench   = "poppins".equals(fontCfg) && TrenchFontRenderer.INSTANCE.isReady();
        boolean useSansBold = "sans".equals(fontCfg)    && SansBoldFontRenderer.INSTANCE.isReady();
        float fontScale = 0.9f * size;

        float gap     = 5f * size;
        float padH    = 6f * size;
        float padV    = 4f * size;
        float itemGap = 4f * size;

        float fontH  = measureH(useTrench, useSansBold, fontScale, mc);
        float innerH = Math.max(iconSize, fontH);

        int n = displayStacks.size();
        float[] entryW    = new float[n];
        String[] countTexts = new String[n];
        for (int i = 0; i < n; i++) {
            countTexts[i] = String.valueOf(displayCounts.get(i));
            float cw = measureW(countTexts[i], useTrench, useSansBold, fontScale, mc);
            entryW[i] = iconSize + gap + cw;
        }

        float totalInner = 0;
        for (float ew : entryW) totalInner += ew;
        if (n > 1) totalInner += itemGap * (n - 1);

        float boxW = padH + totalInner + padH;
        float boxH = innerH + padV * 2f;

        if (SnipinkoConfig.scaffoldBlocksX < 0)
            SnipinkoConfig.scaffoldBlocksX = (sw - (int) boxW) / 2;
        if (SnipinkoConfig.scaffoldBlocksY < 0)
            SnipinkoConfig.scaffoldBlocksY = sh - 22 - 10 - (int) boxH;

        float boxX = SnipinkoConfig.scaffoldBlocksX;
        float boxY = SnipinkoConfig.scaffoldBlocksY;

        boolean chatOpen = mc.currentScreen instanceof net.minecraft.client.gui.GuiChat;
        boolean dragMode = chatOpen || inSnipinkoGui;
        if (dragMode) {
            int sf = sr.getScaleFactor();
            int mx = Mouse.getX() / sf;
            int my = sh - Mouse.getY() / sf - 1;
            boolean over = mx >= boxX && mx <= boxX + boxW && my >= boxY && my <= boxY + boxH;
            if (Mouse.isButtonDown(0)) {
                if (!drag && over) {
                    drag = true; dox = (int)(mx - boxX); doy = (int)(my - boxY);
                } else if (drag) {
                    SnipinkoConfig.scaffoldBlocksX = Math.max(0, Math.min(sw - (int)boxW, mx - dox));
                    SnipinkoConfig.scaffoldBlocksY = Math.max(0, Math.min(sh - (int)boxH, my - doy));
                    boxX = SnipinkoConfig.scaffoldBlocksX;
                    boxY = SnipinkoConfig.scaffoldBlocksY;
                }
            } else {
                if (drag) SnipinkoConfig.save();
                drag = false;
            }
        } else {
            drag = false;
        }

        int opacity   = SnipinkoConfig.scaffoldBlocksOpacity;
        int themeArgb = SnipinkoConfig.theme.argb(0xFF);

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        if (SnipinkoConfig.scaffoldBlocksOutline) {
            // Draw full rounded ring first
            int outlineCol = (themeArgb & 0x00FFFFFF) | (0xCC << 24);
            RenderUtil.enableRenderState();
            myau.util.RoundedUtils.drawRoundedRect(boxX - 1f, boxY - 1f, boxW + 2f, boxH + 2f, 5f, outlineCol);
            RenderUtil.disableRenderState();
        }

        if (SnipinkoConfig.scaffoldBlocksBg) {
            // Background drawn on top of outline ring, covering the interior
            RenderUtil.enableRenderState();
            myau.util.RoundedUtils.drawRoundedRect(boxX - 2f, boxY - 2f, boxW + 4f, boxH + 4f, 6f, 0x11000000);
            myau.util.RoundedUtils.drawRoundedRect(boxX - 1f, boxY - 1f, boxW + 2f, boxH + 2f, 5f, 0x22000000);
            myau.util.RoundedUtils.drawRoundedRect(boxX, boxY, boxW, boxH, 4f, alphaMix(0x000000, (int)(opacity * 0.33f)));
            myau.util.RoundedUtils.drawRoundedRect(boxX, boxY, boxW, boxH, 4f, (themeArgb & 0x00FFFFFF) | (0x18 << 24));
            RenderUtil.disableRenderState();
        } else if (SnipinkoConfig.scaffoldBlocksOutline) {
            // No bg but outline is on — cover the ring's interior so it stays transparent
            RenderUtil.enableRenderState();
            myau.util.RoundedUtils.drawRoundedRect(boxX, boxY, boxW, boxH, 4f, 0x01000000);
            RenderUtil.disableRenderState();
        }

        float curX = boxX + padH;
        for (int i = 0; i < n; i++) {
            ItemStack stack  = displayStacks.get(i);
            int       count  = displayCounts.get(i);
            String    countText = countTexts[i];
            float     cw    = measureW(countText, useTrench, useSansBold, fontScale, mc);

            float iconX = curX;
            float iconY = boxY + padV + (innerH - iconSize) / 2f;

            if (stack != null) {
                try {
                    GlStateManager.pushMatrix();
                    RenderHelper.enableGUIStandardItemLighting();
                    GL11.glDisable(GL11.GL_LIGHTING);
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(iconX, iconY, 0f);
                    GlStateManager.scale(size, size, 1f);
                    GlStateManager.depthMask(true);
                    GlStateManager.clear(256);
                    mc.getRenderItem().zLevel = -150f;
                    mc.getRenderItem().renderItemAndEffectIntoGUI(stack, 0, 0);
                    mc.getRenderItem().zLevel = 0f;
                    GlStateManager.popMatrix();
                    RenderHelper.disableStandardItemLighting();
                    GlStateManager.enableAlpha();
                    GlStateManager.enableBlend();
                    GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                    GlStateManager.enableTexture2D();
                    GlStateManager.popMatrix();
                } catch (Exception ignored) {}
            }

            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

            float textX = curX + iconSize + gap;
            float textY = boxY + padV + (innerH - fontH) / 2f;
            int countColor = count > 64 ? 0xFF55FF55 : count > 16 ? 0xFFFFFF55 : 0xFFFF5555;
            drawStr(countText, textX, textY, countColor, useTrench, useSansBold, fontScale, mc);

            curX += entryW[i] + (i < n - 1 ? itemGap : 0);
        }

        GlStateManager.disableBlend();
        GlStateManager.resetColor();
    }

    private static int computeCount(Minecraft mc, ItemStack ref) {
        if (SnipinkoConfig.scaffoldBlocksInventory) {
            int total = 0;
            for (int i = 0; i < 36; i++) {
                ItemStack s = mc.thePlayer.inventory.getStackInSlot(i);
                if (s != null && s.getItem() == ref.getItem() && s.getItemDamage() == ref.getItemDamage())
                    total += s.stackSize;
            }
            return total;
        } else {
            return ref.stackSize;
        }
    }

    private static int alphaMix(int rgb, int alpha) {
        return (Math.min(255, Math.max(0, alpha)) << 24) | (rgb & 0x00FFFFFF);
    }

    private static void drawRect(float x1, float y1, float x2, float y2, int argb) {
        if ((argb >>> 24) == 0) return;
        GlStateManager.disableTexture2D();
        GlStateManager.color(((argb>>16)&0xFF)/255f, ((argb>>8)&0xFF)/255f,
                              (argb&0xFF)/255f,       ((argb>>24)&0xFF)/255f);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x1,y1); GL11.glVertex2f(x1,y2);
        GL11.glVertex2f(x2,y2); GL11.glVertex2f(x2,y1);
        GL11.glEnd();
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
