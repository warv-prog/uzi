// not rat bro XD
package myau.module.modules;

import myau.Myau;
import myau.enums.ChatColors;
import myau.event.EventTarget;
import myau.events.Render3DEvent;
import myau.mixin.IAccessorRenderManager;
import myau.module.Module;
import myau.util.ColorUtil;
import myau.util.RenderUtil;
import myau.util.RoundedUtils;
import myau.util.TeamUtil;
import myau.property.properties.*;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ModeProperty;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.monster.*;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumChatFormatting;
import org.apache.commons.lang3.StringUtils;

import java.awt.*;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class NameTags extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();
    private static final DecimalFormat healthFormatter = new DecimalFormat("0.0", new DecimalFormatSymbols(Locale.US));
    public final FloatProperty scale = new FloatProperty("scale", 1.0F, 0.1F, 2.0F);
    public final BooleanProperty autoScale = new BooleanProperty("auto-scale", true);
    public final PercentProperty backgroundOpacity = new PercentProperty("background", 25);
    public final ModeProperty nameColor = new ModeProperty("nameColor", 0, new String[]{"Theme", "White", "Red", "Green", "Blue", "Yellow", "Orange", "Pink", "Cyan"});
    public final ModeProperty distanceMode = new ModeProperty("distance", 0, new String[]{"NONE", "DEFAULT", "VAPE"});
    public final ModeProperty healthMode = new ModeProperty("health", 2, new String[]{"NONE", "HP", "HEARTS"});
    public final ModeProperty font = new ModeProperty("font", 0, new String[]{"MC", "Sans", "Poppins"});
    public final BooleanProperty armor = new BooleanProperty("armor", true);
    public final BooleanProperty effects = new BooleanProperty("effects", true);
    public final BooleanProperty players = new BooleanProperty("players", true);
    public final BooleanProperty friends = new BooleanProperty("friends", true);
    public final BooleanProperty enemies = new BooleanProperty("enemies", true);
    public final BooleanProperty bossees = new BooleanProperty("bosses", false);
    public final BooleanProperty mobs = new BooleanProperty("mobs", false);
    public final BooleanProperty self = new BooleanProperty("self", false);
    public final BooleanProperty bots = new BooleanProperty("bots", false);
    public final BooleanProperty textGlow = new BooleanProperty("text-glow", false);
    public final FloatProperty textGlowRadius = new FloatProperty("text-glow-radius", 6.0f, 1.0f, 20.0f,
            () -> this.textGlow.getValue());

    public NameTags() {
        super("NameTags", false);
    }

    public boolean shouldRenderTags(EntityLivingBase entityLivingBase) {
        if (entityLivingBase.deathTime > 0) {
            return false;
        } else if (mc.getRenderViewEntity().getDistanceToEntity(entityLivingBase) > 512.0F) {
            return false;
        } else if (entityLivingBase instanceof EntityPlayer) {
            if (entityLivingBase != mc.thePlayer && entityLivingBase != mc.getRenderViewEntity()) {
                if (TeamUtil.isBot((EntityPlayer) entityLivingBase)) {
                    return this.bots.getValue();
                } else if (TeamUtil.isFriend((EntityPlayer) entityLivingBase)) {
                    return this.friends.getValue();
                } else {
                    return TeamUtil.isTarget((EntityPlayer) entityLivingBase) ? this.enemies.getValue() : this.players.getValue();
                }
            } else {
                return this.self.getValue() && mc.gameSettings.thirdPersonView != 0;
            }
        } else if (entityLivingBase instanceof EntityDragon || entityLivingBase instanceof EntityWither) {
            return !entityLivingBase.isInvisible() && this.bossees.getValue();
        } else {
            // All other mobs (including creepers, endermen, blazes, animals, etc.)
            return this.mobs.getValue();
        }
    }

    @EventTarget
    public void onRender(Render3DEvent event) {
        if (this.isEnabled()) {
            for (Entity entity : TeamUtil.getLoadedEntitiesSorted()) {
                if (entity instanceof EntityLivingBase
                        && this.shouldRenderTags((EntityLivingBase) entity)
                        && (entity.ignoreFrustumCheck || RenderUtil.isInViewFrustum(entity.getEntityBoundingBox(), 10.0))) {
                    String teamName = TeamUtil.stripName(entity);
                    if (!StringUtils.isBlank(EnumChatFormatting.getTextWithoutFormattingCodes(teamName))) {
                        double x = RenderUtil.lerpDouble(entity.posX, entity.lastTickPosX, event.getPartialTicks())
                                - ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosX();
                        double y = RenderUtil.lerpDouble(entity.posY, entity.lastTickPosY, event.getPartialTicks())
                                - ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosY()
                                + (double) entity.getEyeHeight();
                        double z = RenderUtil.lerpDouble(entity.posZ, entity.lastTickPosZ, event.getPartialTicks())
                                - ((IAccessorRenderManager) mc.getRenderManager()).getRenderPosZ();
                        double distance = mc.getRenderViewEntity().getDistanceToEntity(entity);
                        GlStateManager.pushMatrix();
                        GlStateManager.translate(x, y + (entity.isSneaking() ? 0.225 : 0.4), z);
                        GlStateManager.rotate(mc.getRenderManager().playerViewY * -1.0F, 0.0F, 1.0F, 0.0F);
                        float view = mc.gameSettings.thirdPersonView == 2 ? -1.0F : 1.0F;
                        GlStateManager.rotate(mc.getRenderManager().playerViewX, view, 0.0F, 0.0F);
                        double scale = Math.pow(Math.min(Math.max(this.autoScale.getValue() ? distance : 0.0, 6.0), 128.0), 0.75) * 0.0075;
                        GlStateManager.scale(-scale * (double) this.scale.getValue(), -scale * (double) this.scale.getValue(), 1.0);
                        String distanceText = "";
                        switch (this.distanceMode.getValue()) {
                            case 1:
                                distanceText = String.format("&7%dm&r ", (int) distance);
                                break;
                            case 2:
                                distanceText = String.format("&a[&f%d&a]&r ", (int) distance);
                        }
                        float health = ((EntityLivingBase) entity).getHealth();
                        float absorption = ((EntityLivingBase) entity).getAbsorptionAmount();
                        float max = ((EntityLivingBase) entity).getMaxHealth();
                        float percent = Math.min(Math.max((health + absorption) / max, 0.0F), 1.0F);
                        String healText = "";
                        switch (this.healthMode.getValue()) {
                            case 1:
                                healText = String.format(" %d%s", (int) health, absorption > 0.0F ? String.format(" &6%d&r", (int) absorption) : "&r");
                                break;
                            case 2:
                                healText = String.format(
                                        " %s%s",
                                        healthFormatter.format((double) health / 2.0),
                                        absorption > 0.0F ? String.format(" &6%s&r", healthFormatter.format((double) absorption / 2.0)) : "&r"
                                );
                                break;
                        }
                        // ── Font selection ────────────────────────────────────────────
                        boolean ntSans    = this.font.getValue() == 1
                                && com.snipinko.SansBoldFontRenderer.INSTANCE.isReady();
                        boolean ntPoppins = this.font.getValue() == 2
                                && com.snipinko.TrenchFontRenderer.INSTANCE.isReady();

                        // ── Name color ────────────────────────────────────────────────
                        // 0=Theme(GUI theme), 1=White, 2=Red, 3=Green, 4=Blue,
                        // 5=Yellow, 6=Orange, 7=Pink, 8=Cyan
                        final int[] NAME_COLORS = {
                            0, // placeholder
                            0xFFFFFFFF, 0xFFFF5555, 0xFF55FF55, 0xFF5555FF,
                            0xFFFFFF55, 0xFFFFAA00, 0xFFFF55FF, 0xFF55FFFF
                        };
                        int nameColorMode = this.nameColor.getValue();
                        int resolvedNameColor = nameColorMode == 0
                                ? (com.snipinko.SnipinkoConfig.theme.argb(0xFF) | 0xFF000000)
                                : NAME_COLORS[nameColorMode];

                        String color = ChatColors.formatColor(String.format("%s&f%s&r%s", distanceText, teamName, healText));
                        int width = ntSans    ? (int) com.snipinko.SansBoldFontRenderer.INSTANCE.getStringWidth(color)
                                  : ntPoppins ? (int) com.snipinko.TrenchFontRenderer.INSTANCE.getStringWidth(color)
                                  :             mc.fontRendererObj.getStringWidth(color);
                        float fontH = ntSans    ? com.snipinko.SansBoldFontRenderer.INSTANCE.getLineHeight()
                                    : ntPoppins ? com.snipinko.TrenchFontRenderer.INSTANCE.getLineHeight()
                                    :             mc.fontRendererObj.FONT_HEIGHT;

                        if (this.backgroundOpacity.getValue() > 0) {
                            Color textColor = !entity.isSneaking() && !entity.isInvisible()
                                    ? new Color(0.0F, 0.0F, 0.0F, (float) this.backgroundOpacity.getValue() / 100.0F)
                                    : new Color(0.33F, 0.0F, 0.33F, (float) this.backgroundOpacity.getValue() / 100.0F);
                            float bx = (float)(-width) / 2.0F - 1.0F;
                            float by = -fontH - 1.0F;
                            float bw = (float) width + 3.0F;
                            float bh = fontH + 1.0F;
                            RenderUtil.enableRenderState();
                            RoundedUtils.drawRoundedRect(bx, by, bw, bh, 1.5f, textColor.getRGB());
                            RenderUtil.disableRenderState();
                        }
                        GlStateManager.disableDepth();
                        if (ntSans) {
                            if (this.textGlow.getValue())
                                drawTextGlow(color, (float)(-width)/2.0F, -fontH, resolvedNameColor, false, true, mc, this.textGlowRadius.getValue());
                            com.snipinko.SansBoldFontRenderer.INSTANCE.drawString(
                                    color, (float)(-width) / 2.0F, -fontH,
                                    resolvedNameColor, 1.0f);
                        } else if (ntPoppins) {
                            // Force LINEAR filtering for crisp Poppins at 3D scales
                            org.lwjgl.opengl.GL11.glTexParameteri(
                                org.lwjgl.opengl.GL11.GL_TEXTURE_2D,
                                org.lwjgl.opengl.GL11.GL_TEXTURE_MAG_FILTER,
                                org.lwjgl.opengl.GL11.GL_LINEAR);
                            if (this.textGlow.getValue())
                                drawTextGlow(color, (float)(-width)/2.0F, -fontH, resolvedNameColor, true, false, mc, this.textGlowRadius.getValue());
                            com.snipinko.TrenchFontRenderer.INSTANCE.drawString(
                                    color, (float)(-width) / 2.0F, -fontH,
                                    resolvedNameColor, 1.0f);
                        } else {
                            if (com.snipinko.SnipinkoConfig.nameTagsTextGlow)
                                drawTextGlow(color, (float)(-width)/2.0F, -fontH, resolvedNameColor, false, false, mc, this.textGlowRadius.getValue());
                            mc.fontRendererObj.drawString(
                                    color,
                                    (float)(-width) / 2.0F,
                                    -fontH,
                                    resolvedNameColor,
                                    false);
                        }
                        GlStateManager.enableDepth();
                        if (entity instanceof EntityPlayer) {
                            int height = (int) fontH + 2;
                            if (this.armor.getValue()) {
                                ArrayList<ItemStack> renderingItems = new ArrayList<>();
                                for (int i = 4; i >= 0; i--) {
                                    ItemStack itemStack;
                                    if (i == 0) {
                                        itemStack = ((EntityPlayer) entity).getHeldItem();
                                    } else {
                                        itemStack = ((EntityPlayer) entity).inventory.armorInventory[i - 1];
                                    }
                                    if (itemStack != null) {
                                        renderingItems.add(itemStack);
                                    }
                                }
                                if (!renderingItems.isEmpty()) {
                                    int offset = renderingItems.size() * -8;
                                    for (int i = 0; i < renderingItems.size(); i++) {
                                        RenderUtil.renderItemInGUI(renderingItems.get(i), offset + i * 16, -height - 16);
                                    }
                                    height += 16;
                                }
                            }
                            if (this.effects.getValue()) {
                                List<PotionEffect> effects = ((EntityPlayer) entity)
                                        .getActivePotionEffects()
                                        .stream()
                                        .filter(potionEffect -> Potion.potionTypes[potionEffect.getPotionID()].hasStatusIcon())
                                        .collect(Collectors.toList());
                                if (!effects.isEmpty()) {
                                    GlStateManager.pushMatrix();
                                    GlStateManager.scale(0.5F, 0.5F, 1.0F);
                                    int offset = effects.size() * -9;
                                    for (int i = 0; i < effects.size(); i++) {
                                        RenderUtil.renderPotionEffect(effects.get(i), offset + i * 18, -(height * 2) - 18);
                                    }
                                    GlStateManager.popMatrix();
                                }
                            }
                            if (TeamUtil.isFriend((EntityPlayer) entity)) {
                                RenderUtil.enableRenderState();
                                float x1 = (float) (-width) / 2.0F - 1.0F;
                                view = -fontH - 1.0F;
                                float y1 = (float) width / 2.0F + 1.0F;
                                float offset = 0.0F;
                                int friendColor = Myau.friendManager.getColor().getRGB();
                                RenderUtil.drawOutlineRect(x1, view, y1, offset, 1.5F, 0, friendColor);
                                RenderUtil.disableRenderState();
                            } else if (TeamUtil.isTarget((EntityPlayer) entity)) {
                                RenderUtil.enableRenderState();
                                float x1 = (float) (-width) / 2.0F - 1.0F;
                                view = -fontH - 1.0F;
                                float y1 = (float) width / 2.0F + 1.0F;
                                float offset = 0.0F;
                                int targetColor = Myau.targetManager.getColor().getRGB();
                                RenderUtil.drawOutlineRect(x1, view, y1, offset, 1.5F, 0, targetColor);
                                RenderUtil.disableRenderState();
                            }
                        }
                        GlStateManager.popMatrix();
                    }
                }
            }
        }
    }

    // ── Text glow helper (same 3-pass 8-direction technique as ArrayListOverlay) ──
    private static void drawTextGlow(String text, float x, float y, int color,
                                      boolean trench, boolean sans, net.minecraft.client.Minecraft mc, float radius) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        float baseOff = Math.max(0.3f, radius / 8f);
        float[] offMul  = { 1.0f, 1.8f, 2.8f };
        int[]   alphas  = { 60, 38, 20 };
        for (int p = 0; p < 3; p++) {
            int gc = (alphas[p] << 24) | (r << 16) | (g << 8) | b;
            float off = baseOff * offMul[p];
            float[] dx = { off, -off,  0,    0,    off, -off,  off, -off };
            float[] dy = {   0,    0, off, -off,   off, -off, -off,  off };
            for (int d = 0; d < 8; d++) {
                if (sans) com.snipinko.SansBoldFontRenderer.INSTANCE.drawString(text, x+dx[d], y+dy[d], gc, 1.0f);
                else if (trench) com.snipinko.TrenchFontRenderer.INSTANCE.drawString(text, x+dx[d], y+dy[d], gc, 1.0f);
                else mc.fontRendererObj.drawString(text, (int)(x+dx[d]), (int)(y+dy[d]), gc, false);
            }
        }
    }
}
