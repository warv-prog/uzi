// not rat bro XD
package com.snipinko;

import myau.Myau;
import myau.module.Module;
import myau.module.modules.*;
import myau.property.Property;
import myau.property.properties.*;
import myau.util.RoundedUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.Locale;

public class GuiSnipinko extends GuiScreen {

    private static final int PANEL_W = 110;
    private static final int TITLE_H = 14;
    private static final int ROW_H   = 14;
    private static final int PROP_H  = 11;
    private static final int PAD     = 4;

    private final List<ModPanel> panels = new ArrayList<>();
    // ── Text property typing state ─────────────────────────────────────────
    private myau.property.properties.TextProperty typingProp = null;
    private String typingBuffer = "";
    private long   typingCursorBlink = 0;
    private VisualPanel visuals;
    private Object draggingObj;
    private int dragOffX, dragOffY;
    private final Map<ModPanel, Integer> scrollMap = new HashMap<>();
    private int visualScroll = 0;  // Visuals panel scroll offset (in rows)

    
    private Runnable heldAction = null;
    private long heldSince = 0;
    private long lastRepeat = 0;

    // ── Search bar ────────────────────────────────────────────────────────────
    private static final int SEARCH_H   = 16;
    private String  searchText   = "";
    private boolean searchActive = false;
    private final Map<String, Long> highlightTime = new HashMap<>();
    private static final long HIGHLIGHT_MS = 5000L;

    public GuiSnipinko() {
        buildPanels();
    }

    

    private static boolean usePoppins() {
        return "poppins".equals(SnipinkoConfig.guiFont) && TrenchFontRenderer.INSTANCE.isReady();
    }
    private static boolean useSansBold() {
        return "sans-bold".equals(SnipinkoConfig.guiFont) && SansBoldFontRenderer.INSTANCE.isReady();
    }

    
    private static boolean useSettingsPoppins() {
        return "poppins".equals(SnipinkoConfig.settingsFont) && TrenchFontRenderer.INSTANCE.isReady();
    }
    private static boolean useSettingsSans() {
        return "sans-bold".equals(SnipinkoConfig.settingsFont) && SansBoldFontRenderer.INSTANCE.isReady();
    }

    private void drawStr(String t, float x, float y, int c) {
        if      (usePoppins())   TrenchFontRenderer.INSTANCE.drawString(t, x, y - 3f, c, 0.55f);
        else if (useSansBold())  SansBoldFontRenderer.INSTANCE.drawString(t, x, y - 3f, c, 0.55f);
        else                     fontRendererObj.drawStringWithShadow(t, x, y, c);
    }

    private int strW(String t) {
        if (usePoppins())   return (int)(TrenchFontRenderer.INSTANCE.getStringWidth(t) * 0.55f);
        if (useSansBold()) return (int)(SansBoldFontRenderer.INSTANCE.getStringWidth(t) * 0.55f);
        return fontRendererObj.getStringWidth(t);
    }

    
    private void drawSym(String t, float x, float y, int c) {
        fontRendererObj.drawStringWithShadow(t, x, y, c);
    }

    
    private static String stripMcCodes(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == '\u00a7' && i + 1 < s.length()) { i++; continue; }
            sb.append(s.charAt(i));
        }
        return sb.toString();
    }

    
    private static int mcCodeToArgb(char c) {
        switch (c) {
            case 'a': return 0xFF55FF55;
            case 'c': return 0xFFFF5555;
            case 'e': return 0xFFFFFF55;
            case 'f': return 0xFFFFFFFF;
            case '7': return 0xFFAAAAAA;
            case '6': return 0xFFFFAA00;
            case '9': return 0xFF5555FF;
            case 'b': return 0xFF55FFFF;
            default:   return 0xFFFFFFFF;
        }
    }

    
    
    private void drawStrSmall(String t, float x, float y, int c) {
        if (useSettingsPoppins() || useSettingsSans()) {
            String stripped = stripMcCodes(t);
            int drawColor = c;
            if (c == -1 && t.length() >= 2 && t.charAt(0) == '\u00a7') {
                drawColor = mcCodeToArgb(t.charAt(1));
                stripped  = stripMcCodes(t);
            } else if (c == -1) {
                // keep §codes — MC font will handle them
                stripped = t;
                drawColor = 0xFFFFFFFF;
            }
            if (useSettingsPoppins())
                TrenchFontRenderer.INSTANCE.drawString(stripped, x, y - 3f, drawColor, 0.52f);
            else
                SansBoldFontRenderer.INSTANCE.drawString(stripped, x, y - 3f, drawColor, 0.52f);
        } else {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, 0);
            GlStateManager.scale(0.8f, 0.8f, 1f);
            if (c == -1) {
                // Let MC §codes control color
                fontRendererObj.drawStringWithShadow(t, 0, 0, 0xFFFFFFFF);
            } else {
                // Explicit color: strip §codes so they can't override it
                fontRendererObj.drawStringWithShadow(stripMcCodes(t), 0, 0, c);
            }
            GlStateManager.popMatrix();
            GlStateManager.resetColor();
        }
    }

    private int strWSmall(String t) {
        
        if (useSettingsPoppins()) return (int)(TrenchFontRenderer.INSTANCE.getStringWidth(stripMcCodes(t)) * 0.52f);
        if (useSettingsSans())   return (int)(SansBoldFontRenderer.INSTANCE.getStringWidth(stripMcCodes(t)) * 0.52f);
        return (int)(fontRendererObj.getStringWidth(t) * 0.8f);
    }

    

    private void buildPanels() {
        panels.clear();
        Comparator<Module> alpha = Comparator.comparing(m -> m.getName().toLowerCase());

        panels.add(mp("Combat", alpha,
            AimAssist.class, AutoClicker.class, BackTrack.class, BlockHit.class,
            HitSelect.class, KillAura.class, LagRange.class, NoHitDelay.class,
            Reach.class, TargetStrafe.class, TriggerBot.class, Velocity.class, Wtap.class,
            AntiFireball.class));

        panels.add(mp("Movement", alpha,
            AntiVoid.class, Blink.class, Eagle.class, Fly.class, Jesus.class,
            KeepSprint.class, NoFall.class, NoJumpDelay.class, NoSlow.class,
            SafeWalk.class, Speed.class, Sprint.class,
            myau.module.modules.Timer.class));

        panels.add(mp("Renders", alpha,
            BedESP.class, BreakProgress.class, Chams.class, ChestESP.class, ESP.class,
            FullBright.class, Indicators.class, ItemESP.class,
            NameTags.class, NoHurtCam.class, Trajectories.class));

        panels.add(mp("Player", alpha,
            AutoHeal.class, AutoRod.class, AutoSwap.class, AutoTool.class, ChestStealer.class,
            FakeLag.class, FastPlace.class, GhostHand.class, InvManager.class,
            InvWalk.class, Scaffold.class, SpeedMine.class));

        panels.add(mp("Misc", alpha,
            BedNuker.class, BedTracker.class, ClientSpoofer.class,
            NickHider.class, NoRotate.class, ScoreboardEdit.class));

        for (ModPanel p : panels)
            if (SnipinkoConfig.panelOpen.contains(p.name)) p.open = true;

        visuals = buildVisualsPanel();
        if (SnipinkoConfig.panelOpen.contains("Visuals")) visuals.open = true;
    }

    @SuppressWarnings("unchecked")
    private ModPanel mp(String name, Comparator<Module> sort, Class<? extends Module>... cls) {
        List<Module> list = new ArrayList<>();
        for (Class<? extends Module> c : cls) {
            Module m = Myau.moduleManager.getModule(c);
            if (m != null) list.add(m);
        }
        list.sort(sort);
        return new ModPanel(name, list, pos(name));
    }

    private VisualPanel buildVisualsPanel() {
        VisualPanel vp = new VisualPanel(pos("Visuals"));

        
        VisualItem al = new VisualItem("ArrayList",
            () -> SnipinkoConfig.arrayListEnabled,
            on -> SnipinkoConfig.arrayListEnabled = on);
        al.addArrowProp("BG",
            () -> { switch(SnipinkoConfig.arrayListBg) { case "blur": return "Blur"; case "none": return "None"; default: return "Full"; } },
            () -> { switch(SnipinkoConfig.arrayListBg) { case "full": SnipinkoConfig.arrayListBg="blur"; break; case "blur": SnipinkoConfig.arrayListBg="none"; break; default: SnipinkoConfig.arrayListBg="full"; break; } },
            () -> { switch(SnipinkoConfig.arrayListBg) { case "full": SnipinkoConfig.arrayListBg="none"; break; case "blur": SnipinkoConfig.arrayListBg="full"; break; default: SnipinkoConfig.arrayListBg="blur"; break; } });
        al.addSizeProp("Size",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.arrayListScale),
            () -> SnipinkoConfig.arrayListScale = Math.min(3.0f, SnipinkoConfig.arrayListScale + 0.1f),
            () -> SnipinkoConfig.arrayListScale = Math.max(0.1f, SnipinkoConfig.arrayListScale - 0.1f));
        al.addArrowProp("Direction",
            () -> "up".equals(SnipinkoConfig.arrayListDirection) ? "Up" : "Down",
            () -> SnipinkoConfig.arrayListDirection = "up".equals(SnipinkoConfig.arrayListDirection) ? "down" : "up",
            () -> SnipinkoConfig.arrayListDirection = "up".equals(SnipinkoConfig.arrayListDirection) ? "down" : "up");
        al.addArrowProp("Font",
            () -> { switch(SnipinkoConfig.arrayListFont) { case "trench": return "Trench"; case "sans-bold": return "SansBold"; default: return "MC"; } },
            () -> { switch(SnipinkoConfig.arrayListFont) { case "mc": SnipinkoConfig.arrayListFont = "trench"; break; case "trench": SnipinkoConfig.arrayListFont = "sans-bold"; break; default: SnipinkoConfig.arrayListFont = "mc"; break; } },
            () -> { switch(SnipinkoConfig.arrayListFont) { case "mc": SnipinkoConfig.arrayListFont = "sans-bold"; break; case "sans-bold": SnipinkoConfig.arrayListFont = "trench"; break; default: SnipinkoConfig.arrayListFont = "mc"; break; } });
        al.addProp("Outline",
            () -> SnipinkoConfig.arrayListOutline ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.arrayListOutline = !SnipinkoConfig.arrayListOutline);
        al.addProp("ModuleColor",
            () -> SnipinkoConfig.arrayListModuleColor ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.arrayListModuleColor = !SnipinkoConfig.arrayListModuleColor);
        al.addCondArrowProp("MC Color",
            () -> com.snipinko.ArrayListOverlay.modulePaletteName(SnipinkoConfig.arrayListModuleColorIdx),
            () -> SnipinkoConfig.arrayListModuleColorIdx = (SnipinkoConfig.arrayListModuleColorIdx + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1),
            () -> SnipinkoConfig.arrayListModuleColorIdx = (SnipinkoConfig.arrayListModuleColorIdx - 1 + com.snipinko.ArrayListOverlay.PALETTE.length + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1),
            () -> SnipinkoConfig.arrayListModuleColor);
        al.addProp("Suffixes",
            () -> SnipinkoConfig.arrayListSuffixes ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.arrayListSuffixes = !SnipinkoConfig.arrayListSuffixes);
        al.addProp("Glow",
            () -> SnipinkoConfig.arrayListTextGlow ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.arrayListTextGlow = !SnipinkoConfig.arrayListTextGlow);
        al.addCondSizeProp("GlowRadius",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.arrayListGlowRadius),
            () -> SnipinkoConfig.arrayListGlowRadius = Math.min(20.0f, Math.round((SnipinkoConfig.arrayListGlowRadius + 0.5f)*10f)/10f),
            () -> SnipinkoConfig.arrayListGlowRadius = Math.max(1.0f,  Math.round((SnipinkoConfig.arrayListGlowRadius - 0.5f)*10f)/10f),
            () -> SnipinkoConfig.arrayListTextGlow);
        al.addCondArrowProp("SufColor",
            () -> com.snipinko.ArrayListOverlay.modulePaletteName(SnipinkoConfig.arrayListSufColorIdx),
            () -> SnipinkoConfig.arrayListSufColorIdx = (SnipinkoConfig.arrayListSufColorIdx + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1),
            () -> SnipinkoConfig.arrayListSufColorIdx = (SnipinkoConfig.arrayListSufColorIdx - 1 + com.snipinko.ArrayListOverlay.PALETTE.length + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1),
            () -> SnipinkoConfig.arrayListSuffixes);
        al.addProp("Fade",
            () -> SnipinkoConfig.arrayListFade ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.arrayListFade = !SnipinkoConfig.arrayListFade);
        al.addCondSizeProp("Speed",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.arrayListFadeSpeed),
            () -> SnipinkoConfig.arrayListFadeSpeed = Math.min(10.0f, Math.round((SnipinkoConfig.arrayListFadeSpeed + 0.1f)*10f)/10f),
            () -> SnipinkoConfig.arrayListFadeSpeed = Math.max(0.1f,  Math.round((SnipinkoConfig.arrayListFadeSpeed - 0.1f)*10f)/10f),
            () -> SnipinkoConfig.arrayListFade);
        al.addCondArrowProp("2ndColor",
            () -> com.snipinko.ArrayListOverlay.secondPaletteName(SnipinkoConfig.arrayListFade2ndColorIdx),
            () -> SnipinkoConfig.arrayListFade2ndColorIdx = (SnipinkoConfig.arrayListFade2ndColorIdx + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1),
            () -> SnipinkoConfig.arrayListFade2ndColorIdx = (SnipinkoConfig.arrayListFade2ndColorIdx - 1 + com.snipinko.ArrayListOverlay.PALETTE.length + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1),
            () -> SnipinkoConfig.arrayListFade);
        vp.items.add(al);

        // ESP settings moved to Renders panel (native module Properties)

        
        VisualItem gui = new VisualItem("GUI", () -> true, on -> {});
        gui.alwaysOn = true;
        gui.addArrowProp("Theme",
            () -> SnipinkoConfig.theme.displayName,
            () -> { SnipinkoTheme[] ts = SnipinkoTheme.values(); SnipinkoConfig.theme = ts[(SnipinkoConfig.theme.ordinal()+1)%ts.length]; },
            () -> { SnipinkoTheme[] ts = SnipinkoTheme.values(); SnipinkoConfig.theme = ts[(SnipinkoConfig.theme.ordinal()+ts.length-1)%ts.length]; });
        gui.addArrowProp("Font",
            () -> { switch(SnipinkoConfig.guiFont) { case "poppins": return "Poppins"; case "sans-bold": return "SansBold"; default: return "MC"; } },
            () -> { switch(SnipinkoConfig.guiFont) { case "none": SnipinkoConfig.guiFont = "poppins"; break; case "poppins": SnipinkoConfig.guiFont = "sans-bold"; break; default: SnipinkoConfig.guiFont = "none"; break; } },
            () -> { switch(SnipinkoConfig.guiFont) { case "none": SnipinkoConfig.guiFont = "sans-bold"; break; case "sans-bold": SnipinkoConfig.guiFont = "poppins"; break; default: SnipinkoConfig.guiFont = "none"; break; } });
        gui.addArrowProp("Settings-Font",
            () -> { switch(SnipinkoConfig.settingsFont) { case "poppins": return "Poppins"; case "sans-bold": return "Sans"; default: return "MC"; } },
            () -> { switch(SnipinkoConfig.settingsFont) { case "mc": SnipinkoConfig.settingsFont = "poppins"; break; case "poppins": SnipinkoConfig.settingsFont = "sans-bold"; break; default: SnipinkoConfig.settingsFont = "mc"; break; } },
            () -> { switch(SnipinkoConfig.settingsFont) { case "mc": SnipinkoConfig.settingsFont = "sans-bold"; break; case "sans-bold": SnipinkoConfig.settingsFont = "poppins"; break; default: SnipinkoConfig.settingsFont = "mc"; break; } });
        gui.addProp("Key",
            () -> SnipinkoConfig.boundKey,
            () -> {});
        gui.addProp("PanelOutline",
            () -> SnipinkoConfig.guiPanelOutline ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.guiPanelOutline = !SnipinkoConfig.guiPanelOutline);
        gui.addProp("PanelGlow",
            () -> SnipinkoConfig.guiPanelGlow ? "\u00a7aON" : "\u00a7cOFF",
            () -> { SnipinkoConfig.guiPanelGlow = !SnipinkoConfig.guiPanelGlow; SnipinkoConfig.save(); });
        gui.addCondSizeProp("GlowRadius",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.guiPanelGlowRadius),
            () -> { SnipinkoConfig.guiPanelGlowRadius = Math.min(30.0f, Math.round((SnipinkoConfig.guiPanelGlowRadius + 1.0f)*10f)/10f); SnipinkoConfig.save(); },
            () -> { SnipinkoConfig.guiPanelGlowRadius = Math.max(2.0f,  Math.round((SnipinkoConfig.guiPanelGlowRadius - 1.0f)*10f)/10f); SnipinkoConfig.save(); },
            () -> SnipinkoConfig.guiPanelGlow);
        gui.addCondProp("PanelShadow",
            () -> SnipinkoConfig.guiPanelShadow ? "\u00a7aON" : "\u00a7cOFF",
            () -> { SnipinkoConfig.guiPanelShadow = !SnipinkoConfig.guiPanelShadow; SnipinkoConfig.save(); },
            () -> true);
        gui.addArrowProp("Style",
            () -> { switch(SnipinkoConfig.guiStyle) { case "glass": return "Glass"; default: return "Black"; } },
            () -> { if ("black".equals(SnipinkoConfig.guiStyle)) SnipinkoConfig.guiStyle = "glass"; else SnipinkoConfig.guiStyle = "black"; SnipinkoConfig.save(); },
            () -> { if ("glass".equals(SnipinkoConfig.guiStyle)) SnipinkoConfig.guiStyle = "black"; else SnipinkoConfig.guiStyle = "glass"; SnipinkoConfig.save(); });
        gui.addSizeProp("Opacity",
            () -> String.valueOf(SnipinkoConfig.guiOpacity),
            () -> SnipinkoConfig.guiOpacity = Math.min(255, SnipinkoConfig.guiOpacity + 5),
            () -> SnipinkoConfig.guiOpacity = Math.max(0,   SnipinkoConfig.guiOpacity - 5));
        gui.addArrowProp("Settings Color",
            () -> com.snipinko.ArrayListOverlay.modulePaletteName(SnipinkoConfig.settingsColorIdx),
            () -> SnipinkoConfig.settingsColorIdx = (SnipinkoConfig.settingsColorIdx + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1),
            () -> SnipinkoConfig.settingsColorIdx = (SnipinkoConfig.settingsColorIdx - 1 + com.snipinko.ArrayListOverlay.PALETTE.length + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1));
        vp.items.add(gui);

        
        VisualItem thud = new VisualItem("TargetHUD",
            () -> SnipinkoConfig.targetHudEnabled,
            on -> SnipinkoConfig.targetHudEnabled = on);
        thud.addArrowProp("Style",
            () -> capitalize(SnipinkoConfig.targetHudStyle),
            () -> {
                String[] styles = {"uzi", "myau", "raven", "acrimony"};
                String cur = SnipinkoConfig.targetHudStyle;
                for (int i = 0; i < styles.length; i++)
                    if (styles[i].equals(cur)) { SnipinkoConfig.targetHudStyle = styles[(i+1)%styles.length]; return; }
                SnipinkoConfig.targetHudStyle = styles[0];
            },
            () -> {
                String[] styles = {"uzi", "myau", "raven", "acrimony"};
                String cur = SnipinkoConfig.targetHudStyle;
                for (int i = 0; i < styles.length; i++)
                    if (styles[i].equals(cur)) { SnipinkoConfig.targetHudStyle = styles[(i+styles.length-1)%styles.length]; return; }
                SnipinkoConfig.targetHudStyle = styles[styles.length-1];
            });
        thud.addSizeProp("Scale",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.targetHudScale),
            () -> SnipinkoConfig.targetHudScale = Math.min(2.0f, SnipinkoConfig.targetHudScale + 0.1f),
            () -> SnipinkoConfig.targetHudScale = Math.max(0.5f, SnipinkoConfig.targetHudScale - 0.1f));
        thud.addArrowProp("AnimIN",
            () -> capitalize(SnipinkoConfig.targetHudAnimIn),
            () -> SnipinkoConfig.targetHudAnimIn  = nextAnim(SnipinkoConfig.targetHudAnimIn),
            () -> SnipinkoConfig.targetHudAnimIn  = prevAnim(SnipinkoConfig.targetHudAnimIn));
        thud.addArrowProp("AnimOUT",
            () -> capitalize(SnipinkoConfig.targetHudAnimOut),
            () -> SnipinkoConfig.targetHudAnimOut = nextAnim(SnipinkoConfig.targetHudAnimOut),
            () -> SnipinkoConfig.targetHudAnimOut = prevAnim(SnipinkoConfig.targetHudAnimOut));
        thud.addSizeProp("Delay",
            () -> String.format(Locale.US, "%.1fs", SnipinkoConfig.targetHudAnimDelay),
            () -> SnipinkoConfig.targetHudAnimDelay = Math.min(2.0f, Math.round((SnipinkoConfig.targetHudAnimDelay + 0.1f)*10f)/10f),
            () -> SnipinkoConfig.targetHudAnimDelay = Math.max(0.05f, Math.round((SnipinkoConfig.targetHudAnimDelay - 0.1f)*10f)/10f));
        thud.addArrowProp("Font",
            () -> "sans".equals(SnipinkoConfig.targetHudFont) ? "Sans" : "MC",
            () -> { SnipinkoConfig.targetHudFont = "sans".equals(SnipinkoConfig.targetHudFont) ? "mc" : "sans"; SnipinkoConfig.save(); },
            () -> { SnipinkoConfig.targetHudFont = "sans".equals(SnipinkoConfig.targetHudFont) ? "mc" : "sans"; SnipinkoConfig.save(); });
        vp.items.add(thud);

        
        VisualItem bo = new VisualItem("BlockOutline",
            () -> { Module m = Myau.moduleManager.getModule(myau.module.modules.BlockOutline.class); return m != null && m.isEnabled(); },
            on  -> { Module m = Myau.moduleManager.getModule(myau.module.modules.BlockOutline.class); if (m != null) m.setEnabled(on); });
        
        bo.addArrowProp("Color",
            () -> SnipinkoConfig.blockOutlineUseTheme ? "Theme" : OUTLINE_COLOR_NAMES[findColorIdx(SnipinkoConfig.blockOutlineColor)],
            () -> { 
                if (SnipinkoConfig.blockOutlineUseTheme) { SnipinkoConfig.blockOutlineUseTheme = false; SnipinkoConfig.blockOutlineColor = OUTLINE_COLORS[0]; }
                else { int i = findColorIdx(SnipinkoConfig.blockOutlineColor); if (i + 1 >= OUTLINE_COLORS.length) SnipinkoConfig.blockOutlineUseTheme = true; else SnipinkoConfig.blockOutlineColor = OUTLINE_COLORS[i+1]; }
            },
            () -> { 
                if (SnipinkoConfig.blockOutlineUseTheme) { SnipinkoConfig.blockOutlineUseTheme = false; SnipinkoConfig.blockOutlineColor = OUTLINE_COLORS[OUTLINE_COLORS.length-1]; }
                else { int i = findColorIdx(SnipinkoConfig.blockOutlineColor); if (i <= 0) SnipinkoConfig.blockOutlineUseTheme = true; else SnipinkoConfig.blockOutlineColor = OUTLINE_COLORS[i-1]; }
            });
        bo.addProp("OnlyScaffold",
            () -> SnipinkoConfig.blockOutlineOnlyScaffold ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.blockOutlineOnlyScaffold = !SnipinkoConfig.blockOutlineOnlyScaffold);
        bo.addArrowProp("Style",
            () -> "fill".equals(SnipinkoConfig.blockOutlineRenderStyle) ? "Fill" : "Outline",
            () -> SnipinkoConfig.blockOutlineRenderStyle = "fill".equals(SnipinkoConfig.blockOutlineRenderStyle) ? "outline" : "fill",
            () -> SnipinkoConfig.blockOutlineRenderStyle = "fill".equals(SnipinkoConfig.blockOutlineRenderStyle) ? "outline" : "fill");
        bo.addSizeProp("Opacity",
            () -> String.valueOf(SnipinkoConfig.blockOutlineOpacity),
            () -> SnipinkoConfig.blockOutlineOpacity = Math.min(255, SnipinkoConfig.blockOutlineOpacity + 5),
            () -> SnipinkoConfig.blockOutlineOpacity = Math.max(0,   SnipinkoConfig.blockOutlineOpacity - 5));
        bo.addSizeProp("Fadeout",
            () -> String.format(Locale.US, "%.2fs", SnipinkoConfig.blockOutlineFadeMs),
            () -> SnipinkoConfig.blockOutlineFadeMs = Math.min(2.0f, Math.round((SnipinkoConfig.blockOutlineFadeMs + 0.05f) * 100f) / 100f),
            () -> SnipinkoConfig.blockOutlineFadeMs = Math.max(0.05f, Math.round((SnipinkoConfig.blockOutlineFadeMs - 0.05f) * 100f) / 100f));
        vp.items.add(bo);

        
        VisualItem wm = new VisualItem("Watermark",
            () -> SnipinkoConfig.watermarkEnabled,
            on  -> SnipinkoConfig.watermarkEnabled = on);
        wm.addArrowProp("Style",
            () -> "logo".equals(SnipinkoConfig.watermarkStyle) ? "Logo" : "Text",
            () -> SnipinkoConfig.watermarkStyle = "logo".equals(SnipinkoConfig.watermarkStyle) ? "text" : "logo",
            () -> SnipinkoConfig.watermarkStyle = "logo".equals(SnipinkoConfig.watermarkStyle) ? "text" : "logo");
        wm.addArrowProp("Color",
            () -> SnipinkoConfig.watermarkUseTheme ? "Theme" : OUTLINE_COLOR_NAMES[findColorIdx(SnipinkoConfig.watermarkColor)],
            () -> { 
                if (SnipinkoConfig.watermarkUseTheme) { SnipinkoConfig.watermarkUseTheme = false; SnipinkoConfig.watermarkColor = OUTLINE_COLORS[0]; }
                else { int i = findColorIdx(SnipinkoConfig.watermarkColor); if (i + 1 >= OUTLINE_COLORS.length) SnipinkoConfig.watermarkUseTheme = true; else SnipinkoConfig.watermarkColor = OUTLINE_COLORS[i+1]; }
            },
            () -> { 
                if (SnipinkoConfig.watermarkUseTheme) { SnipinkoConfig.watermarkUseTheme = false; SnipinkoConfig.watermarkColor = OUTLINE_COLORS[OUTLINE_COLORS.length-1]; }
                else { int i = findColorIdx(SnipinkoConfig.watermarkColor); if (i <= 0) SnipinkoConfig.watermarkUseTheme = true; else SnipinkoConfig.watermarkColor = OUTLINE_COLORS[i-1]; }
            });
        wm.addCondSizeProp("Size +/-10%",
            () -> String.format(Locale.US, "%.0f%%", SnipinkoConfig.watermarkSize * 100f),
            () -> SnipinkoConfig.watermarkSize = Math.min(4.0f, (float)Math.round(SnipinkoConfig.watermarkSize * 1.10f * 10f) / 10f),
            () -> SnipinkoConfig.watermarkSize = Math.max(0.1f, (float)Math.round(SnipinkoConfig.watermarkSize * 0.90f * 10f) / 10f),
            () -> !"logo".equals(SnipinkoConfig.watermarkStyle));
        wm.addProp("Reset Pos",
            () -> "\u00a77(4, 4)",
            () -> { SnipinkoConfig.watermarkX = 4; SnipinkoConfig.watermarkY = 4; SnipinkoConfig.save(); });
        wm.addCondSizeProp("Logo Size",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.logoSize),
            () -> SnipinkoConfig.logoSize = Math.min(4.0f, Math.round((SnipinkoConfig.logoSize + 0.1f)*10f)/10f),
            () -> SnipinkoConfig.logoSize = Math.max(0.1f, Math.round((SnipinkoConfig.logoSize - 0.1f)*10f)/10f),
            () -> "logo".equals(SnipinkoConfig.watermarkStyle));
        wm.addCondSizeProp("Logo Opacity",
            () -> String.valueOf(SnipinkoConfig.logoOpacity),
            () -> SnipinkoConfig.logoOpacity = Math.min(255, SnipinkoConfig.logoOpacity + 5),
            () -> SnipinkoConfig.logoOpacity = Math.max(0,   SnipinkoConfig.logoOpacity - 5),
            () -> "logo".equals(SnipinkoConfig.watermarkStyle));
        wm.addCondProp("Client",
            () -> SnipinkoConfig.watermarkShowClient ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.watermarkShowClient = !SnipinkoConfig.watermarkShowClient,
            () -> !"logo".equals(SnipinkoConfig.watermarkStyle));
        wm.addCondSizeProp("Thickness",
            () -> String.valueOf(SnipinkoConfig.watermarkThickness),
            () -> SnipinkoConfig.watermarkThickness = Math.min(4, SnipinkoConfig.watermarkThickness + 1),
            () -> SnipinkoConfig.watermarkThickness = Math.max(1, SnipinkoConfig.watermarkThickness - 1),
            () -> !"logo".equals(SnipinkoConfig.watermarkStyle));
        wm.addArrowProp("BG",
            () -> { switch(SnipinkoConfig.watermarkBg) { case "full": return "Full"; case "blur": return "Blur"; default: return "None"; } },
            () -> { switch(SnipinkoConfig.watermarkBg) { case "none": SnipinkoConfig.watermarkBg="full"; break; case "full": SnipinkoConfig.watermarkBg="blur"; break; default: SnipinkoConfig.watermarkBg="none"; break; } },
            () -> { switch(SnipinkoConfig.watermarkBg) { case "none": SnipinkoConfig.watermarkBg="blur"; break; case "blur": SnipinkoConfig.watermarkBg="full"; break; default: SnipinkoConfig.watermarkBg="none"; break; } });
        wm.addProp("Outline",
            () -> SnipinkoConfig.watermarkOutline ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.watermarkOutline = !SnipinkoConfig.watermarkOutline);
        wm.addProp("Glow",
            () -> SnipinkoConfig.watermarkTextGlow ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.watermarkTextGlow = !SnipinkoConfig.watermarkTextGlow);
        wm.addCondSizeProp("GlowRadius",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.watermarkGlowRadius),
            () -> SnipinkoConfig.watermarkGlowRadius = Math.min(20.0f, Math.round((SnipinkoConfig.watermarkGlowRadius + 0.5f)*10f)/10f),
            () -> SnipinkoConfig.watermarkGlowRadius = Math.max(1.0f,  Math.round((SnipinkoConfig.watermarkGlowRadius - 0.5f)*10f)/10f),
            () -> SnipinkoConfig.watermarkTextGlow);
        wm.addCondProp("Lowercase",
            () -> SnipinkoConfig.watermarkLowercase ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.watermarkLowercase = !SnipinkoConfig.watermarkLowercase,
            () -> !"logo".equals(SnipinkoConfig.watermarkStyle));
        wm.addProp("Fade",
            () -> SnipinkoConfig.watermarkFade ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.watermarkFade = !SnipinkoConfig.watermarkFade);
        wm.addCondSizeProp("Speed",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.watermarkFadeSpeed),
            () -> SnipinkoConfig.watermarkFadeSpeed = Math.min(10.0f, Math.round((SnipinkoConfig.watermarkFadeSpeed + 0.1f)*10f)/10f),
            () -> SnipinkoConfig.watermarkFadeSpeed = Math.max(0.1f,  Math.round((SnipinkoConfig.watermarkFadeSpeed - 0.1f)*10f)/10f),
            () -> SnipinkoConfig.watermarkFade);
        wm.addCondArrowProp("2ndColor",
            () -> com.snipinko.ArrayListOverlay.secondPaletteName(SnipinkoConfig.watermarkFade2ndColorIdx),
            () -> SnipinkoConfig.watermarkFade2ndColorIdx = (SnipinkoConfig.watermarkFade2ndColorIdx + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1),
            () -> SnipinkoConfig.watermarkFade2ndColorIdx = (SnipinkoConfig.watermarkFade2ndColorIdx - 1 + com.snipinko.ArrayListOverlay.PALETTE.length + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1),
            () -> SnipinkoConfig.watermarkFade);
        vp.items.add(wm);

        
        VisualItem sc = new VisualItem("ScaffoldBlocks",
            () -> SnipinkoConfig.scaffoldBlocksEnabled,
            on  -> SnipinkoConfig.scaffoldBlocksEnabled = on);
        sc.addProp("Outline",
            () -> SnipinkoConfig.scaffoldBlocksOutline   ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.scaffoldBlocksOutline   = !SnipinkoConfig.scaffoldBlocksOutline);
        sc.addProp("BG",
            () -> SnipinkoConfig.scaffoldBlocksBg ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.scaffoldBlocksBg = !SnipinkoConfig.scaffoldBlocksBg);
        sc.addProp("Inventory",
            () -> SnipinkoConfig.scaffoldBlocksInventory ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.scaffoldBlocksInventory = !SnipinkoConfig.scaffoldBlocksInventory);
        sc.addProp("Hotbar",
            () -> SnipinkoConfig.scaffoldBlocksHotbar ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.scaffoldBlocksHotbar = !SnipinkoConfig.scaffoldBlocksHotbar);
        sc.addArrowProp("Font",
            () -> { switch(SnipinkoConfig.scaffoldBlocksFont) { case "poppins": return "Poppins"; case "sans": return "Sans"; default: return "MC"; } },
            () -> { switch(SnipinkoConfig.scaffoldBlocksFont) { case "mc": SnipinkoConfig.scaffoldBlocksFont = "poppins"; break; case "poppins": SnipinkoConfig.scaffoldBlocksFont = "sans"; break; default: SnipinkoConfig.scaffoldBlocksFont = "mc"; break; } },
            () -> { switch(SnipinkoConfig.scaffoldBlocksFont) { case "mc": SnipinkoConfig.scaffoldBlocksFont = "sans"; break; case "sans": SnipinkoConfig.scaffoldBlocksFont = "poppins"; break; default: SnipinkoConfig.scaffoldBlocksFont = "mc"; break; } });
        sc.addSizeProp("Size",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.scaffoldBlocksSize),
            () -> SnipinkoConfig.scaffoldBlocksSize = Math.min(3.0f, Math.round((SnipinkoConfig.scaffoldBlocksSize + 0.1f)*10f)/10f),
            () -> SnipinkoConfig.scaffoldBlocksSize = Math.max(0.5f, Math.round((SnipinkoConfig.scaffoldBlocksSize - 0.1f)*10f)/10f));
        sc.addSizeProp("Opacity",
            () -> String.valueOf(SnipinkoConfig.scaffoldBlocksOpacity),
            () -> SnipinkoConfig.scaffoldBlocksOpacity = Math.min(255, SnipinkoConfig.scaffoldBlocksOpacity + 5),
            () -> SnipinkoConfig.scaffoldBlocksOpacity = Math.max(0,   SnipinkoConfig.scaffoldBlocksOpacity - 5));
        vp.items.add(sc);

        // TargetESP visual settings
        VisualItem tesp = new VisualItem("TargetESP",
            () -> { myau.module.Module tm = Myau.moduleManager.getModule(myau.module.modules.TargetESP.class); return tm != null && tm.isEnabled(); },
            on  -> { myau.module.Module tm = Myau.moduleManager.getModule(myau.module.modules.TargetESP.class); if (tm != null) tm.setEnabled(on); });
        tesp.addArrowProp("Color",
            () -> myau.module.modules.TargetESP.getColorName(),
            () -> myau.module.modules.TargetESP.nextColor(),
            () -> myau.module.modules.TargetESP.prevColor());
        tesp.addArrowProp("Style",
            () -> { myau.module.modules.TargetESP t = (myau.module.modules.TargetESP)Myau.moduleManager.getModule(myau.module.modules.TargetESP.class); return t != null ? t.style.getModeString() : "BOX"; },
            () -> { myau.module.modules.TargetESP t = (myau.module.modules.TargetESP)Myau.moduleManager.getModule(myau.module.modules.TargetESP.class); if (t != null) t.style.nextMode(); },
            () -> { myau.module.modules.TargetESP t = (myau.module.modules.TargetESP)Myau.moduleManager.getModule(myau.module.modules.TargetESP.class); if (t != null) t.style.previousMode(); });
        tesp.addCondArrowProp("Hat Style",
            () -> { myau.module.modules.TargetESP t = (myau.module.modules.TargetESP)Myau.moduleManager.getModule(myau.module.modules.TargetESP.class); return t != null ? t.hatStyle.getModeString() : "FLAT"; },
            () -> { myau.module.modules.TargetESP t = (myau.module.modules.TargetESP)Myau.moduleManager.getModule(myau.module.modules.TargetESP.class); if (t != null) t.hatStyle.nextMode(); },
            () -> { myau.module.modules.TargetESP t = (myau.module.modules.TargetESP)Myau.moduleManager.getModule(myau.module.modules.TargetESP.class); if (t != null) t.hatStyle.previousMode(); },
            () -> { myau.module.modules.TargetESP t = (myau.module.modules.TargetESP)Myau.moduleManager.getModule(myau.module.modules.TargetESP.class); return t != null && t.style.getValue() == 1; });
        tesp.addSizeProp("Opacity",
            () -> String.format(Locale.US, "%.0f%%", myau.module.modules.TargetESP.espOpacity * 100f),
            () -> myau.module.modules.TargetESP.espOpacity = Math.min(1.0f,  myau.module.modules.TargetESP.espOpacity + 0.05f),
            () -> myau.module.modules.TargetESP.espOpacity = Math.max(0.05f, myau.module.modules.TargetESP.espOpacity - 0.05f));
        tesp.addSizeProp("Size",
            () -> String.format(Locale.US, "%.1f", myau.module.modules.TargetESP.espSize),
            () -> myau.module.modules.TargetESP.espSize = Math.min(3.0f, Math.round((myau.module.modules.TargetESP.espSize + 0.1f)*10f)/10f),
            () -> myau.module.modules.TargetESP.espSize = Math.max(0.3f, Math.round((myau.module.modules.TargetESP.espSize - 0.1f)*10f)/10f));
        tesp.addProp("Fade",
            () -> SnipinkoConfig.targetEspFade ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.targetEspFade = !SnipinkoConfig.targetEspFade);
        tesp.addCondSizeProp("Speed",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.targetEspFadeSpeed),
            () -> SnipinkoConfig.targetEspFadeSpeed = Math.min(10.0f, Math.round((SnipinkoConfig.targetEspFadeSpeed + 0.1f)*10f)/10f),
            () -> SnipinkoConfig.targetEspFadeSpeed = Math.max(0.1f,  Math.round((SnipinkoConfig.targetEspFadeSpeed - 0.1f)*10f)/10f),
            () -> SnipinkoConfig.targetEspFade);
        tesp.addCondArrowProp("2ndColor",
            () -> com.snipinko.ArrayListOverlay.secondPaletteName(SnipinkoConfig.targetEspFade2ndColorIdx),
            () -> SnipinkoConfig.targetEspFade2ndColorIdx = (SnipinkoConfig.targetEspFade2ndColorIdx + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1),
            () -> SnipinkoConfig.targetEspFade2ndColorIdx = (SnipinkoConfig.targetEspFade2ndColorIdx - 1 + com.snipinko.ArrayListOverlay.PALETTE.length + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1),
            () -> SnipinkoConfig.targetEspFade);
        vp.items.add(tesp);

        // ── Cape ──────────────────────────────────────────────────────────────
        VisualItem cape = new VisualItem("Cape",
            () -> { myau.module.Module cm = Myau.moduleManager.getModule(myau.module.modules.Cape.class); return cm != null && cm.isEnabled(); },
            on  -> { myau.module.Module cm = Myau.moduleManager.getModule(myau.module.modules.Cape.class); if (cm != null) cm.setEnabled(on); });
        cape.addArrowProp("Style",
            () -> { myau.module.modules.Cape cm = (myau.module.modules.Cape) Myau.moduleManager.getModule(myau.module.modules.Cape.class); return cm != null ? cm.mode.getModeString() : "Uzi"; },
            () -> { myau.module.modules.Cape cm = (myau.module.modules.Cape) Myau.moduleManager.getModule(myau.module.modules.Cape.class); if (cm != null) cm.mode.nextMode(); },
            () -> { myau.module.modules.Cape cm = (myau.module.modules.Cape) Myau.moduleManager.getModule(myau.module.modules.Cape.class); if (cm != null) cm.mode.previousMode(); });
        cape.addProp("OnlyMe",
            () -> { myau.module.modules.Cape cm = (myau.module.modules.Cape) Myau.moduleManager.getModule(myau.module.modules.Cape.class); return (cm != null && cm.onlyMe) ? "\u00a7aON" : "\u00a7cOFF"; },
            () -> { myau.module.modules.Cape cm = (myau.module.modules.Cape) Myau.moduleManager.getModule(myau.module.modules.Cape.class); if (cm != null) { cm.onlyMe = !cm.onlyMe; SnipinkoConfig.capeOnlyMe = cm.onlyMe; SnipinkoConfig.save(); } });
        vp.items.add(cape);

        VisualItem notif = new VisualItem("Notifications",
            () -> SnipinkoConfig.notificationsEnabled,
            on  -> SnipinkoConfig.notificationsEnabled = on);
        notif.addArrowProp("BG",
            () -> "none".equals(SnipinkoConfig.notificationsBg) ? "None" : "Blur",
            () -> SnipinkoConfig.notificationsBg = "none".equals(SnipinkoConfig.notificationsBg) ? "blur" : "none",
            () -> SnipinkoConfig.notificationsBg = "none".equals(SnipinkoConfig.notificationsBg) ? "blur" : "none");
        notif.addArrowProp("Color",
            () -> com.snipinko.ArrayListOverlay.modulePaletteName(SnipinkoConfig.notificationsColorIdx),
            () -> SnipinkoConfig.notificationsColorIdx = (SnipinkoConfig.notificationsColorIdx + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1),
            () -> SnipinkoConfig.notificationsColorIdx = (SnipinkoConfig.notificationsColorIdx - 1 + com.snipinko.ArrayListOverlay.PALETTE.length + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1));
        notif.addArrowProp("Dir",
            () -> "right".equals(SnipinkoConfig.notificationsDir) ? "Right" : "Left",
            () -> SnipinkoConfig.notificationsDir = "right".equals(SnipinkoConfig.notificationsDir) ? "left" : "right",
            () -> SnipinkoConfig.notificationsDir = "right".equals(SnipinkoConfig.notificationsDir) ? "left" : "right");
        notif.addSizeProp("Size",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.notificationsSize),
            () -> SnipinkoConfig.notificationsSize = Math.min(3.0f, Math.round((SnipinkoConfig.notificationsSize + 0.1f)*10f)/10f),
            () -> SnipinkoConfig.notificationsSize = Math.max(0.3f, Math.round((SnipinkoConfig.notificationsSize - 0.1f)*10f)/10f));
        notif.addSizeProp("Opacity",
            () -> String.valueOf(SnipinkoConfig.notificationsOpacity),
            () -> SnipinkoConfig.notificationsOpacity = Math.min(255, SnipinkoConfig.notificationsOpacity + 5),
            () -> SnipinkoConfig.notificationsOpacity = Math.max(0,   SnipinkoConfig.notificationsOpacity - 5));
        notif.addSizeProp("Duration",
            () -> SnipinkoConfig.notificationsDuration + "ms",
            () -> SnipinkoConfig.notificationsDuration = Math.min(10000, SnipinkoConfig.notificationsDuration + 100),
            () -> SnipinkoConfig.notificationsDuration = Math.max(300,   SnipinkoConfig.notificationsDuration - 100));
        
        notif.addArrowProp("AnimIN",
            () -> capitalize(SnipinkoConfig.notificationsAnimIn),
            () -> SnipinkoConfig.notificationsAnimIn = nextAnim(SnipinkoConfig.notificationsAnimIn),
            () -> SnipinkoConfig.notificationsAnimIn = prevAnim(SnipinkoConfig.notificationsAnimIn));
        
        notif.addCondSizeProp("Fade-In",
            () -> String.format(Locale.US, "%.1fs", SnipinkoConfig.notificationsFadeIn),
            () -> SnipinkoConfig.notificationsFadeIn = Math.min(2.0f, Math.round((SnipinkoConfig.notificationsFadeIn + 0.1f)*10f)/10f),
            () -> SnipinkoConfig.notificationsFadeIn = Math.max(0.1f, Math.round((SnipinkoConfig.notificationsFadeIn - 0.1f)*10f)/10f),
            () -> "fade".equals(SnipinkoConfig.notificationsAnimIn));
        
        notif.addArrowProp("AnimOUT",
            () -> capitalize(SnipinkoConfig.notificationsAnimOut),
            () -> SnipinkoConfig.notificationsAnimOut = nextAnim(SnipinkoConfig.notificationsAnimOut),
            () -> SnipinkoConfig.notificationsAnimOut = prevAnim(SnipinkoConfig.notificationsAnimOut));
        
        notif.addCondSizeProp("Fade-Out",
            () -> String.format(Locale.US, "%.1fs", SnipinkoConfig.notificationsFadeOut),
            () -> SnipinkoConfig.notificationsFadeOut = Math.min(2.0f, Math.round((SnipinkoConfig.notificationsFadeOut + 0.1f)*10f)/10f),
            () -> SnipinkoConfig.notificationsFadeOut = Math.max(0.1f, Math.round((SnipinkoConfig.notificationsFadeOut - 0.1f)*10f)/10f),
            () -> "fade".equals(SnipinkoConfig.notificationsAnimOut));
        notif.addArrowProp("Font",
            () -> { switch(SnipinkoConfig.notificationsFont) { case "poppins": return "Poppins"; case "sans": return "Sans"; default: return "MC"; } },
            () -> { switch(SnipinkoConfig.notificationsFont) { case "mc": SnipinkoConfig.notificationsFont = "poppins"; break; case "poppins": SnipinkoConfig.notificationsFont = "sans"; break; default: SnipinkoConfig.notificationsFont = "mc"; break; } },
            () -> { switch(SnipinkoConfig.notificationsFont) { case "mc": SnipinkoConfig.notificationsFont = "sans"; break; case "sans": SnipinkoConfig.notificationsFont = "poppins"; break; default: SnipinkoConfig.notificationsFont = "mc"; break; } });
        notif.addProp("Outline",
            () -> SnipinkoConfig.notificationsOutline ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.notificationsOutline = !SnipinkoConfig.notificationsOutline);
        notif.addProp("TextGlow",
            () -> SnipinkoConfig.notificationsTextGlow ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.notificationsTextGlow = !SnipinkoConfig.notificationsTextGlow);
        notif.addCondSizeProp("GlowRadius",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.notificationsGlowRadius),
            () -> SnipinkoConfig.notificationsGlowRadius = Math.min(20.0f, Math.round((SnipinkoConfig.notificationsGlowRadius + 0.5f)*10f)/10f),
            () -> SnipinkoConfig.notificationsGlowRadius = Math.max(1.0f,  Math.round((SnipinkoConfig.notificationsGlowRadius - 0.5f)*10f)/10f),
            () -> SnipinkoConfig.notificationsTextGlow);
        vp.items.add(notif);




        // ── Animations ────────────────────────────────────────────────────────────
        VisualItem anim = new VisualItem("Animations",
            () -> SnipinkoConfig.animationEnabled,
            on  -> { SnipinkoConfig.animationEnabled = on; SnipinkoConfig.save(); });
        // Mode arrow
        final String[] ANIM_MODES = {"Vanilla","Exhibition","ETB","Sigma","Dortware","Plain","Spin","Avatar","Swong","Swang","Swank","Styles","Nudge","Punch","Jigsaw","Slide"};
        anim.addArrowProp("Mode",
            () -> {
                for (int i = 0; i < ANIM_MODES.length; i++)
                    if (ANIM_MODES[i].equalsIgnoreCase(SnipinkoConfig.animationMode)) return ANIM_MODES[i];
                return "Vanilla";
            },
            () -> {
                int cur = 0;
                for (int i = 0; i < ANIM_MODES.length; i++)
                    if (ANIM_MODES[i].equalsIgnoreCase(SnipinkoConfig.animationMode)) { cur = i; break; }
                SnipinkoConfig.animationMode = ANIM_MODES[(cur + 1) % ANIM_MODES.length].toUpperCase();
                SnipinkoConfig.save();
            },
            () -> {
                int cur = 0;
                for (int i = 0; i < ANIM_MODES.length; i++)
                    if (ANIM_MODES[i].equalsIgnoreCase(SnipinkoConfig.animationMode)) { cur = i; break; }
                SnipinkoConfig.animationMode = ANIM_MODES[(cur - 1 + ANIM_MODES.length) % ANIM_MODES.length].toUpperCase();
                SnipinkoConfig.save();
            });
        // Scale +/-
        anim.addSizeProp("Scale",
            () -> SnipinkoConfig.animationScale + "%",
            () -> { SnipinkoConfig.animationScale = Math.min(200, SnipinkoConfig.animationScale + 5); SnipinkoConfig.save(); },
            () -> { SnipinkoConfig.animationScale = Math.max(10,  SnipinkoConfig.animationScale - 5); SnipinkoConfig.save(); });
        // SwingSpeed +/-  (0=slow, 100=fast)
        anim.addSizeProp("SwingSpd",
            () -> String.valueOf(SnipinkoConfig.animationSwingSpeed),
            () -> { SnipinkoConfig.animationSwingSpeed = Math.min(100, SnipinkoConfig.animationSwingSpeed + 1); SnipinkoConfig.save(); },
            () -> { SnipinkoConfig.animationSwingSpeed = Math.max(0,   SnipinkoConfig.animationSwingSpeed - 1); SnipinkoConfig.save(); });
        vp.items.add(anim);


        // ── Item Glow ─────────────────────────────────────────────────────────────
        VisualItem ig = new VisualItem("ItemGlow",
            () -> { myau.module.Module m = Myau.moduleManager.getModule(myau.module.modules.ItemGlow.class); return m != null && m.isEnabled(); },
            on  -> { myau.module.Module m = Myau.moduleManager.getModule(myau.module.modules.ItemGlow.class); if (m != null) m.setEnabled(on); });
        ig.addArrowProp("Color",
            () -> com.snipinko.ArrayListOverlay.modulePaletteName(SnipinkoConfig.glowItemColorIdx),
            () -> SnipinkoConfig.glowItemColorIdx = (SnipinkoConfig.glowItemColorIdx + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1),
            () -> SnipinkoConfig.glowItemColorIdx = (SnipinkoConfig.glowItemColorIdx - 1 + com.snipinko.ArrayListOverlay.PALETTE.length + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1));
        ig.addProp("Fade",
            () -> SnipinkoConfig.glowItemFade ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.glowItemFade = !SnipinkoConfig.glowItemFade);
        ig.addSizeProp("Speed",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.glowItemFadeSpeed),
            () -> SnipinkoConfig.glowItemFadeSpeed = Math.min(5.0f, Math.round((SnipinkoConfig.glowItemFadeSpeed + 0.1f)*10f)/10f),
            () -> SnipinkoConfig.glowItemFadeSpeed = Math.max(0.1f, Math.round((SnipinkoConfig.glowItemFadeSpeed - 0.1f)*10f)/10f));
        ig.addArrowProp("2ndColor",
            () -> com.snipinko.ArrayListOverlay.secondPaletteName(SnipinkoConfig.glowItemFade2ndIdx),
            () -> SnipinkoConfig.glowItemFade2ndIdx = (SnipinkoConfig.glowItemFade2ndIdx + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1),
            () -> SnipinkoConfig.glowItemFade2ndIdx = (SnipinkoConfig.glowItemFade2ndIdx - 1 + com.snipinko.ArrayListOverlay.PALETTE.length + 1) % (com.snipinko.ArrayListOverlay.PALETTE.length + 1));
        ig.addSizeProp("Width",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.glowItemWidth),
            () -> SnipinkoConfig.glowItemWidth = Math.min(8.0f, Math.round((SnipinkoConfig.glowItemWidth + 0.5f)*10f)/10f),
            () -> SnipinkoConfig.glowItemWidth = Math.max(1.0f, Math.round((SnipinkoConfig.glowItemWidth - 0.5f)*10f)/10f));
        ig.addProp("Glow",
            () -> SnipinkoConfig.glowItemGlowEnabled ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.glowItemGlowEnabled = !SnipinkoConfig.glowItemGlowEnabled);
        ig.addCondSizeProp("GlowRadius",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.glowItemGlowRadius),
            () -> SnipinkoConfig.glowItemGlowRadius = Math.min(20.0f, Math.round((SnipinkoConfig.glowItemGlowRadius + 1.0f)*10f)/10f),
            () -> SnipinkoConfig.glowItemGlowRadius = Math.max(2.0f,  Math.round((SnipinkoConfig.glowItemGlowRadius - 1.0f)*10f)/10f),
            () -> SnipinkoConfig.glowItemGlowEnabled);
        vp.items.add(ig);

        // ── Session Info HUD ─────────────────────────────────────────────────────
        VisualItem sessionInfo = new VisualItem("Session Info",
            () -> SnipinkoConfig.sessionInfoEnabled,
            on  -> { SnipinkoConfig.sessionInfoEnabled = on; SnipinkoConfig.save(); });
        sessionInfo.addArrowProp("Font",
            () -> { switch(SnipinkoConfig.sessionInfoFont) { case "poppins": return "Poppins"; case "sans": return "Sans"; default: return "MC"; } },
            () -> { switch(SnipinkoConfig.sessionInfoFont) { case "mc": SnipinkoConfig.sessionInfoFont = "poppins"; break; case "poppins": SnipinkoConfig.sessionInfoFont = "sans"; break; default: SnipinkoConfig.sessionInfoFont = "mc"; break; } },
            () -> { switch(SnipinkoConfig.sessionInfoFont) { case "mc": SnipinkoConfig.sessionInfoFont = "sans"; break; case "sans": SnipinkoConfig.sessionInfoFont = "poppins"; break; default: SnipinkoConfig.sessionInfoFont = "mc"; break; } });
        sessionInfo.addSizeProp("Size",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.sessionInfoSize),
            () -> SnipinkoConfig.sessionInfoSize = Math.min(3.0f, Math.round((SnipinkoConfig.sessionInfoSize + 0.1f)*10f)/10f),
            () -> SnipinkoConfig.sessionInfoSize = Math.max(0.1f, Math.round((SnipinkoConfig.sessionInfoSize - 0.1f)*10f)/10f));
        sessionInfo.addProp("Outline",
            () -> SnipinkoConfig.sessionInfoOutline ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.sessionInfoOutline = !SnipinkoConfig.sessionInfoOutline);
        sessionInfo.addProp("Shadow",
            () -> SnipinkoConfig.sessionInfoShadow ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.sessionInfoShadow = !SnipinkoConfig.sessionInfoShadow);
        sessionInfo.addProp("Session Label",
            () -> SnipinkoConfig.sessionInfoShowLabel ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.sessionInfoShowLabel = !SnipinkoConfig.sessionInfoShowLabel);
        sessionInfo.addArrowProp("BG",
            () -> { switch(SnipinkoConfig.sessionInfoBg) { case "none": return "None"; case "blur": return "Blur"; case "fill": return "Fill"; default: return "Shadow"; } },
            () -> { switch(SnipinkoConfig.sessionInfoBg) { case "shadow": SnipinkoConfig.sessionInfoBg = "none"; break; case "none": SnipinkoConfig.sessionInfoBg = "blur"; break; case "blur": SnipinkoConfig.sessionInfoBg = "fill"; break; default: SnipinkoConfig.sessionInfoBg = "shadow"; break; } },
            () -> { switch(SnipinkoConfig.sessionInfoBg) { case "shadow": SnipinkoConfig.sessionInfoBg = "fill"; break; case "fill": SnipinkoConfig.sessionInfoBg = "blur"; break; case "blur": SnipinkoConfig.sessionInfoBg = "none"; break; default: SnipinkoConfig.sessionInfoBg = "shadow"; break; } });
        sessionInfo.addProp("Show User",
            () -> SnipinkoConfig.sessionInfoShowUser  ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.sessionInfoShowUser  = !SnipinkoConfig.sessionInfoShowUser);
        sessionInfo.addProp("Show Time",
            () -> SnipinkoConfig.sessionInfoShowTime  ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.sessionInfoShowTime  = !SnipinkoConfig.sessionInfoShowTime);
        sessionInfo.addProp("Show Kills",
            () -> SnipinkoConfig.sessionInfoShowKills ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.sessionInfoShowKills = !SnipinkoConfig.sessionInfoShowKills);
        sessionInfo.addProp("Show Server",
            () -> SnipinkoConfig.sessionInfoShowServer ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.sessionInfoShowServer = !SnipinkoConfig.sessionInfoShowServer);
        sessionInfo.addArrowProp("Color",
            () -> com.snipinko.ArrayListOverlay.PALETTE_NAMES[Math.max(0, Math.min(com.snipinko.ArrayListOverlay.PALETTE_NAMES.length-1, SnipinkoConfig.sessionInfoColorIdx))],
            () -> SnipinkoConfig.sessionInfoColorIdx = (SnipinkoConfig.sessionInfoColorIdx + 1) % com.snipinko.ArrayListOverlay.PALETTE.length,
            () -> SnipinkoConfig.sessionInfoColorIdx = (SnipinkoConfig.sessionInfoColorIdx - 1 + com.snipinko.ArrayListOverlay.PALETTE.length) % com.snipinko.ArrayListOverlay.PALETTE.length);
        sessionInfo.addProp("TextGlow",
            () -> SnipinkoConfig.sessionInfoTextGlow ? "\u00a7aON" : "\u00a7cOFF",
            () -> SnipinkoConfig.sessionInfoTextGlow = !SnipinkoConfig.sessionInfoTextGlow);
        sessionInfo.addCondSizeProp("GlowRadius",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.sessionInfoGlowRadius),
            () -> SnipinkoConfig.sessionInfoGlowRadius = Math.min(20.0f, Math.round((SnipinkoConfig.sessionInfoGlowRadius + 0.5f)*10f)/10f),
            () -> SnipinkoConfig.sessionInfoGlowRadius = Math.max(1.0f,  Math.round((SnipinkoConfig.sessionInfoGlowRadius - 0.5f)*10f)/10f),
            () -> SnipinkoConfig.sessionInfoTextGlow);
        vp.items.add(sessionInfo);

        // ── Scoreboard overlay ─────────────────────────────────────────────────
        VisualItem sboard = new VisualItem("Scoreboard",
            () -> {
                if (Myau.moduleManager == null) return true;
                myau.module.modules.ScoreboardEdit sbe2 = (myau.module.modules.ScoreboardEdit)
                    Myau.moduleManager.modules.get(myau.module.modules.ScoreboardEdit.class);
                return sbe2 == null || sbe2.shouldShowSidebar();
            },
            on -> {
                if (Myau.moduleManager == null) return;
                myau.module.modules.ScoreboardEdit sbe2 = (myau.module.modules.ScoreboardEdit)
                    Myau.moduleManager.modules.get(myau.module.modules.ScoreboardEdit.class);
                if (sbe2 != null) sbe2.showScoreboard.parseString(on ? "true" : "false");
                SnipinkoConfig.save();
            });
        sboard.addSizeProp("Size",
            () -> String.format(Locale.US, "%.1f", SnipinkoConfig.scoreboardScale),
            () -> SnipinkoConfig.scoreboardScale = (float)Math.round(Math.min(3.0f, SnipinkoConfig.scoreboardScale + 0.1f) * 10f) / 10f,
            () -> SnipinkoConfig.scoreboardScale = (float)Math.round(Math.max(0.4f, SnipinkoConfig.scoreboardScale - 0.1f) * 10f) / 10f);
        sboard.addProp("Reset Pos",
            () -> "\u00a77(reset)",
            () -> { SnipinkoConfig.scoreboardX = -1; SnipinkoConfig.scoreboardY = -1; SnipinkoConfig.save(); });
        vp.items.add(sboard);

        // ── Hider — controls which modules appear in the ArrayList ──────────────
        VisualItem hider = new VisualItem("Hider",
            () -> true, on -> {});
        hider.alwaysOn = true;
        // Helper lambda
        java.util.function.Supplier<String> hiderNote = null; // unused

        // All modules that could be hidden/shown — same order as in the module panels
        String[][] hiderModules = {
            // Combat
            {"AimAssist"},{"AntiFireball"},{"AutoClicker"},{"BackTrack"},{"BlockHit"},
            {"HitSelect"},{"KillAura"},{"LagRange"},{"NoHitDelay"},{"Reach"},
            {"TargetStrafe"},{"TriggerBot"},{"Velocity"},{"WTap"},
            // Movement
            {"AntiVoid"},{"Blink"},{"Eagle"},{"Fly"},{"Jesus"},{"KeepSprint"},
            {"NoFall"},{"NoJumpDelay"},{"NoSlow"},{"SafeWalk"},{"Speed"},{"Sprint"},
            {"Timer"},
            // Renders
            {"BedESP"},{"BlockOutline"},{"BreakProgress"},{"Cape"},{"Chams"},{"ChestESP"},{"ESP"},
            {"Fullbright"},{"Indicators"},{"ItemESP"},{"ItemGlow"},{"NameTags"},{"NoHurtCam"},
            {"TargetESP"},{"Trajectories"},
            // Player
            {"AutoHeal"},{"AutoRod"},{"AutoSwap"},{"AutoTool"},{"ChestStealer"},{"FakeLag"},
            {"FastPlace"},{"GhostHand"},{"InvManager"},{"InvWalk"},{"Scaffold"},
            {"SpeedMine"},
            // Misc
            {"BedNuker"},{"BedTracker"},{"ClientSpoofer"},{"FlagDetector"},{"HUD"},{"NickHider"},{"NoRotate"},{"ScoreboardEdit"}
        };
        for (String[] nm : hiderModules) {
            final String modName = nm[0];
            hider.addProp(modName,
                () -> SnipinkoConfig.arrayListHidden.contains(modName)
                      ? "\u00a7cOFF" : "\u00a7aON",
                () -> {
                    if (SnipinkoConfig.arrayListHidden.contains(modName))
                        SnipinkoConfig.arrayListHidden.remove(modName);
                    else
                        SnipinkoConfig.arrayListHidden.add(modName);
                    SnipinkoConfig.save();
                    try { new myau.config.Config("default", false).save(); } catch (Exception ignored) {}
                });
        }
        vp.items.add(hider);

        return vp;

    }

    
    private static final int[] OUTLINE_COLORS = {
        0xFF0000, 0xFF7700, 0xFFFF00, 0x00FF00,
        0x00FFFF, 0x0066FF, 0x8800FF, 0xFF00FF,
        0xFFFFFF, 0x000000
    };
    private static final String[] OUTLINE_COLOR_NAMES = {
        "Red", "Orange", "Yellow", "Green",
        "Cyan", "Blue", "Purple", "Pink",
        "White", "Black"
    };
    private static int findColorIdx(int c) {
        for (int i = 0; i < OUTLINE_COLORS.length; i++) if (OUTLINE_COLORS[i] == c) return i;
        return 0;
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static final String[] ANIM_MODES = {"pop", "fade", "none"};

    private static String nextAnim(String cur) {
        for (int i = 0; i < ANIM_MODES.length; i++)
            if (ANIM_MODES[i].equals(cur)) return ANIM_MODES[(i + 1) % ANIM_MODES.length];
        return ANIM_MODES[0];
    }

    private static String prevAnim(String cur) {
        for (int i = 0; i < ANIM_MODES.length; i++)
            if (ANIM_MODES[i].equals(cur)) return ANIM_MODES[(i + ANIM_MODES.length - 1) % ANIM_MODES.length];
        return ANIM_MODES[0];
    }

    private int[] pos(String cat) {
        int[] p = SnipinkoConfig.panelPos.get(cat);
        return p != null ? p.clone() : new int[]{20, 40};
    }

    

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawRect(0, 0, width, height, 0xAA000000);
        drawSearchBar(mx, my);
        for (ModPanel p : panels) drawModPanel(p, mx, my);
        drawVisualPanel(mx, my);
        
        if (heldAction != null) {
            long now = System.currentTimeMillis();
            long holdMs = now - heldSince;
            
            long interval = holdMs > 1200 ? 40 : holdMs > 400 ? 120 : Long.MAX_VALUE;
            if (holdMs > 400 && now - lastRepeat >= interval) {
                heldAction.run();
                lastRepeat = now;
                SnipinkoConfig.save();
            }
        }
        super.drawScreen(mx, my, pt);
    }

    private void drawModPanel(ModPanel p, int mx, int my) {
        int x = p.x, y = p.y;
        int theme = SnipinkoConfig.theme.argb(0xFF);
        // ── Panel drop shadow ─────────────────────────────────────────────
        if (SnipinkoConfig.guiPanelShadow) {
            int panH = TITLE_H + (p.open ? getModContentH(p) : 0);
            drawRect(x+3, y+3, x+PANEL_W+3, y+panH+3, 0x55000000);
            drawRect(x+2, y+2, x+PANEL_W+2, y+panH+2, 0x33000000);
            drawRect(x+1, y+1, x+PANEL_W+1, y+panH+1, 0x18000000);
        }

        // ── Panel glow drawn FIRST so it only bleeds outside the panel ────
        if (SnipinkoConfig.guiPanelGlow && p.open) {
            int ch2 = getModContentH(p);
            myau.util.RenderUtil.enableRenderState();
            int tr = (theme >> 16) & 0xFF, tg = (theme >> 8) & 0xFF, tb = theme & 0xFF;
            float panH2 = TITLE_H + ch2;
            float R = Math.max(2f, SnipinkoConfig.guiPanelGlowRadius);
            float[] tArr = { 0.25f, 0.60f, 1.00f };
            int[]   aArr = { 70,    45,    20    };
            for (int gp = 0; gp < 3; gp++) {
                float e  = tArr[gp] * R;
                int   gc = (aArr[gp] << 24) | (tr << 16) | (tg << 8) | tb;
                myau.util.RoundedUtils.drawRoundedRect(
                    x - e, y - e, PANEL_W + e * 2f, panH2 + e * 2f, 7f + e, gc);
            }
            myau.util.RenderUtil.disableRenderState();
        }

        // ── Draw panel surfaces (always dark) ────────────────────────────
        drawTitleBg(x, y, PANEL_W, TITLE_H, titleColor());
        drawRect(x, y, x+PANEL_W, y+TITLE_H, themeColorTint());
        drawRect(x, y, x+2, y+TITLE_H, theme);
        drawStr(p.name, x+6, y+3, titleTextColor());
        drawSym(p.open ? "\u00a78\u25bc" : "\u00a78\u25b6", x+PANEL_W-9, y+3, -1);
        if (!p.open) return;

        int ch = getModContentH(p);
        drawPanelBg(x, y+TITLE_H, PANEL_W, ch, bodyColor());
        drawRect(x, y+TITLE_H, x+PANEL_W, y+TITLE_H+ch, themeColorTint());
        // bottom line removed
        if (SnipinkoConfig.guiPanelOutline) {
            // Dark outline ring — always black/dark, never theme color
            int outlineCol = 0xFF000000;
            myau.util.RoundedUtils.drawRoundedRect(x - 1, y - 1, PANEL_W + 2, TITLE_H + ch + 2, 7f, outlineCol);
            // Repaint title + body on top to restore correct dark panel look
            drawTitleBg(x, y, PANEL_W, TITLE_H, titleColor());
            drawRect(x, y, x+PANEL_W, y+TITLE_H, themeColorTint());
            drawRect(x, y, x+2, y+TITLE_H, theme);
            drawPanelBg(x, y+TITLE_H, PANEL_W, ch, bodyColor());
            drawRect(x, y+TITLE_H, x+PANEL_W, y+TITLE_H+ch, themeColorTint());
            drawStr(p.name, x+6, y+3, titleTextColor());
            drawSym(p.open ? "\u00a78\u25bc" : "\u00a78\u25b6", x+PANEL_W-9, y+3, -1);
        }

        int ry = y + TITLE_H + PAD;
        int botY = y + TITLE_H + ch - PAD;
        int scroll = scrollMap.getOrDefault(p, 0);
        int drawnPx = -scroll * ROW_H;

        int propBg = propBgColor(theme);

        for (Module m : p.modules) {
            int vy = ry + drawnPx;
            if (vy >= ry && vy + ROW_H <= botY) drawModRow(m, x, vy, mx, my, theme);
            drawnPx += ROW_H;
            if (SnipinkoConfig.moduleOpen.contains(m.getName())) {
                for (Property<?> pr : getVisibleProps(m)) {
                    vy = ry + drawnPx;
                    if (vy + PROP_H > botY) break;
                    if (vy >= ry) drawPropRow(pr, x, vy, mx, my, theme, propBg);
                    drawnPx += PROP_H;
                }
            }
        }
    }

    // ── Search bar ────────────────────────────────────────────────────────────

    private void drawSearchBar(int mx, int my) {
        int theme  = SnipinkoConfig.theme.argb(0xFF);
        int barW   = width - 8;
        int barX   = 4;
        int barY   = 4;

        // Background
        drawRect(barX, barY, barX + barW, barY + SEARCH_H, 0xCC101010);
        // Left accent bar
        drawRect(barX, barY, barX + 2, barY + SEARCH_H, theme);
        // Outline when active
        if (searchActive)
            drawRect(barX, barY + SEARCH_H - 1, barX + barW, barY + SEARCH_H, (theme & 0x00FFFFFF) | 0xAA000000);

        // Placeholder or typed text + cursor
        String display = searchText.isEmpty() && !searchActive
            ? "\u00a77Search modules..."
            : searchText + (searchActive && (System.currentTimeMillis() / 500 % 2 == 0) ? "\u00a77|" : "");
        drawStr(display, barX + 6, barY + 3, searchText.isEmpty() ? 0xFF888888 : 0xFFFFFFFF);
    }

    private void triggerSearch() {
        highlightTime.clear();
        if (searchText.isEmpty()) return;
        String q = searchText.toLowerCase(Locale.ROOT);
        long now = System.currentTimeMillis();
        for (ModPanel p : panels) {
            for (Module m : p.modules) {
                if (m.getName().toLowerCase(Locale.ROOT).contains(q)) {
                    highlightTime.put(m.getName(), now);
                    // Auto-open panel so user can see the result
                    p.open = true;
                    SnipinkoConfig.panelOpen.add(p.name);
                }
            }
        }
    }

    private boolean isSearchBarHit(int mx, int my) {
        return mx >= 4 && mx < width - 4 && my >= 4 && my < 4 + SEARCH_H;
    }

    private void drawModRow(Module m, int x, int y, int mx, int my, int theme) {
        boolean on = m.isEnabled();
        boolean hov = mx >= x && mx < x+PANEL_W && my >= y && my < y+ROW_H;
        boolean sOpen = SnipinkoConfig.moduleOpen.contains(m.getName());

        if (on) drawRect(x, y, x+PANEL_W, y+ROW_H, (theme & 0x00FFFFFF) | (0x28 << 24));
        if (hov) drawRect(x, y, x+PANEL_W, y+ROW_H, 0x18FFFFFF);

        // Search highlight: white overlay fading out over HIGHLIGHT_MS
        Long hlStart = highlightTime.get(m.getName());
        if (hlStart != null) {
            long elapsed = System.currentTimeMillis() - hlStart;
            if (elapsed < HIGHLIGHT_MS) {
                float t = 1f - (float) elapsed / HIGHLIGHT_MS;
                // ease-out: stronger at start, smooth fade
                float alpha = t * t;
                int a = (int)(alpha * 0x55);
                drawRect(x, y, x+PANEL_W, y+ROW_H, (a << 24) | 0x00FFFFFF);
                // white left accent flash
                int aAccent = (int)(alpha * 0xFF);
                drawRect(x, y, x+2, y+ROW_H, (aAccent << 24) | 0x00FFFFFF);
            } else {
                highlightTime.remove(m.getName());
            }
        }

        if (on) drawRect(x, y, x+2, y+ROW_H, (theme & 0x00FFFFFF) | (0xFF << 24));
        String dot = on ? SnipinkoConfig.theme.fmt + "\u25cf \u00a7r" : "\u00a78\u25cf \u00a7r";
        drawSym(dot, x+3, y+3, -1);
        drawStr(m.getName(), x+14, y+3, textColor(on));
        if (!getVisibleProps(m).isEmpty())
            drawSym(sOpen ? "\u00a78\u25be" : "\u00a78\u25b8", x+PANEL_W-9, y+3, -1);
    }

    private void drawPropRow(Property<?> prop, int x, int y, int mx, int my, int theme, int propBg) {
        boolean hov = mx >= x && mx < x+PANEL_W && my >= y && my < y+PROP_H;
        drawRect(x, y, x+PANEL_W, y+PROP_H, propBg);
        if (hov) drawRect(x, y, x+PANEL_W, y+PROP_H, 0x18FFFFFF);
        int accentCol = resolveSettingsAccentColor(theme);
        drawRect(x+PAD, y+2, x+PAD+1, y+PROP_H-2, accentCol);
        // Label uses accent color directly — no §7 prefix so it doesn't get overridden
        drawStrSmall(prop.getName(), x+PAD+4, y+2, accentCol);
        String val = propVal(prop);
        if (val != null) drawStrSmall(val, x+PANEL_W - strWSmall(val) - PAD, y+2, -1);
    }

    /** Resolve the accent color for settings prop rows: 0=theme, 1-8=palette */
    private static int resolveSettingsAccentColor(int theme) {
        int idx = SnipinkoConfig.settingsColorIdx;
        if (idx == 0) return theme;
        return com.snipinko.ArrayListOverlay.PALETTE[Math.min(idx-1, com.snipinko.ArrayListOverlay.PALETTE.length-1)] | 0xFF000000;
    }

    private String propVal(Property<?> p) {
        if (p instanceof BooleanProperty) return ((BooleanProperty)p).getValue() ? "\u00a7aON" : "\u00a7cOFF";
        if (p instanceof ModeProperty)    return "\u00a7f"+((ModeProperty)p).getModeString();
        if (p instanceof IntProperty)     return "\u00a7f"+p.getValue();
        if (p instanceof FloatProperty)   return "\u00a7f"+String.format(Locale.US, "%.1f",((FloatProperty)p).getValue());
        if (p instanceof PercentProperty) return "\u00a7f"+p.getValue()+"%";
        if (p instanceof myau.property.properties.TextProperty) {
            String tv = ((myau.property.properties.TextProperty)p).getValue();
            if (p == typingProp) {
                // Show buffer + blinking cursor
                boolean cur = ((System.currentTimeMillis() - typingCursorBlink) / 400) % 2 == 0;
                return "\u00a7e" + typingBuffer + (cur ? "\u00a7f|" : "");
            }
            return "\u00a7f" + (tv.isEmpty() ? "\u00a78(click)" : tv);
        }
        return null;
    }

    private void drawVisualPanel(int mx, int my) {
        VisualPanel vp = visuals;
        int x = vp.x, y = vp.y;
        int theme = SnipinkoConfig.theme.argb(0xFF);
        int propBg = propBgColor(theme);

        if (SnipinkoConfig.guiPanelShadow && vp.open) {
            int panH = TITLE_H + getVisualContentH(vp);
            drawRect(x+3, y+3, x+PANEL_W+3, y+panH+3, 0x55000000);
            drawRect(x+2, y+2, x+PANEL_W+2, y+panH+2, 0x33000000);
            drawRect(x+1, y+1, x+PANEL_W+1, y+panH+1, 0x18000000);
        }

        // ── Glow drawn FIRST so it only bleeds outside the panel ────────
        if (SnipinkoConfig.guiPanelGlow && vp.open) {
            int ch2 = getVisualContentH(vp);
            myau.util.RenderUtil.enableRenderState();
            int tr = (theme >> 16) & 0xFF, tg = (theme >> 8) & 0xFF, tb = theme & 0xFF;
            float panH2 = TITLE_H + ch2;
            float R = Math.max(2f, SnipinkoConfig.guiPanelGlowRadius);
            float[] tArr = { 0.25f, 0.60f, 1.00f };
            int[]   aArr = { 70,    45,    20    };
            for (int gp = 0; gp < 3; gp++) {
                float e  = tArr[gp] * R;
                int   gc = (aArr[gp] << 24) | (tr << 16) | (tg << 8) | tb;
                myau.util.RoundedUtils.drawRoundedRect(
                    x - e, y - e, PANEL_W + e * 2f, panH2 + e * 2f, 7f + e, gc);
            }
            myau.util.RenderUtil.disableRenderState();
        }

        drawTitleBg(x, y, PANEL_W, TITLE_H, titleColor());
        drawRect(x, y, x+PANEL_W, y+TITLE_H, themeColorTint());
        drawRect(x, y, x+2, y+TITLE_H, theme);
        drawStr("Visuals", x+6, y+3, titleTextColor());
        drawSym(vp.open ? "\u00a78\u25bc" : "\u00a78\u25b6", x+PANEL_W-9, y+3, -1);
        if (!vp.open) return;

        int ch = getVisualContentH(vp);
        int botY = y + TITLE_H + ch - PAD;
        drawPanelBg(x, y+TITLE_H, PANEL_W, ch, bodyColor());
        drawRect(x, y+TITLE_H, x+PANEL_W, y+TITLE_H+ch, themeColorTint());
        // bottom line removed
        if (SnipinkoConfig.guiPanelOutline) {
            // Dark outline ring — always black/dark, never theme color
            int outlineCol = 0xFF000000;
            myau.util.RoundedUtils.drawRoundedRect(x - 1, y - 1, PANEL_W + 2, TITLE_H + ch + 2, 7f, outlineCol);
            // Repaint title + body on top to restore correct panel look
            drawTitleBg(x, y, PANEL_W, TITLE_H, titleColor());
            drawRect(x, y, x+PANEL_W, y+TITLE_H, themeColorTint());
            drawRect(x, y, x+2, y+TITLE_H, theme);
            drawPanelBg(x, y+TITLE_H, PANEL_W, ch, bodyColor());
            drawRect(x, y+TITLE_H, x+PANEL_W, y+TITLE_H+ch, themeColorTint());
            drawStr("Visuals", x+6, y+3, titleTextColor());
            drawSym(vp.open ? "\u00a78\u25bc" : "\u00a78\u25b6", x+PANEL_W-9, y+3, -1);
        }

        // Apply scroll: skip rows proportional to visualScroll
        int rowY = y + TITLE_H + PAD;
        int drawnPxV = -visualScroll * ROW_H;

        for (VisualItem item : vp.items) {
            int vyItem = rowY + drawnPxV;
            if (vyItem + ROW_H > botY) { drawnPxV += ROW_H; if (item.settingsOpen) { for (VisualProp vpr2 : item.props) if (vpr2.isVisible()) drawnPxV += PROP_H; } continue; }
            if (vyItem < rowY) {
                // still scrolled past
                drawnPxV += ROW_H;
                if (item.settingsOpen) for (VisualProp vpr2 : item.props) if (vpr2.isVisible()) drawnPxV += PROP_H;
                continue;
            }
            boolean on = item.alwaysOn || item.enabled.getAsBoolean();
            boolean hov = mx >= x && mx < x+PANEL_W && my >= vyItem && my < vyItem+ROW_H;
            
            if (on && !item.alwaysOn) drawRect(x, vyItem, x+PANEL_W, vyItem+ROW_H, (theme & 0x00FFFFFF) | (0x28 << 24));
            if (hov) drawRect(x, vyItem, x+PANEL_W, vyItem+ROW_H, 0x18FFFFFF);
            
            if (on && !item.alwaysOn) drawRect(x, vyItem, x+2, vyItem+ROW_H, (theme & 0x00FFFFFF) | (0xFF << 24));
            String dot = item.alwaysOn ? "\u00a7e\u25cf \u00a7r"
                : on ? SnipinkoConfig.theme.fmt+"\u25cf \u00a7r" : "\u00a78\u25cf \u00a7r";
            drawSym(dot, x+3, vyItem+3, -1);
            drawStr(item.name, x+14, vyItem+3, textColor(on || item.alwaysOn));
            if (!item.props.isEmpty())
                drawSym(item.settingsOpen ? "\u00a78\u25be" : "\u00a78\u25b8", x+PANEL_W-9, vyItem+3, -1);
            drawnPxV += ROW_H;

            if (item.settingsOpen) {
                for (VisualProp vpr : item.props) {
                    if (!vpr.isVisible()) continue;
                    int vyProp = rowY + drawnPxV;
                    if (vyProp < rowY) { drawnPxV += PROP_H; continue; }
                    if (vyProp + PROP_H > botY) break;
                    boolean h2 = mx >= x && mx < x+PANEL_W && my >= vyProp && my < vyProp+PROP_H;
                    drawRect(x, vyProp, x+PANEL_W, vyProp+PROP_H, propBg);
                    if (h2) drawRect(x, vyProp, x+PANEL_W, vyProp+PROP_H, 0x12FFFFFF);
                    int accentCol = resolveSettingsAccentColor(theme);
                    drawRect(x+PAD, vyProp+2, x+PAD+1, vyProp+PROP_H-2, accentCol);
                    drawStrSmall(vpr.name, x+PAD+4, vyProp+2, accentCol);
                    if (vpr.isSizeProp) {
                        String val = vpr.valueGetter.get();
                        int vw = strWSmall(val);
                        drawStrSmall(val, x + PANEL_W/2 - vw/2, vyProp+2, -1);
                        drawStrSmall("\u00a7c-", x+PANEL_W-18, vyProp+2, -1);
                        drawStrSmall("\u00a7a+", x+PANEL_W-10, vyProp+2, -1);
                    } else if (vpr.isArrowProp) {
                        String val = vpr.valueGetter.get();
                        int vw = strWSmall(val);
                        drawStrSmall("\u00a77\u25c4", x+PANEL_W-18, vyProp+2, -1);
                        drawStrSmall(val, x+PANEL_W - 20 - vw, vyProp+2, -1);
                        drawStrSmall("\u00a77\u25ba", x+PANEL_W-10, vyProp+2, -1);
                    } else {
                        String val = vpr.valueGetter.get();
                        drawStrSmall(val, x+PANEL_W - strWSmall(val) - PAD, vyProp+2, -1);
                    }
                    drawnPxV += PROP_H;
                }
            }
        }
    }

    

    private int getModContentH(ModPanel p) {
        int px = 0;
        for (Module m : p.modules) {
            px += ROW_H;
            if (SnipinkoConfig.moduleOpen.contains(m.getName()))
                px += getVisibleProps(m).size() * PROP_H;
        }
        int maxPx = Math.max(5*ROW_H, height - p.y - TITLE_H - PAD*2);
        return Math.min(px, maxPx) + PAD*2;
    }

    private int getVisualContentH(VisualPanel vp) {
        int px = 0;
        for (VisualItem item : vp.items) {
            px += ROW_H;
            if (item.settingsOpen) {
                for (VisualProp vpr : item.props) if (vpr.isVisible()) px += PROP_H;
            }
        }
        // Cap to screen like ModPanels
        int maxPx = Math.max(5*ROW_H, height - vp.y - TITLE_H - PAD*2);
        return Math.min(px, maxPx) + PAD*2;
    }

    /** Total unclipped height — for scroll max calculation. */
    private int getVisualTotalH(VisualPanel vp) {
        int px = 0;
        for (VisualItem item : vp.items) {
            px += ROW_H;
            if (item.settingsOpen)
                for (VisualProp vpr : item.props) if (vpr.isVisible()) px += PROP_H;
        }
        return px;
    }

    private List<Property<?>> getVisibleProps(Module m) {
        List<Property<?>> all = Myau.propertyManager.properties.get(m.getClass());
        if (all == null) return Collections.emptyList();
        List<Property<?>> out = new ArrayList<>();
        for (Property<?> p : all) if (p.isVisible()) out.add(p);
        return out;
    }

    

    @Override
    protected void mouseClicked(int mx, int my, int btn) throws IOException {
        if (isSearchBarHit(mx, my)) {
            searchActive = true;
            return;
        }
        searchActive = false;
        if (typingProp != null) commitTyping();
        if (handleVisualClick(mx, my, btn)) return;
        for (int i = panels.size()-1; i >= 0; i--)
            if (handleModClick(panels.get(i), mx, my, btn)) return;
        super.mouseClicked(mx, my, btn);
    }

    private boolean handleModClick(ModPanel p, int mx, int my, int btn) {
        if (mx >= p.x && mx < p.x+PANEL_W && my >= p.y && my < p.y+TITLE_H) {
            if (btn == 0) {
                p.open = !p.open;
                if (p.open) SnipinkoConfig.panelOpen.add(p.name);
                else         SnipinkoConfig.panelOpen.remove(p.name);
                SnipinkoConfig.save();
            }
            return true;
        }
        if (!p.open || mx < p.x || mx >= p.x+PANEL_W) return false;

        int bodyY = p.y + TITLE_H + PAD;
        int botY  = p.y + TITLE_H + getModContentH(p) - PAD;
        if (my < bodyY || my >= botY) return false;

        int scroll = scrollMap.getOrDefault(p, 0);
        int drawnPx = -scroll * ROW_H;

        for (Module m : p.modules) {
            int vy = bodyY + drawnPx;
            if (vy >= bodyY && vy < botY && my >= vy && my < vy+ROW_H) {
                if (btn == 0) m.toggle();
                else if (btn == 1 && !getVisibleProps(m).isEmpty()) {
                    String n = m.getName();
                    if (SnipinkoConfig.moduleOpen.contains(n)) SnipinkoConfig.moduleOpen.remove(n);
                    else SnipinkoConfig.moduleOpen.add(n);
                }
                SnipinkoConfig.save();
                return true;
            }
            drawnPx += ROW_H;
            if (SnipinkoConfig.moduleOpen.contains(m.getName())) {
                for (Property<?> pr : getVisibleProps(m)) {
                    vy = bodyY + drawnPx;
                    if (vy >= bodyY && vy < botY && my >= vy && my < vy+PROP_H) {
                        clickProp(pr, btn);
                        return true;
                    }
                    drawnPx += PROP_H;
                }
            }
        }
        return false;
    }

    private void clickProp(Property<?> prop, int btn) {
        if (prop instanceof BooleanProperty) {
            ((BooleanProperty) prop).parseString(null);
        } else if (prop instanceof ModeProperty) {
            ModeProperty mp = (ModeProperty) prop;
            if (btn == 1) mp.previousMode(); else mp.nextMode();
        } else if (prop instanceof IntProperty) {
            IntProperty ip = (IntProperty) prop;
            ip.parseString(String.valueOf(ip.getValue() + (btn == 1 ? -1 : 1)));
        } else if (prop instanceof FloatProperty) {
            FloatProperty fp = (FloatProperty) prop;
            float newVal = fp.getValue() + (btn == 1 ? -0.1f : 0.1f);
            if (fp.getMinimum() != null) newVal = Math.max(fp.getMinimum(), newVal);
            if (fp.getMaximum() != null) newVal = Math.min(fp.getMaximum(), newVal);
            fp.parseString(String.format(Locale.US, "%.2f", newVal));
        } else if (prop instanceof PercentProperty) {
            PercentProperty pp = (PercentProperty) prop;
            pp.parseString(String.valueOf(Math.max(0, Math.min(100, pp.getValue() + (btn == 1 ? -5 : 5)))));
        } else if (prop instanceof myau.property.properties.TextProperty) {
            // Start typing mode for this field
            typingProp = (myau.property.properties.TextProperty) prop;
            typingBuffer = typingProp.getValue() == null ? "" : typingProp.getValue();
            typingCursorBlink = System.currentTimeMillis();
            return; // don't save yet
        }
        try { new myau.config.Config("default", false).save(); } catch (Exception ignored) {}
    }

    private boolean handleVisualClick(int mx, int my, int btn) {
        VisualPanel vp = visuals;
        if (mx >= vp.x && mx < vp.x+PANEL_W && my >= vp.y && my < vp.y+TITLE_H) {
            if (btn == 0) {
                vp.open = !vp.open;
                if (vp.open) SnipinkoConfig.panelOpen.add("Visuals");
                else          SnipinkoConfig.panelOpen.remove("Visuals");
                SnipinkoConfig.save();
            }
            return true;
        }
        if (!vp.open || mx < vp.x || mx >= vp.x+PANEL_W) return false;

        int bodyY = vp.y + TITLE_H + PAD;
        int botY  = vp.y + TITLE_H + getVisualContentH(vp) - PAD;
        if (my < bodyY || my >= botY) return false;

        int drawnClickV = -visualScroll * ROW_H;
        for (VisualItem item : vp.items) {
            int vy = bodyY + drawnClickV;
            if (vy >= bodyY && vy < botY && my >= vy && my < vy+ROW_H) {
                if (btn == 0 && !item.alwaysOn) item.setEnabled.accept(!item.enabled.getAsBoolean());
                else if (btn == 1) item.settingsOpen = !item.settingsOpen;
                SnipinkoConfig.save();
                return true;
            }
            drawnClickV += ROW_H;
            if (item.settingsOpen) {
                for (VisualProp vpr : item.props) {
                    if (!vpr.isVisible()) continue;
                    int vyP = bodyY + drawnClickV;
                    if (vyP >= bodyY && vyP < botY && my >= vyP && my < vyP+PROP_H) {
                        if (vpr.isSizeProp) {
                            int minusX = vp.x + PANEL_W - 18;
                            int plusX  = vp.x + PANEL_W - 10;
                            if (mx >= plusX) {
                                vpr.incr.run();
                                heldAction = vpr.incr; heldSince = System.currentTimeMillis(); lastRepeat = heldSince;
                            } else if (mx >= minusX) {
                                vpr.decr.run();
                                heldAction = vpr.decr; heldSince = System.currentTimeMillis(); lastRepeat = heldSince;
                            } else {
                                vpr.cycler.run();
                            }
                        } else if (vpr.isArrowProp) {
                            int arrowRX = vp.x + PANEL_W - 10;
                            int arrowLX = vp.x + PANEL_W - 18;
                            if (mx >= arrowRX) vpr.incr.run();
                            else if (mx >= arrowLX) vpr.decr.run();
                            else if (btn == 1) vpr.decr.run();
                            else vpr.incr.run();
                        } else {
                            vpr.cycler.run();
                        }
                        SnipinkoConfig.save();
                        return true;
                    }
                    drawnClickV += PROP_H;
                }
            }
        }
        return false;
    }

    

    @Override
    public void mouseClickMove(int mx, int my, int btn, long held) {
        if (draggingObj instanceof ModPanel) {
            ModPanel p = (ModPanel) draggingObj;
            p.x = mx - dragOffX; p.y = Math.max(0, my - dragOffY);
            SnipinkoConfig.panelPos.put(p.name, new int[]{p.x, p.y});
        } else if (draggingObj instanceof VisualPanel) {
            VisualPanel vp2 = (VisualPanel) draggingObj;
            vp2.x = mx - dragOffX; vp2.y = Math.max(0, my - dragOffY);
            SnipinkoConfig.panelPos.put("Visuals", new int[]{vp2.x, vp2.y});
        }
    }

    private void commitTyping() {
        if (typingProp == null) return;
        typingProp.parseString(typingBuffer);
        typingProp = null;
        typingBuffer = "";
        try { new myau.config.Config("default", false).save(); } catch (Exception ignored) {}
        SnipinkoConfig.save();
    }

    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        // ── Text property input ────────────────────────────────────────────
        if (typingProp != null) {
            if (keyCode == 28 || keyCode == 1) { // Enter or Escape → commit
                commitTyping();
            } else if (keyCode == 14) { // Backspace
                if (!typingBuffer.isEmpty())
                    typingBuffer = typingBuffer.substring(0, typingBuffer.length() - 1);
            } else if (typedChar >= ' ') {
                typingBuffer += typedChar;
            }
            return;
        }
        if (searchActive) {
            if (keyCode == 28) { // Enter → trigger search
                triggerSearch();
                searchActive = false;
            } else if (keyCode == 1) { // Escape → close GUI or deactivate bar
                if (!searchText.isEmpty()) {
                    searchText = "";
                    highlightTime.clear();
                } else {
                    searchActive = false;
                    super.keyTyped(typedChar, keyCode);
                }
            } else if (keyCode == 14) { // Backspace
                if (!searchText.isEmpty())
                    searchText = searchText.substring(0, searchText.length() - 1);
            } else if (typedChar >= ' ') {
                searchText += typedChar;
            }
            return; // consume all keys while search is active
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void mouseReleased(int mx, int my, int btn) {
        if (btn == 0 && draggingObj != null) { SnipinkoConfig.save(); draggingObj = null; }
        if (btn == 0) heldAction = null;
        super.mouseReleased(mx, my, btn);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int dWheel = Mouse.getEventDWheel();
        if (dWheel != 0) {
            int mx = Mouse.getEventX() * width  / mc.displayWidth;
            int my = height - Mouse.getEventY() * height / mc.displayHeight - 1;
            // Visuals panel scroll
            if (visuals.open && mx >= visuals.x && mx < visuals.x+PANEL_W
                             && my >= visuals.y+TITLE_H && my < visuals.y+TITLE_H+getVisualContentH(visuals)) {
                int totalPx = getVisualTotalH(visuals);
                int visiblePx = getVisualContentH(visuals) - PAD*2;
                int maxScroll = Math.max(0, (totalPx - visiblePx) / ROW_H);
                visualScroll = Math.max(0, Math.min(maxScroll, visualScroll + (dWheel > 0 ? -1 : 1)));
            } else {
                for (ModPanel p : panels) {
                    if (p.open && mx >= p.x && mx < p.x+PANEL_W
                               && my >= p.y+TITLE_H && my < p.y+TITLE_H+getModContentH(p)) {
                        int cur = scrollMap.getOrDefault(p, 0);
                        // Calculate total content pixels and visible pixels to set a real max
                        int totalPx = 0;
                        for (Module m2 : p.modules) {
                            totalPx += ROW_H;
                            if (SnipinkoConfig.moduleOpen.contains(m2.getName()))
                                totalPx += getVisibleProps(m2).size() * PROP_H;
                        }
                        int visiblePx = getModContentH(p) - PAD * 2;
                        int maxScroll = Math.max(0, (totalPx - visiblePx) / ROW_H);
                        scrollMap.put(p, Math.max(0, Math.min(maxScroll, cur + (dWheel > 0 ? -1 : 1))));
                        break;
                    }
                }
            }
        }
        if (Mouse.getEventButtonState() && Mouse.getEventButton() == 0) {
            int mx = Mouse.getEventX() * width  / mc.displayWidth;
            int my = height - Mouse.getEventY() * height / mc.displayHeight - 1;
            if (mx >= visuals.x && mx < visuals.x+PANEL_W && my >= visuals.y && my < visuals.y+TITLE_H) {
                draggingObj = visuals;
                dragOffX = mx - visuals.x; dragOffY = my - visuals.y;
                return;
            }
            for (int i = panels.size()-1; i >= 0; i--) {
                ModPanel p = panels.get(i);
                if (mx >= p.x && mx < p.x+PANEL_W && my >= p.y && my < p.y+TITLE_H) {
                    draggingObj = p;
                    dragOffX = mx - p.x; dragOffY = my - p.y;
                    panels.remove(i); panels.add(p);
                    break;
                }
            }
        }
    }

    @Override public boolean doesGuiPauseGame() { return false; }

    

    public static void drawRect(int x1, int y1, int x2, int y2, int argb) {
        if ((argb >>> 24) == 0) return;
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableAlpha();
        GlStateManager.color(((argb>>16)&0xFF)/255f, ((argb>>8)&0xFF)/255f,
                (argb&0xFF)/255f, ((argb>>24)&0xFF)/255f);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x1,y1); GL11.glVertex2f(x1,y2);
        GL11.glVertex2f(x2,y2); GL11.glVertex2f(x2,y1);
        GL11.glEnd();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.resetColor();
    }

    
    private static int titleColor() {
        return "glass".equals(SnipinkoConfig.guiStyle) ? 0xAA000000 : 0xFF0D0D0D;
    }
    private static int bodyColor() {
        return "glass".equals(SnipinkoConfig.guiStyle) ? 0x88000000 : 0xFF111111;
    }
    
    private static int themeColorTint() {
        int a = Math.min(255, Math.max(0, SnipinkoConfig.guiOpacity));
        int theme = SnipinkoConfig.theme.argb(0xFF);
        return ((a << 24) & 0xFF000000) | (theme & 0x00FFFFFF);
    }
    private static int propBgColor(int theme) {
        if ("glass".equals(SnipinkoConfig.guiStyle)) return 0x44000000;
        int tr=(theme>>16)&0xFF, tg=(theme>>8)&0xFF, tb=theme&0xFF;
        return (0xFF<<24)|((tr/5)<<16)|((tg/5)<<8)|(tb/5);
    }
    
    private static int textColor(boolean enabled) {
        return enabled ? -1 : 0xFFAAAAAA;
    }
    
    private static int titleTextColor() { return -1; }
    private static boolean isRounded() {
        return true; // rounded corners on all styles
    }

    
    private void drawPanelBg(int x, int y, int w, int h, int argb) {
        RoundedUtils.drawRoundedRect(x, y, w, h, 6f, argb);
    }
    private void drawTitleBg(int x, int y, int w, int h, int argb) {
        RoundedUtils.drawRoundedRect(x, y, w, h, 6f, argb);
    }

    

    private static class ModPanel {
        final String name; final List<Module> modules;
        int x, y; boolean open;
        ModPanel(String n, List<Module> m, int[] p) { name=n; modules=m; x=p[0]; y=p[1]; }
    }

    private static class VisualPanel {
        final List<VisualItem> items = new ArrayList<>();
        int x, y; boolean open;
        VisualPanel(int[] p) { x=p[0]; y=p[1]; }
    }

    private static class VisualItem {
        final String name;
        final BooleanSupplier enabled;
        final Consumer<Boolean> setEnabled;
        final List<VisualProp> props = new ArrayList<>();
        boolean settingsOpen, alwaysOn;
        VisualItem(String n, BooleanSupplier e, Consumer<Boolean> s) { name=n; enabled=e; setEnabled=s; }
        void addProp(String n, Supplier<String> g, Runnable c) {
            props.add(new VisualProp(n, g, c, null, null, false, false, null));
        }
        void addSizeProp(String n, Supplier<String> g, Runnable incr, Runnable decr) {
            props.add(new VisualProp(n, g, incr, incr, decr, true, false, null));
        }
        
        void addArrowProp(String n, Supplier<String> g, Runnable next, Runnable prev) {
            props.add(new VisualProp(n, g, next, next, prev, false, true, null));
        }
        
        void addCondProp(String n, Supplier<String> g, Runnable c, BooleanSupplier visibleWhen) {
            props.add(new VisualProp(n, g, c, null, null, false, false, visibleWhen));
        }
        
        void addCondSizeProp(String n, Supplier<String> g, Runnable incr, Runnable decr, BooleanSupplier visibleWhen) {
            props.add(new VisualProp(n, g, incr, incr, decr, true, false, visibleWhen));
        }
        
        void addCondArrowProp(String n, Supplier<String> g, Runnable next, Runnable prev, BooleanSupplier visibleWhen) {
            props.add(new VisualProp(n, g, next, next, prev, false, true, visibleWhen));
        }
    }

    private static class VisualProp {
        final String name; final Supplier<String> valueGetter;
        final Runnable cycler, incr, decr;
        final boolean isSizeProp, isArrowProp;
        final BooleanSupplier visibleWhen; 
        VisualProp(String n, Supplier<String> g, Runnable c, Runnable i, Runnable d, boolean sz, boolean ap, BooleanSupplier vw) {
            name=n; valueGetter=g; cycler=c; incr=i; decr=d; isSizeProp=sz; isArrowProp=ap; visibleWhen=vw;
        }
        boolean isVisible() { return visibleWhen == null || visibleWhen.getAsBoolean(); }
    }

}
