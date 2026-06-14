// not rat bro XD
package com.snipinko;

import java.io.*;
import java.util.*;

public class SnipinkoConfig {

    
    public static SnipinkoTheme theme     = SnipinkoTheme.ORANGE;

    
    public static String  boundKey        = "RSHIFT";

    
    
    public static final Map<String, int[]> panelPos = new LinkedHashMap<>();
    static {
        panelPos.put("Combat",   new int[]{20,  40});
        panelPos.put("Movement", new int[]{140, 40});
        panelPos.put("Renders",  new int[]{260, 40});
        panelPos.put("Player",   new int[]{380, 40});
        panelPos.put("Misc",     new int[]{500, 40});
        panelPos.put("Visuals",  new int[]{620, 40});
    }

    
    public static final Set<String> panelOpen = new HashSet<>(); 

    
    public static boolean targetHudEnabled = false;
    public static int     targetHudX       = 10;
    public static int     targetHudY       = 100;
    public static float   targetHudScale   = 1.0f;
    public static String  targetHudStyle   = "uzi";
    public static String  targetHudAnimIn  = "pop";
    public static String  targetHudAnimOut = "fade";
    public static float   targetHudAnimDelay = 0.2f;
    public static String  targetHudFont    = "mc";

    // Cape
    public static boolean capeOnlyMe = false;

    // Animations
    public static boolean animationEnabled   = false;
    public static String  animationMode      = "VANILLA";
    public static int     animationScale     = 100;
    public static int     animationSwingSpeed = 6;

    // Session Info HUD
    public static boolean sessionInfoEnabled = false;
    public static boolean sessionInfoShowLabel = true; // show "Session ON"/"Session OFF" label
    public static int     sessionInfoX       = 2;
    public static int     sessionInfoY       = -1; // -1 = auto (bottom-left)
    public static String  sessionInfoFont    = "mc";
    public static float   sessionInfoSize    = 1.0f;
    public static boolean sessionInfoOutline = false;
    public static boolean sessionInfoShadow  = false;
    public static String  sessionInfoBg      = "shadow"; // shadow | none | blur | fill
    public static String  sessionInfoStyle   = "round";  // round | square
    public static boolean sessionInfoShowUser   = true;
    public static boolean sessionInfoShowTime   = true;
    public static boolean sessionInfoShowKills  = true;
    public static boolean sessionInfoShowServer = true;

    // GlowItemL (Visuals)
    public static int     glowItemColorIdx   = 0;    // 0=theme, 1-8 palette
    public static boolean glowItemFade       = false;
    public static int     glowItemFade2ndIdx = 1;    // 0=gray, 1-8 palette
    public static float   glowItemFadeSpeed  = 1.0f;
    public static float   glowItemWidth      = 3.0f;
    public static boolean glowItemGlowEnabled = false;
    public static float   glowItemGlowRadius  = 8.0f;
    public static int     sessionInfoColorIdx   = 0;  // 0=white, 1-8 palette

    
    public static String  guiFont            = "none";  
    public static boolean guiPanelOutline     = false;
    public static boolean guiPanelGlow        = false;
    public static boolean guiPanelShadow      = false;
    public static float   guiPanelGlowRadius  = 8.0f;
    public static String  settingsFont         = "mc";  

    
    public static boolean arrayListEnabled        = false;
    public static String  arrayListDirection      = "up";
    public static String  arrayListFont           = "mc";
    public static float   arrayListScale          = 1.0f;
    public static String  arrayListBg             = "full";
    public static boolean arrayListOutline        = false;
    public static boolean arrayListSuffixes       = false;
    public static boolean arrayListModuleColor    = false;
    public static int     arrayListModuleColorIdx = 0;    // 0=theme, 1-8=palette
    public static boolean arrayListFade           = false;
    public static float   arrayListFadeSpeed      = 1.8f;
    public static int     arrayListFade2ndColorIdx= 0;    // 0=gray, 1-8=palette
    public static boolean arrayListTextGlow       = false;
    public static float   arrayListGlowRadius     = 6.0f;
    public static boolean watermarkTextGlow       = false;
    public static float   watermarkGlowRadius     = 6.0f;
    public static boolean nameTagsTextGlow        = false;
    public static boolean sessionInfoTextGlow     = false;
    public static float   sessionInfoGlowRadius   = 6.0f;
    public static boolean notificationsTextGlow   = false;
    public static float   notificationsGlowRadius = 6.0f;
    public static boolean notificationsOutline    = true;
    public static boolean sbEditShowScoreboard    = true;


    public static boolean arrayListOpen           = false;

    
    public static boolean scaffoldBlocksEnabled   = true;
    public static boolean scaffoldBlocksOutline   = true;
    public static boolean scaffoldBlocksInventory = false;
    public static boolean scaffoldBlocksHotbar    = false;
    public static boolean scaffoldBlocksBg        = true;
    public static float   scaffoldBlocksSize      = 1.0f;
    public static int     scaffoldBlocksOpacity   = 220;
    public static String  scaffoldBlocksFont      = "mc";  
    public static int     scaffoldBlocksX         = -1;
    public static int     scaffoldBlocksY         = -1;

    // ESP fade wave
    public static boolean espFade           = false;
    public static float   espFadeSpeed      = 1.8f;
    public static int     espFade2ndColorIdx= 0;
    // ESP hat settings
    public static float   espHatSize        = 1.0f;
    public static float   espHatOpacity     = 0.85f;

    // TargetESP fade wave
    public static boolean targetEspFade           = false;
    public static float   targetEspFadeSpeed      = 1.8f;
    public static int     targetEspFade2ndColorIdx= 0;

    
    public static boolean blockOutlineUseTheme     = true;
    public static int     blockOutlineColor        = 0xFFFFFF;   
    public static boolean blockOutlineOnlyScaffold = false;
    public static String  blockOutlineRenderStyle  = "outline"; 
    public static int     blockOutlineOpacity      = 180;        
    public static float   blockOutlineFadeMs       = 0.1f;       

    
    public static boolean notificationsEnabled  = false;
    public static String  notificationsDir      = "right";
    public static float   notificationsSize     = 1.0f;
    public static int     notificationsOpacity  = 220;
    public static int     notificationsDuration = 1000;
    public static String  notificationsAnimIn   = "pop";
    public static String  notificationsAnimOut  = "fade";
    public static float   notificationsFadeIn   = 0.3f;
    public static float   notificationsFadeOut  = 0.3f;
    public static String  notificationsFont     = "mc";
    public static String  notificationsBg       = "blur"; // "blur" or "none"
    public static int     notificationsColorIdx = 0;      // 0=theme, 1-8=palette

    
    public static String guiStyle = "black"; 
    public static int    guiOpacity = 0;     

    
    public static boolean watermarkEnabled   = false;
    public static String  watermarkStyle     = "text";  // "text" or "logo"
    public static float   logoSize           = 1.0f;    // logo scale multiplier
    public static int     logoOpacity        = 255;     // logo opacity 0-255
    public static boolean watermarkUseTheme  = true;
    public static int     watermarkColor     = 0xFFFFFF;
    public static float   watermarkSize      = 1.0f;
    public static boolean watermarkShowClient = false;
    public static int     watermarkThickness = 1;
    public static String  watermarkBg        = "none";
    public static boolean watermarkOutline   = false;
    public static boolean watermarkLowercase = false;
    public static boolean watermarkFade      = false;
    public static float   watermarkFadeSpeed = 1.8f;
    public static int     watermarkFade2ndColorIdx = 0;
    // Watermark position (drag) and size step
    public static int     watermarkX           = 4;
    public static int     watermarkY           = 4;
    // Scoreboard overlay
    public static int     scoreboardX          = -1;
    public static int     scoreboardY          = -1;
    public static float   scoreboardScale      = 1.0f;

    // BreakProgress color
    public static int     breakProgressColorIdx = 0;  // 0=theme, 1-8=palette

    // ArrayList suffix color
    public static int     arrayListSufColorIdx  = 0;  // 0=theme, 1-8=palette

    // Settings color — color of the accent bar on the left of property rows (0=theme, 1-8=palette)
    public static int settingsColorIdx = 0;

    // Hider — module names hidden from ArrayList (empty = all shown)
    public static final java.util.Set<String> arrayListHidden = new java.util.LinkedHashSet<>();

    
    
    public static final Set<String> moduleOpen = new HashSet<>();

    
    private static File configFile;

    public static void init(File configDir) {
        configFile = new File(configDir, "snipinko.properties");
        load();
    }

    public static void save() {
        if (configFile == null) return;
        try (PrintWriter w = new PrintWriter(new FileWriter(configFile))) {
            w.println("theme="              + theme.name());
            w.println("boundKey="           + boundKey);
            w.println("targetHudEnabled="   + targetHudEnabled);
            w.println("targetHudX="         + targetHudX);
            w.println("targetHudY="         + targetHudY);
            w.println("targetHudScale="     + targetHudScale);
            w.println("targetHudStyle="     + targetHudStyle);
            w.println("targetHudAnimIn="    + targetHudAnimIn);
            w.println("targetHudAnimOut="   + targetHudAnimOut);
            w.println("targetHudAnimDelay=" + targetHudAnimDelay);
            w.println("targetHudFont="      + targetHudFont);
            w.println("capeOnlyMe=" + capeOnlyMe);
            w.println("animationEnabled=" + animationEnabled);
            w.println("animationMode=" + animationMode);
            w.println("animationScale=" + animationScale);
            w.println("animationSwingSpeed=" + animationSwingSpeed);
            w.println("sessionInfoEnabled=" + sessionInfoEnabled);
            w.println("sessionInfoShowLabel=" + sessionInfoShowLabel);
            w.println("sessionInfoX="       + sessionInfoX);
            w.println("sessionInfoY="       + sessionInfoY);
            w.println("sessionInfoFont="    + sessionInfoFont);
            w.println("sessionInfoSize="    + sessionInfoSize);
            w.println("sessionInfoOutline=" + sessionInfoOutline);
            w.println("sessionInfoShadow="  + sessionInfoShadow);
            w.println("sessionInfoShadow="  + sessionInfoShadow);
            w.println("sessionInfoBg="      + sessionInfoBg);
            w.println("sessionInfoStyle="   + sessionInfoStyle);
            w.println("sessionInfoShowUser="  + sessionInfoShowUser);
            w.println("sessionInfoShowTime="  + sessionInfoShowTime);
            w.println("sessionInfoShowKills=" + sessionInfoShowKills);
            w.println("sessionInfoShowServer=" + sessionInfoShowServer);
            w.println("glowItemColorIdx="  + glowItemColorIdx);
            w.println("glowItemFade="      + glowItemFade);
            w.println("glowItemFade2ndIdx=" + glowItemFade2ndIdx);
            w.println("glowItemFadeSpeed=" + glowItemFadeSpeed);
            w.println("glowItemWidth="     + glowItemWidth);
            w.println("glowItemGlowEnabled=" + glowItemGlowEnabled);
            w.println("glowItemGlowRadius="  + glowItemGlowRadius);
            w.println("sessionInfoColorIdx="  + sessionInfoColorIdx);
            w.println("guiFont="            + guiFont);
            w.println("guiPanelOutline="     + guiPanelOutline);
            w.println("guiPanelGlow="        + guiPanelGlow);
            w.println("guiPanelShadow="      + guiPanelShadow);
            w.println("guiPanelGlowRadius="  + guiPanelGlowRadius);
            w.println("settingsFont="          + settingsFont);
            w.println("arrayListEnabled="   + arrayListEnabled);
            w.println("arrayListDirection=" + arrayListDirection);
            w.println("arrayListFont="      + arrayListFont);
            w.println("arrayListScale="     + arrayListScale);
            w.println("arrayListBg="        + arrayListBg);
            w.println("arrayListOutline="        + arrayListOutline);
            w.println("arrayListSuffixes="       + arrayListSuffixes);
            w.println("arrayListModuleColor="    + arrayListModuleColor);
            w.println("arrayListModuleColorIdx=" + arrayListModuleColorIdx);
            w.println("arrayListFade="           + arrayListFade);
            w.println("arrayListFadeSpeed="      + arrayListFadeSpeed);
            w.println("arrayListFade2ndColorIdx="+ arrayListFade2ndColorIdx);
            w.println("arrayListTextGlow="     + arrayListTextGlow);
            w.println("arrayListGlowRadius="   + arrayListGlowRadius);
            w.println("watermarkTextGlow="     + watermarkTextGlow);
            w.println("watermarkGlowRadius="   + watermarkGlowRadius);
            w.println("nameTagsTextGlow="      + nameTagsTextGlow);
            w.println("sessionInfoTextGlow="   + sessionInfoTextGlow);
            w.println("sessionInfoGlowRadius=" + sessionInfoGlowRadius);
            w.println("notificationsTextGlow=" + notificationsTextGlow);
            w.println("notificationsGlowRadius=" + notificationsGlowRadius);
            w.println("notificationsOutline="  + notificationsOutline);
            w.println("sbEditShowScoreboard=" + sbEditShowScoreboard);
            w.println("scaffoldBlocksEnabled="   + scaffoldBlocksEnabled);
            w.println("scaffoldBlocksOutline="   + scaffoldBlocksOutline);
            w.println("scaffoldBlocksInventory=" + scaffoldBlocksInventory);
            w.println("scaffoldBlocksHotbar="    + scaffoldBlocksHotbar);
            w.println("scaffoldBlocksBg="        + scaffoldBlocksBg);
            w.println("scaffoldBlocksSize="      + scaffoldBlocksSize);
            w.println("scaffoldBlocksOpacity="   + scaffoldBlocksOpacity);
            w.println("scaffoldBlocksFont="       + scaffoldBlocksFont);
            w.println("scaffoldBlocksX="         + scaffoldBlocksX);
            w.println("scaffoldBlocksY="         + scaffoldBlocksY);
            w.println("blockOutlineUseTheme="     + blockOutlineUseTheme);
            w.println("blockOutlineColor="        + blockOutlineColor);
            w.println("blockOutlineOnlyScaffold=" + blockOutlineOnlyScaffold);
            w.println("blockOutlineRenderStyle="  + blockOutlineRenderStyle);
            w.println("blockOutlineOpacity="       + blockOutlineOpacity);
            w.println("blockOutlineFadeMs="         + blockOutlineFadeMs);
            w.println("espFade="           + espFade);
            w.println("espFadeSpeed="      + espFadeSpeed);
            w.println("espFade2ndColorIdx="+ espFade2ndColorIdx);
            w.println("espHatSize="        + espHatSize);
            w.println("espHatOpacity="     + espHatOpacity);
            w.println("targetEspFade="            + targetEspFade);
            w.println("targetEspFadeSpeed="       + targetEspFadeSpeed);
            w.println("targetEspFade2ndColorIdx=" + targetEspFade2ndColorIdx);
            w.println("guiStyle=" + guiStyle);
            w.println("guiOpacity=" + guiOpacity);
            w.println("notificationsEnabled="  + notificationsEnabled);
            w.println("notificationsDir="      + notificationsDir);
            w.println("notificationsSize="     + notificationsSize);
            w.println("notificationsOpacity="  + notificationsOpacity);
            w.println("notificationsDuration=" + notificationsDuration);
            w.println("notificationsAnimIn="   + notificationsAnimIn);
            w.println("notificationsAnimOut="  + notificationsAnimOut);
            w.println("notificationsFadeIn="   + notificationsFadeIn);
            w.println("notificationsFadeOut="  + notificationsFadeOut);
            w.println("notificationsFont="     + notificationsFont);
            w.println("notificationsBg="       + notificationsBg);
            w.println("notificationsColorIdx=" + notificationsColorIdx);
            w.println("watermarkEnabled="    + watermarkEnabled);
            w.println("watermarkStyle="      + watermarkStyle);
            w.println("logoSize="            + logoSize);
            w.println("logoOpacity="         + logoOpacity);
            w.println("watermarkUseTheme="   + watermarkUseTheme);
            w.println("watermarkColor="      + watermarkColor);
            w.println("watermarkSize="       + watermarkSize);
            w.println("watermarkShowClient=" + watermarkShowClient);
            w.println("watermarkThickness="  + watermarkThickness);
            w.println("watermarkBg="         + watermarkBg);
            w.println("watermarkOutline="    + watermarkOutline);
            w.println("watermarkLowercase="  + watermarkLowercase);
            w.println("watermarkFade="             + watermarkFade);
            w.println("watermarkFadeSpeed="        + watermarkFadeSpeed);
            w.println("watermarkFade2ndColorIdx="  + watermarkFade2ndColorIdx);
            w.println("watermarkX="             + watermarkX);
            w.println("watermarkY="             + watermarkY);
            w.println("scoreboardX="            + scoreboardX);
            w.println("scoreboardY="            + scoreboardY);
            w.println("scoreboardScale="        + scoreboardScale);
            w.println("breakProgressColorIdx=" + breakProgressColorIdx);
            w.println("arrayListSufColorIdx=" + arrayListSufColorIdx);
            w.println("settingsColorIdx=" + settingsColorIdx);
            w.println("hiderHidden=" + String.join(",", arrayListHidden));
            
            for (Map.Entry<String, int[]> e : panelPos.entrySet())
                w.println("panel." + e.getKey() + "=" + e.getValue()[0] + "," + e.getValue()[1]);
        } catch (IOException e) { e.printStackTrace(); }
    }

    private static void load() {
        if (configFile == null || !configFile.exists()) return;
        try (BufferedReader r = new BufferedReader(new FileReader(configFile))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int eq = line.indexOf('=');
                if (eq < 0) continue;
                String k = line.substring(0, eq).trim();
                String v = line.substring(eq + 1).trim();
                switch (k) {
                    case "theme":            theme            = SnipinkoTheme.fromName(v); break;
                    case "boundKey":         boundKey         = v; break;
                    case "targetHudEnabled": targetHudEnabled = Boolean.parseBoolean(v); break;
                    case "targetHudX":       targetHudX       = pi(v, 10); break;
                    case "targetHudY":       targetHudY       = pi(v, 100); break;
                    case "targetHudScale":   targetHudScale   = pf(v, 1.0f); break;
                    case "targetHudStyle":   targetHudStyle   = v; break;
                    case "targetHudAnimIn":  targetHudAnimIn  = v; break;
                    case "targetHudAnimOut": targetHudAnimOut = v; break;
                    case "targetHudAnimDelay": targetHudAnimDelay = pf(v, 0.2f); break;
                    case "targetHudFont":    targetHudFont    = v; break;
                    case "capeOnlyMe": capeOnlyMe = Boolean.parseBoolean(v); break;
                    case "animationEnabled": animationEnabled = Boolean.parseBoolean(v); break;
                    case "animationMode": animationMode = v; break;
                    case "animationScale": animationScale = pi(v, 100); break;
                    case "animationSwingSpeed": animationSwingSpeed = pi(v, 6); break;
                    case "sessionInfoEnabled": sessionInfoEnabled = Boolean.parseBoolean(v); break;
                    case "sessionInfoShowLabel": sessionInfoShowLabel = Boolean.parseBoolean(v); break;
                    case "sessionInfoX":       sessionInfoX       = pi(v, 2); break;
                    case "sessionInfoY":       sessionInfoY       = pi(v, -1); break;
                    case "sessionInfoFont":    sessionInfoFont    = v; break;
                    case "sessionInfoSize":    sessionInfoSize    = pf(v, 1.0f); break;
                    case "sessionInfoOutline": sessionInfoOutline = Boolean.parseBoolean(v); break;
                    case "sessionInfoShadow":  sessionInfoShadow  = Boolean.parseBoolean(v); break;
                    case "sessionInfoBg":      sessionInfoBg      = v; break;
                    case "sessionInfoStyle":   sessionInfoStyle   = v; break;
                    case "sessionInfoShowUser":  sessionInfoShowUser  = Boolean.parseBoolean(v); break;
                    case "sessionInfoShowTime":  sessionInfoShowTime  = Boolean.parseBoolean(v); break;
                    case "sessionInfoShowKills": sessionInfoShowKills = Boolean.parseBoolean(v); break;
                    case "sessionInfoShowServer": sessionInfoShowServer = Boolean.parseBoolean(v); break;
                    case "glowItemColorIdx":  glowItemColorIdx  = pi(v, 0); break;
                    case "glowItemFade":      glowItemFade      = Boolean.parseBoolean(v); break;
                    case "glowItemFade2ndIdx": glowItemFade2ndIdx = pi(v, 1); break;
                    case "glowItemFadeSpeed": glowItemFadeSpeed = pf(v, 1.0f); break;
                    case "glowItemWidth":     glowItemWidth     = pf(v, 3.0f); break;
                    case "glowItemGlowEnabled": glowItemGlowEnabled = Boolean.parseBoolean(v); break;
                    case "glowItemGlowRadius":  glowItemGlowRadius  = pf(v, 8.0f); break;
                    case "sessionInfoColorIdx":  sessionInfoColorIdx  = pi(v, 0); break;
                    case "guiFont":           guiFont           = v; break;
                    case "guiPanelOutline":   guiPanelOutline   = Boolean.parseBoolean(v); break;
                    case "guiPanelGlow":      guiPanelGlow      = Boolean.parseBoolean(v); break;
                    case "guiPanelShadow":     guiPanelShadow     = Boolean.parseBoolean(v); break;
                    case "guiPanelGlowRadius": guiPanelGlowRadius = Float.parseFloat(v.replace(',', '.')); break;
                    case "settingsFont":       settingsFont       = v; break;
                    case "arrayListEnabled":   arrayListEnabled   = Boolean.parseBoolean(v); break;
                    case "arrayListDirection": arrayListDirection = v; break;
                    case "arrayListFont":      arrayListFont      = v; break;
                    case "arrayListScale":     arrayListScale     = pf(v, 1.0f); break;
                    case "arrayListBg":        arrayListBg        = v; break;
                    case "arrayListOutline":   arrayListOutline   = Boolean.parseBoolean(v); break;
                    case "arrayListSuffixes":       arrayListSuffixes       = Boolean.parseBoolean(v); break;
                    case "arrayListModuleColor":    arrayListModuleColor    = Boolean.parseBoolean(v); break;
                    case "arrayListModuleColorIdx": arrayListModuleColorIdx = pi(v, 0); break;
                    case "arrayListFade":           arrayListFade           = Boolean.parseBoolean(v); break;
                    case "arrayListFadeSpeed":      arrayListFadeSpeed      = pf(v, 1.8f); break;
                    case "arrayListFade2ndColorIdx":arrayListFade2ndColorIdx= pi(v, 0); break;
                    case "scaffoldBlocksEnabled":   scaffoldBlocksEnabled   = Boolean.parseBoolean(v); break;
                    case "scaffoldBlocksOutline":   scaffoldBlocksOutline   = Boolean.parseBoolean(v); break;
                    case "scaffoldBlocksInventory": scaffoldBlocksInventory = Boolean.parseBoolean(v); break;
                    case "scaffoldBlocksHotbar":    scaffoldBlocksHotbar    = Boolean.parseBoolean(v); break;
                    case "scaffoldBlocksBg":        scaffoldBlocksBg        = Boolean.parseBoolean(v); break;
                    case "scaffoldBlocksSize":      scaffoldBlocksSize      = pf(v, 1.0f); break;
                    case "scaffoldBlocksOpacity":   scaffoldBlocksOpacity   = pi(v, 220); break;
                    case "scaffoldBlocksFont":      scaffoldBlocksFont      = v; break;
                    case "scaffoldBlocksX":         scaffoldBlocksX         = pi(v, -1); break;
                    case "scaffoldBlocksY":         scaffoldBlocksY         = pi(v, -1); break;
                    case "blockOutlineUseTheme":     blockOutlineUseTheme     = Boolean.parseBoolean(v); break;
                    case "blockOutlineColor":        blockOutlineColor        = pi(v, 0xFFFFFF); break;
                    case "blockOutlineOnlyScaffold": blockOutlineOnlyScaffold = Boolean.parseBoolean(v); break;
                    case "blockOutlineRenderStyle":  blockOutlineRenderStyle  = v; break;
                    case "blockOutlineOpacity":      blockOutlineOpacity      = pi(v, 180); break;
                    case "blockOutlineFadeMs":       blockOutlineFadeMs       = pf(v, 2.0f); break;
                    case "espFade":           espFade           = Boolean.parseBoolean(v); break;
                    case "espFadeSpeed":      espFadeSpeed      = pf(v, 1.8f); break;
                    case "espFade2ndColorIdx":espFade2ndColorIdx= pi(v, 0); break;
                    case "espHatSize":        espHatSize        = pf(v, 1.0f); break;
                    case "espHatOpacity":     espHatOpacity     = pf(v, 0.85f); break;
                    case "targetEspFade":            targetEspFade            = Boolean.parseBoolean(v); break;
                    case "targetEspFadeSpeed":       targetEspFadeSpeed       = pf(v, 1.8f); break;
                    case "targetEspFade2ndColorIdx": targetEspFade2ndColorIdx = pi(v, 0); break;
                    case "guiStyle": guiStyle = v; break;
                    case "guiOpacity": guiOpacity = pi(v, 0); break;
                    case "notificationsEnabled":  notificationsEnabled  = Boolean.parseBoolean(v); break;
                    case "notificationsDir":      notificationsDir      = v; break;
                    case "notificationsSize":     notificationsSize     = pf(v, 1.0f); break;
                    case "notificationsOpacity":  notificationsOpacity  = pi(v, 220); break;
                    case "notificationsDuration": notificationsDuration = pi(v, 1000); break;
                    case "notificationsAnimIn":   notificationsAnimIn   = v; break;
                    case "notificationsAnimOut":  notificationsAnimOut  = v; break;
                    case "notificationsFadeIn":   notificationsFadeIn   = pf(v, 0.3f); break;
                    case "notificationsFadeOut":  notificationsFadeOut  = pf(v, 0.3f); break;
                    case "notificationsFont":     notificationsFont     = v; break;
                    case "notificationsBg":       notificationsBg       = v; break;
                    case "notificationsColorIdx": notificationsColorIdx = pi(v, 0); break;
                    case "watermarkEnabled":    watermarkEnabled    = Boolean.parseBoolean(v); break;
                    case "watermarkStyle":      watermarkStyle      = v; break;
                    case "logoSize":            logoSize            = pf(v, 1.0f); break;
                    case "logoOpacity":         logoOpacity         = pi(v, 255); break;
                    case "watermarkUseTheme":   watermarkUseTheme   = Boolean.parseBoolean(v); break;
                    case "watermarkColor":      watermarkColor      = pi(v, 0xFFFFFF); break;
                    case "watermarkSize":       watermarkSize       = pf(v, 1.0f); break;
                    case "watermarkShowClient": watermarkShowClient = Boolean.parseBoolean(v); break;
                    case "watermarkThickness":  watermarkThickness  = pi(v, 1); break;
                    case "watermarkBg":         watermarkBg         = v; break;
                    case "watermarkOutline":    watermarkOutline    = Boolean.parseBoolean(v); break;
                    case "watermarkLowercase":  watermarkLowercase  = Boolean.parseBoolean(v); break;
                    case "watermarkFade":            watermarkFade            = Boolean.parseBoolean(v); break;
                    case "watermarkFadeSpeed":       watermarkFadeSpeed       = pf(v, 1.8f); break;
                    case "watermarkFade2ndColorIdx": watermarkFade2ndColorIdx = pi(v, 0); break;
                    case "watermarkX":              watermarkX              = pi(v, 4); break;
                    case "watermarkY":              watermarkY              = pi(v, 4); break;
                    case "scoreboardX":             scoreboardX             = pi(v, -1); break;
                    case "scoreboardY":             scoreboardY             = pi(v, -1); break;
                    case "scoreboardScale":         scoreboardScale         = pf(v, 1.0f); break;
                    case "breakProgressColorIdx": breakProgressColorIdx = pi(v, 0); break;
                    case "arrayListSufColorIdx":  arrayListSufColorIdx  = pi(v, 0); break;
                    case "arrayListTextGlow":     arrayListTextGlow     = Boolean.parseBoolean(v); break;
                    case "arrayListGlowRadius":   arrayListGlowRadius   = pf(v, 6.0f); break;
                    case "watermarkTextGlow":     watermarkTextGlow     = Boolean.parseBoolean(v); break;
                    case "watermarkGlowRadius":   watermarkGlowRadius   = pf(v, 6.0f); break;
                    case "nameTagsTextGlow":      nameTagsTextGlow      = Boolean.parseBoolean(v); break;
                    case "sessionInfoTextGlow":   sessionInfoTextGlow   = Boolean.parseBoolean(v); break;
                    case "sessionInfoGlowRadius": sessionInfoGlowRadius = pf(v, 6.0f); break;
                    case "notificationsTextGlow": notificationsTextGlow = Boolean.parseBoolean(v); break;
                    case "notificationsGlowRadius": notificationsGlowRadius = pf(v, 6.0f); break;
                    case "notificationsOutline":  notificationsOutline  = Boolean.parseBoolean(v); break;
                    case "sbEditShowScoreboard": sbEditShowScoreboard = Boolean.parseBoolean(v); break;
                    case "settingsColorIdx": settingsColorIdx = pi(v, 0); break;
                    case "hiderHidden":
                        arrayListHidden.clear();
                        if (!v.isEmpty()) for (String s : v.split(",")) arrayListHidden.add(s.trim());
                        break;
                    default:
                        if (k.startsWith("panel.")) {
                            String cat = k.substring(6);
                            String[] parts = v.split(",");
                            if (parts.length == 2 && panelPos.containsKey(cat))
                                panelPos.put(cat, new int[]{pi(parts[0], 20), pi(parts[1], 40)});
                        }
                }
            }
        } catch (IOException e) { e.printStackTrace(); }
    }

    private static int   pi(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return def; }
    }
    private static float pf(String s, float def) {
        try { return Float.parseFloat(s.trim()); } catch (Exception e) { return def; }
    }
}

