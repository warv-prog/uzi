// not rat bro XD
package myau.config;

import com.google.gson.*;
import com.snipinko.SnipinkoConfig;
import com.snipinko.SnipinkoTheme;
import myau.Myau;
import myau.mixin.IAccessorMinecraft;
import myau.module.Module;
import myau.util.ChatUtil;
import myau.property.Property;
import net.minecraft.client.Minecraft;

import java.io.*;
import java.util.ArrayList;
import java.util.Map;

public class Config {
    public static Minecraft mc = Minecraft.getMinecraft();
    public static Gson gson = new GsonBuilder().setPrettyPrinting().create();
    public String name;
    public File file;

    public static String lastConfig;

    public Config(String name, boolean newConfig) {
        this.name = name;
        lastConfig = name;
        if (name.equals("!") || name.equals("default")) {
            this.name = "default";
        }
        this.file = new File("./config/Myau/", String.format("%s.json", this.name));
        try {
            file.getParentFile().mkdirs();
            if (newConfig) {
                ((IAccessorMinecraft) mc).getLogger().info(String.format("Created: %s", this.file.getName()));
            }
        } catch (Exception e) {
            ((IAccessorMinecraft) mc).getLogger().error(e.getMessage());
        }
    }

    // ── Save ──────────────────────────────────────────────────────────────────

    public void save() {
        try {
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }

            JsonObject root = new JsonObject();

            // ── Modules ───────────────────────────────────────────────────────
            for (Module module : Myau.moduleManager.modules.values()) {
                JsonObject moduleObject = new JsonObject();
                moduleObject.addProperty("toggled", module.isEnabled());
                moduleObject.addProperty("key", module.getKey());
                moduleObject.addProperty("hidden", module.isHidden());

                ArrayList<Property<?>> list = Myau.propertyManager.properties.get(module.getClass());
                if (list != null) {
                    for (Property<?> property : list) {
                        try {
                            property.write(moduleObject);
                        } catch (Exception e) {
                            ((IAccessorMinecraft) mc).getLogger().warn(
                                String.format("Failed to save property %s for module %s",
                                    property.getName(), module.getName()));
                        }
                    }
                }
                root.add(module.getName(), moduleObject);
            }

            // ── SnipinkoConfig (Visuals / GUI settings) ───────────────────────
            root.add("_snipinko", buildSnipinkoJson());

            PrintWriter pw = new PrintWriter(new FileWriter(file));
            pw.println(gson.toJson(root));
            pw.close();

            // Keep snipinko.properties in sync so the next game launch sees current values
            SnipinkoConfig.save();

        } catch (IOException e) {
            ((IAccessorMinecraft) mc).getLogger().error("Error saving config: " + e.getMessage());
            ChatUtil.sendFormatted(String.format("%sConfig couldn't be saved (&c&o%s&r)&r",
                Myau.clientName, file.getName()));
        }
    }

    // ── Load ──────────────────────────────────────────────────────────────────

    public void load() {
        try {
            if (!file.exists()) {
                save();
                return;
            }

            JsonElement parsed = new JsonParser().parse(new BufferedReader(new FileReader(file)));
            if (parsed == null || !parsed.isJsonObject()) {
                ChatUtil.sendFormatted(String.format("%sInvalid config format (&c&o%s&r)&r",
                    Myau.clientName, file.getName()));
                return;
            }

            JsonObject jsonObject = parsed.getAsJsonObject();

            // ── Modules ───────────────────────────────────────────────────────
            for (Module module : Myau.moduleManager.modules.values()) {
                JsonElement moduleEl = jsonObject.get(module.getName());
                if (moduleEl != null && moduleEl.isJsonObject()) {
                    JsonObject object = moduleEl.getAsJsonObject();

                    ArrayList<Property<?>> list = Myau.propertyManager.properties.get(module.getClass());
                    if (list != null) {
                        for (Property<?> property : list) {
                            if (object.has(property.getName())) {
                                try {
                                    property.read(object);
                                } catch (Exception e) {
                                    ((IAccessorMinecraft) mc).getLogger().warn(
                                        String.format("Failed to load property %s for module %s",
                                            property.getName(), module.getName()));
                                }
                            }
                        }
                    }

                    if (object.has("toggled")) {
                        JsonElement toggled = object.get("toggled");
                        if (toggled != null && toggled.isJsonPrimitive())
                            module.setEnabled(toggled.getAsBoolean());
                    }
                    if (object.has("key")) {
                        JsonElement key = object.get("key");
                        if (key != null && key.isJsonPrimitive())
                            module.setKey(key.getAsInt());
                    }
                    if (object.has("hidden")) {
                        JsonElement hidden = object.get("hidden");
                        if (hidden != null && hidden.isJsonPrimitive())
                            module.setHidden(hidden.getAsBoolean());
                    }
                }
            }

            // ── SnipinkoConfig (Visuals / GUI settings) ───────────────────────
            JsonElement snipEl = jsonObject.get("_snipinko");
            if (snipEl != null && snipEl.isJsonObject()) {
                applySnipinkoJson(snipEl.getAsJsonObject());
                // Persist back to snipinko.properties so the next restart picks it up
                SnipinkoConfig.save();
            }

        } catch (FileNotFoundException e) {
            ChatUtil.sendFormatted(String.format("%sConfig file not found (&c&o%s&r)&r",
                Myau.clientName, file.getName()));
        } catch (JsonSyntaxException e) {
            ChatUtil.sendFormatted(String.format("%sConfig has invalid JSON syntax (&c&o%s&r)&r",
                Myau.clientName, file.getName()));
            ((IAccessorMinecraft) mc).getLogger().error("JSON Syntax Error: " + e.getMessage());
        } catch (Exception e) {
            ((IAccessorMinecraft) mc).getLogger().error("Error loading config: " + e.getMessage());
            ChatUtil.sendFormatted(String.format("%sConfig couldn't be loaded (&c&o%s&r)&r",
                Myau.clientName, file.getName()));
        }
    }

    // ── Helpers — build / apply SnipinkoConfig JSON ───────────────────────────

    private static JsonObject buildSnipinkoJson() {
        JsonObject s = new JsonObject();
        s.addProperty("theme",                        SnipinkoConfig.theme.name());
        s.addProperty("boundKey",                     SnipinkoConfig.boundKey);
        s.addProperty("guiFont",                      SnipinkoConfig.guiFont);
        s.addProperty("guiPanelOutline",              SnipinkoConfig.guiPanelOutline);
        s.addProperty("guiStyle",                     SnipinkoConfig.guiStyle);
        s.addProperty("guiOpacity",                   SnipinkoConfig.guiOpacity);
        s.addProperty("settingsFont",                 SnipinkoConfig.settingsFont);
        s.addProperty("settingsColorIdx",             SnipinkoConfig.settingsColorIdx);

        // ArrayList
        s.addProperty("arrayListEnabled",             SnipinkoConfig.arrayListEnabled);
        s.addProperty("arrayListDirection",           SnipinkoConfig.arrayListDirection);
        s.addProperty("arrayListFont",                SnipinkoConfig.arrayListFont);
        s.addProperty("arrayListScale",               SnipinkoConfig.arrayListScale);
        s.addProperty("arrayListBg",                  SnipinkoConfig.arrayListBg);
        s.addProperty("arrayListOutline",             SnipinkoConfig.arrayListOutline);
        s.addProperty("arrayListSuffixes",            SnipinkoConfig.arrayListSuffixes);
        s.addProperty("arrayListModuleColor",         SnipinkoConfig.arrayListModuleColor);
        s.addProperty("arrayListModuleColorIdx",      SnipinkoConfig.arrayListModuleColorIdx);
        s.addProperty("arrayListFade",                SnipinkoConfig.arrayListFade);
        s.addProperty("arrayListFadeSpeed",           SnipinkoConfig.arrayListFadeSpeed);
        s.addProperty("arrayListFade2ndColorIdx",     SnipinkoConfig.arrayListFade2ndColorIdx);
        s.addProperty("arrayListSufColorIdx",         SnipinkoConfig.arrayListSufColorIdx);
        s.addProperty("arrayListHidden",              String.join(",", SnipinkoConfig.arrayListHidden));

        // Watermark
        s.addProperty("watermarkEnabled",             SnipinkoConfig.watermarkEnabled);
        s.addProperty("watermarkStyle",               SnipinkoConfig.watermarkStyle);
        s.addProperty("logoSize",                     SnipinkoConfig.logoSize);
        s.addProperty("logoOpacity",                  SnipinkoConfig.logoOpacity);
        s.addProperty("watermarkUseTheme",            SnipinkoConfig.watermarkUseTheme);
        s.addProperty("watermarkColor",               SnipinkoConfig.watermarkColor);
        s.addProperty("watermarkSize",                SnipinkoConfig.watermarkSize);
        s.addProperty("watermarkShowClient",          SnipinkoConfig.watermarkShowClient);
        s.addProperty("watermarkThickness",           SnipinkoConfig.watermarkThickness);
        s.addProperty("watermarkBg",                  SnipinkoConfig.watermarkBg);
        s.addProperty("watermarkOutline",             SnipinkoConfig.watermarkOutline);
        s.addProperty("watermarkLowercase",           SnipinkoConfig.watermarkLowercase);
        s.addProperty("watermarkFade",                SnipinkoConfig.watermarkFade);
        s.addProperty("watermarkFadeSpeed",           SnipinkoConfig.watermarkFadeSpeed);
        s.addProperty("watermarkFade2ndColorIdx",     SnipinkoConfig.watermarkFade2ndColorIdx);

        // TargetHUD
        s.addProperty("targetHudEnabled",             SnipinkoConfig.targetHudEnabled);
        s.addProperty("targetHudX",                   SnipinkoConfig.targetHudX);
        s.addProperty("targetHudY",                   SnipinkoConfig.targetHudY);
        s.addProperty("targetHudScale",               SnipinkoConfig.targetHudScale);
        s.addProperty("targetHudStyle",               SnipinkoConfig.targetHudStyle);
        s.addProperty("targetHudAnimIn",              SnipinkoConfig.targetHudAnimIn);
        s.addProperty("targetHudAnimOut",             SnipinkoConfig.targetHudAnimOut);
        s.addProperty("targetHudAnimDelay",           SnipinkoConfig.targetHudAnimDelay);

        // SessionInfo HUD
        s.addProperty("capeOnlyMe",                   SnipinkoConfig.capeOnlyMe);
        s.addProperty("animationEnabled",             SnipinkoConfig.animationEnabled);
        s.addProperty("animationMode",                SnipinkoConfig.animationMode);
        s.addProperty("animationScale",               SnipinkoConfig.animationScale);
        s.addProperty("animationSwingSpeed",          SnipinkoConfig.animationSwingSpeed);
        s.addProperty("sessionInfoEnabled",           SnipinkoConfig.sessionInfoEnabled);
        s.addProperty("sessionInfoShowLabel",         SnipinkoConfig.sessionInfoShowLabel);
        s.addProperty("sessionInfoX",                 SnipinkoConfig.sessionInfoX);
        s.addProperty("sessionInfoY",                 SnipinkoConfig.sessionInfoY);
        s.addProperty("sessionInfoFont",             SnipinkoConfig.sessionInfoFont);
        s.addProperty("sessionInfoSize",             SnipinkoConfig.sessionInfoSize);
        s.addProperty("sessionInfoOutline",          SnipinkoConfig.sessionInfoOutline);
        s.addProperty("sessionInfoBg",               SnipinkoConfig.sessionInfoBg);
        s.addProperty("sessionInfoStyle",             SnipinkoConfig.sessionInfoStyle);
        s.addProperty("sessionInfoShowUser",         SnipinkoConfig.sessionInfoShowUser);
        s.addProperty("sessionInfoShowTime",         SnipinkoConfig.sessionInfoShowTime);
        s.addProperty("sessionInfoShowKills",        SnipinkoConfig.sessionInfoShowKills);
        s.addProperty("sessionInfoShowServer",       SnipinkoConfig.sessionInfoShowServer);
        s.addProperty("glowItemColorIdx",           SnipinkoConfig.glowItemColorIdx);
        s.addProperty("glowItemFade",               SnipinkoConfig.glowItemFade);
        s.addProperty("glowItemFade2ndIdx",         SnipinkoConfig.glowItemFade2ndIdx);
        s.addProperty("glowItemFadeSpeed",          SnipinkoConfig.glowItemFadeSpeed);
        s.addProperty("glowItemWidth",              SnipinkoConfig.glowItemWidth);
        s.addProperty("glowItemGlowEnabled",        SnipinkoConfig.glowItemGlowEnabled);
        s.addProperty("glowItemGlowRadius",         SnipinkoConfig.glowItemGlowRadius);
        s.addProperty("sessionInfoColorIdx",         SnipinkoConfig.sessionInfoColorIdx);

        // ScaffoldBlocks
        s.addProperty("scaffoldBlocksEnabled",        SnipinkoConfig.scaffoldBlocksEnabled);
        s.addProperty("scaffoldBlocksOutline",        SnipinkoConfig.scaffoldBlocksOutline);
        s.addProperty("scaffoldBlocksInventory",      SnipinkoConfig.scaffoldBlocksInventory);
        s.addProperty("scaffoldBlocksHotbar",         SnipinkoConfig.scaffoldBlocksHotbar);
        s.addProperty("scaffoldBlocksBg",             SnipinkoConfig.scaffoldBlocksBg);
        s.addProperty("scaffoldBlocksSize",           SnipinkoConfig.scaffoldBlocksSize);
        s.addProperty("scaffoldBlocksOpacity",        SnipinkoConfig.scaffoldBlocksOpacity);
        s.addProperty("scaffoldBlocksFont",           SnipinkoConfig.scaffoldBlocksFont);
        s.addProperty("scaffoldBlocksX",              SnipinkoConfig.scaffoldBlocksX);
        s.addProperty("scaffoldBlocksY",              SnipinkoConfig.scaffoldBlocksY);

        // ESP
        s.addProperty("espFade",                      SnipinkoConfig.espFade);
        s.addProperty("espFadeSpeed",                 SnipinkoConfig.espFadeSpeed);
        s.addProperty("espFade2ndColorIdx",           SnipinkoConfig.espFade2ndColorIdx);
        s.addProperty("espHatSize",                   SnipinkoConfig.espHatSize);
        s.addProperty("espHatOpacity",                SnipinkoConfig.espHatOpacity);

        // TargetESP
        s.addProperty("targetEspFade",                SnipinkoConfig.targetEspFade);
        s.addProperty("targetEspOpacity",             myau.module.modules.TargetESP.espOpacity);
        s.addProperty("targetEspSize",                myau.module.modules.TargetESP.espSize);
        s.addProperty("targetEspColorIndex",          myau.module.modules.TargetESP.colorIndex);
        s.addProperty("targetEspFadeSpeed",           SnipinkoConfig.targetEspFadeSpeed);
        s.addProperty("targetEspFade2ndColorIdx",     SnipinkoConfig.targetEspFade2ndColorIdx);

        // BlockOutline
        s.addProperty("blockOutlineUseTheme",         SnipinkoConfig.blockOutlineUseTheme);
        s.addProperty("blockOutlineColor",            SnipinkoConfig.blockOutlineColor);
        s.addProperty("blockOutlineOnlyScaffold",     SnipinkoConfig.blockOutlineOnlyScaffold);
        s.addProperty("blockOutlineRenderStyle",      SnipinkoConfig.blockOutlineRenderStyle);
        s.addProperty("blockOutlineOpacity",          SnipinkoConfig.blockOutlineOpacity);
        s.addProperty("blockOutlineFadeMs",           SnipinkoConfig.blockOutlineFadeMs);

        // Notifications
        s.addProperty("notificationsEnabled",         SnipinkoConfig.notificationsEnabled);
        s.addProperty("notificationsDir",             SnipinkoConfig.notificationsDir);
        s.addProperty("notificationsSize",            SnipinkoConfig.notificationsSize);
        s.addProperty("notificationsOpacity",         SnipinkoConfig.notificationsOpacity);
        s.addProperty("notificationsDuration",        SnipinkoConfig.notificationsDuration);
        s.addProperty("notificationsAnimIn",          SnipinkoConfig.notificationsAnimIn);
        s.addProperty("notificationsAnimOut",         SnipinkoConfig.notificationsAnimOut);
        s.addProperty("notificationsFadeIn",          SnipinkoConfig.notificationsFadeIn);
        s.addProperty("notificationsFadeOut",         SnipinkoConfig.notificationsFadeOut);
        s.addProperty("notificationsFont",            SnipinkoConfig.notificationsFont);
        s.addProperty("notificationsBg",              SnipinkoConfig.notificationsBg);
        s.addProperty("notificationsColorIdx",        SnipinkoConfig.notificationsColorIdx);

        // BreakProgress
        s.addProperty("breakProgressColorIdx",        SnipinkoConfig.breakProgressColorIdx);

        // Panel positions
        JsonObject panels = new JsonObject();
        for (Map.Entry<String, int[]> e : SnipinkoConfig.panelPos.entrySet()) {
            panels.addProperty(e.getKey(), e.getValue()[0] + "," + e.getValue()[1]);
        }
        s.add("panelPos", panels);

        return s;
    }

    private static void applySnipinkoJson(JsonObject s) {
        if (s.has("theme"))                    { try { SnipinkoConfig.theme = SnipinkoTheme.fromName(s.get("theme").getAsString()); } catch (Exception ignored) {} }
        if (s.has("boundKey"))                  SnipinkoConfig.boundKey                  = s.get("boundKey").getAsString();
        if (s.has("guiFont"))                   SnipinkoConfig.guiFont                   = s.get("guiFont").getAsString();
        if (s.has("guiPanelOutline"))           SnipinkoConfig.guiPanelOutline           = s.get("guiPanelOutline").getAsBoolean();
        if (s.has("guiStyle"))                  SnipinkoConfig.guiStyle                  = s.get("guiStyle").getAsString();
        if (s.has("guiOpacity"))                SnipinkoConfig.guiOpacity                = s.get("guiOpacity").getAsInt();
        if (s.has("settingsFont"))              SnipinkoConfig.settingsFont              = s.get("settingsFont").getAsString();
        if (s.has("settingsColorIdx"))          SnipinkoConfig.settingsColorIdx          = s.get("settingsColorIdx").getAsInt();

        if (s.has("arrayListEnabled"))          SnipinkoConfig.arrayListEnabled          = s.get("arrayListEnabled").getAsBoolean();
        if (s.has("arrayListDirection"))        SnipinkoConfig.arrayListDirection        = s.get("arrayListDirection").getAsString();
        if (s.has("arrayListFont"))             SnipinkoConfig.arrayListFont             = s.get("arrayListFont").getAsString();
        if (s.has("arrayListScale"))            SnipinkoConfig.arrayListScale            = s.get("arrayListScale").getAsFloat();
        if (s.has("arrayListBg"))               SnipinkoConfig.arrayListBg               = s.get("arrayListBg").getAsString();
        if (s.has("arrayListOutline"))          SnipinkoConfig.arrayListOutline          = s.get("arrayListOutline").getAsBoolean();
        if (s.has("arrayListSuffixes"))         SnipinkoConfig.arrayListSuffixes         = s.get("arrayListSuffixes").getAsBoolean();
        if (s.has("arrayListModuleColor"))      SnipinkoConfig.arrayListModuleColor      = s.get("arrayListModuleColor").getAsBoolean();
        if (s.has("arrayListModuleColorIdx"))   SnipinkoConfig.arrayListModuleColorIdx   = s.get("arrayListModuleColorIdx").getAsInt();
        if (s.has("arrayListFade"))             SnipinkoConfig.arrayListFade             = s.get("arrayListFade").getAsBoolean();
        if (s.has("arrayListFadeSpeed"))        SnipinkoConfig.arrayListFadeSpeed        = s.get("arrayListFadeSpeed").getAsFloat();
        if (s.has("arrayListFade2ndColorIdx"))  SnipinkoConfig.arrayListFade2ndColorIdx  = s.get("arrayListFade2ndColorIdx").getAsInt();
        if (s.has("arrayListSufColorIdx"))      SnipinkoConfig.arrayListSufColorIdx      = s.get("arrayListSufColorIdx").getAsInt();
        if (s.has("arrayListHidden")) {
            String v = s.get("arrayListHidden").getAsString();
            SnipinkoConfig.arrayListHidden.clear();
            if (!v.isEmpty()) for (String n : v.split(",")) SnipinkoConfig.arrayListHidden.add(n.trim());
        }

        if (s.has("watermarkEnabled"))          SnipinkoConfig.watermarkEnabled          = s.get("watermarkEnabled").getAsBoolean();
        if (s.has("watermarkStyle"))            SnipinkoConfig.watermarkStyle            = s.get("watermarkStyle").getAsString();
        if (s.has("logoSize"))                  SnipinkoConfig.logoSize                  = s.get("logoSize").getAsFloat();
        if (s.has("logoOpacity"))               SnipinkoConfig.logoOpacity               = s.get("logoOpacity").getAsInt();
        if (s.has("watermarkUseTheme"))         SnipinkoConfig.watermarkUseTheme         = s.get("watermarkUseTheme").getAsBoolean();
        if (s.has("watermarkColor"))            SnipinkoConfig.watermarkColor            = s.get("watermarkColor").getAsInt();
        if (s.has("watermarkSize"))             SnipinkoConfig.watermarkSize             = s.get("watermarkSize").getAsFloat();
        if (s.has("watermarkShowClient"))       SnipinkoConfig.watermarkShowClient       = s.get("watermarkShowClient").getAsBoolean();
        if (s.has("watermarkThickness"))        SnipinkoConfig.watermarkThickness        = s.get("watermarkThickness").getAsInt();
        if (s.has("watermarkBg"))               SnipinkoConfig.watermarkBg               = s.get("watermarkBg").getAsString();
        if (s.has("watermarkOutline"))          SnipinkoConfig.watermarkOutline          = s.get("watermarkOutline").getAsBoolean();
        if (s.has("watermarkLowercase"))        SnipinkoConfig.watermarkLowercase        = s.get("watermarkLowercase").getAsBoolean();
        if (s.has("watermarkFade"))             SnipinkoConfig.watermarkFade             = s.get("watermarkFade").getAsBoolean();
        if (s.has("watermarkFadeSpeed"))        SnipinkoConfig.watermarkFadeSpeed        = s.get("watermarkFadeSpeed").getAsFloat();
        if (s.has("watermarkFade2ndColorIdx"))  SnipinkoConfig.watermarkFade2ndColorIdx  = s.get("watermarkFade2ndColorIdx").getAsInt();

        if (s.has("targetHudEnabled"))          SnipinkoConfig.targetHudEnabled          = s.get("targetHudEnabled").getAsBoolean();
        if (s.has("targetHudX"))                SnipinkoConfig.targetHudX                = s.get("targetHudX").getAsInt();
        if (s.has("targetHudY"))                SnipinkoConfig.targetHudY                = s.get("targetHudY").getAsInt();
        if (s.has("targetHudScale"))            SnipinkoConfig.targetHudScale            = s.get("targetHudScale").getAsFloat();
        if (s.has("targetHudStyle"))            SnipinkoConfig.targetHudStyle            = s.get("targetHudStyle").getAsString();
        if (s.has("targetHudAnimIn"))           SnipinkoConfig.targetHudAnimIn           = s.get("targetHudAnimIn").getAsString();
        if (s.has("targetHudAnimOut"))          SnipinkoConfig.targetHudAnimOut          = s.get("targetHudAnimOut").getAsString();
        if (s.has("targetHudAnimDelay"))        SnipinkoConfig.targetHudAnimDelay        = s.get("targetHudAnimDelay").getAsFloat();
        if (s.has("capeOnlyMe"))               SnipinkoConfig.capeOnlyMe               = s.get("capeOnlyMe").getAsBoolean();
        if (s.has("animationEnabled"))        SnipinkoConfig.animationEnabled        = s.get("animationEnabled").getAsBoolean();
        if (s.has("animationMode"))           SnipinkoConfig.animationMode           = s.get("animationMode").getAsString();
        if (s.has("animationScale"))          SnipinkoConfig.animationScale          = s.get("animationScale").getAsInt();
        if (s.has("animationSwingSpeed"))     SnipinkoConfig.animationSwingSpeed     = s.get("animationSwingSpeed").getAsInt();
        if (s.has("sessionInfoEnabled"))        SnipinkoConfig.sessionInfoEnabled        = s.get("sessionInfoEnabled").getAsBoolean();
        if (s.has("sessionInfoShowLabel"))      SnipinkoConfig.sessionInfoShowLabel      = s.get("sessionInfoShowLabel").getAsBoolean();
        if (s.has("sessionInfoX"))              SnipinkoConfig.sessionInfoX              = s.get("sessionInfoX").getAsInt();
        if (s.has("sessionInfoY"))              SnipinkoConfig.sessionInfoY              = s.get("sessionInfoY").getAsInt();
        if (s.has("sessionInfoFont"))           SnipinkoConfig.sessionInfoFont           = s.get("sessionInfoFont").getAsString();
        if (s.has("sessionInfoSize"))           SnipinkoConfig.sessionInfoSize           = s.get("sessionInfoSize").getAsFloat();
        if (s.has("sessionInfoOutline"))        SnipinkoConfig.sessionInfoOutline        = s.get("sessionInfoOutline").getAsBoolean();
        if (s.has("sessionInfoBg"))             SnipinkoConfig.sessionInfoBg             = s.get("sessionInfoBg").getAsString();
        if (s.has("sessionInfoStyle"))          SnipinkoConfig.sessionInfoStyle          = s.get("sessionInfoStyle").getAsString();
        if (s.has("sessionInfoShowUser"))       SnipinkoConfig.sessionInfoShowUser       = s.get("sessionInfoShowUser").getAsBoolean();
        if (s.has("sessionInfoShowTime"))       SnipinkoConfig.sessionInfoShowTime       = s.get("sessionInfoShowTime").getAsBoolean();
        if (s.has("sessionInfoShowKills"))      SnipinkoConfig.sessionInfoShowKills      = s.get("sessionInfoShowKills").getAsBoolean();
        if (s.has("sessionInfoShowServer"))     SnipinkoConfig.sessionInfoShowServer     = s.get("sessionInfoShowServer").getAsBoolean();
        if (s.has("glowItemColorIdx"))          SnipinkoConfig.glowItemColorIdx          = s.get("glowItemColorIdx").getAsInt();
        if (s.has("glowItemFade"))              SnipinkoConfig.glowItemFade              = s.get("glowItemFade").getAsBoolean();
        if (s.has("glowItemFade2ndIdx"))        SnipinkoConfig.glowItemFade2ndIdx        = s.get("glowItemFade2ndIdx").getAsInt();
        if (s.has("glowItemFadeSpeed"))         SnipinkoConfig.glowItemFadeSpeed         = s.get("glowItemFadeSpeed").getAsFloat();
        if (s.has("glowItemWidth"))             SnipinkoConfig.glowItemWidth             = s.get("glowItemWidth").getAsFloat();
        if (s.has("glowItemGlowEnabled"))       SnipinkoConfig.glowItemGlowEnabled       = s.get("glowItemGlowEnabled").getAsBoolean();
        if (s.has("glowItemGlowRadius"))        SnipinkoConfig.glowItemGlowRadius        = s.get("glowItemGlowRadius").getAsFloat();
        if (s.has("sessionInfoColorIdx"))       SnipinkoConfig.sessionInfoColorIdx       = s.get("sessionInfoColorIdx").getAsInt();

        if (s.has("scaffoldBlocksEnabled"))     SnipinkoConfig.scaffoldBlocksEnabled     = s.get("scaffoldBlocksEnabled").getAsBoolean();
        if (s.has("scaffoldBlocksOutline"))     SnipinkoConfig.scaffoldBlocksOutline     = s.get("scaffoldBlocksOutline").getAsBoolean();
        if (s.has("scaffoldBlocksInventory"))   SnipinkoConfig.scaffoldBlocksInventory   = s.get("scaffoldBlocksInventory").getAsBoolean();
        if (s.has("scaffoldBlocksHotbar"))      SnipinkoConfig.scaffoldBlocksHotbar      = s.get("scaffoldBlocksHotbar").getAsBoolean();
        if (s.has("scaffoldBlocksBg"))          SnipinkoConfig.scaffoldBlocksBg          = s.get("scaffoldBlocksBg").getAsBoolean();
        if (s.has("scaffoldBlocksSize"))        SnipinkoConfig.scaffoldBlocksSize        = s.get("scaffoldBlocksSize").getAsFloat();
        if (s.has("scaffoldBlocksOpacity"))     SnipinkoConfig.scaffoldBlocksOpacity     = s.get("scaffoldBlocksOpacity").getAsInt();
        if (s.has("scaffoldBlocksFont"))        SnipinkoConfig.scaffoldBlocksFont        = s.get("scaffoldBlocksFont").getAsString();
        if (s.has("scaffoldBlocksX"))           SnipinkoConfig.scaffoldBlocksX           = s.get("scaffoldBlocksX").getAsInt();
        if (s.has("scaffoldBlocksY"))           SnipinkoConfig.scaffoldBlocksY           = s.get("scaffoldBlocksY").getAsInt();

        if (s.has("espFade"))                   SnipinkoConfig.espFade                   = s.get("espFade").getAsBoolean();
        if (s.has("espFadeSpeed"))              SnipinkoConfig.espFadeSpeed              = s.get("espFadeSpeed").getAsFloat();
        if (s.has("espFade2ndColorIdx"))        SnipinkoConfig.espFade2ndColorIdx        = s.get("espFade2ndColorIdx").getAsInt();
        if (s.has("espHatSize"))                SnipinkoConfig.espHatSize                = s.get("espHatSize").getAsFloat();
        if (s.has("espHatOpacity"))             SnipinkoConfig.espHatOpacity             = s.get("espHatOpacity").getAsFloat();

        if (s.has("targetEspFade"))             SnipinkoConfig.targetEspFade             = s.get("targetEspFade").getAsBoolean();
        if (s.has("targetEspOpacity"))          myau.module.modules.TargetESP.espOpacity   = s.get("targetEspOpacity").getAsFloat();
        if (s.has("targetEspSize"))             myau.module.modules.TargetESP.espSize      = s.get("targetEspSize").getAsFloat();
        if (s.has("targetEspColorIndex"))       myau.module.modules.TargetESP.colorIndex   = s.get("targetEspColorIndex").getAsInt();
        if (s.has("targetEspFadeSpeed"))        SnipinkoConfig.targetEspFadeSpeed        = s.get("targetEspFadeSpeed").getAsFloat();
        if (s.has("targetEspFade2ndColorIdx"))  SnipinkoConfig.targetEspFade2ndColorIdx  = s.get("targetEspFade2ndColorIdx").getAsInt();

        if (s.has("blockOutlineUseTheme"))      SnipinkoConfig.blockOutlineUseTheme      = s.get("blockOutlineUseTheme").getAsBoolean();
        if (s.has("blockOutlineColor"))         SnipinkoConfig.blockOutlineColor         = s.get("blockOutlineColor").getAsInt();
        if (s.has("blockOutlineOnlyScaffold"))  SnipinkoConfig.blockOutlineOnlyScaffold  = s.get("blockOutlineOnlyScaffold").getAsBoolean();
        if (s.has("blockOutlineRenderStyle"))   SnipinkoConfig.blockOutlineRenderStyle   = s.get("blockOutlineRenderStyle").getAsString();
        if (s.has("blockOutlineOpacity"))       SnipinkoConfig.blockOutlineOpacity       = s.get("blockOutlineOpacity").getAsInt();
        if (s.has("blockOutlineFadeMs"))        SnipinkoConfig.blockOutlineFadeMs        = s.get("blockOutlineFadeMs").getAsFloat();

        if (s.has("notificationsEnabled"))      SnipinkoConfig.notificationsEnabled      = s.get("notificationsEnabled").getAsBoolean();
        if (s.has("notificationsDir"))          SnipinkoConfig.notificationsDir          = s.get("notificationsDir").getAsString();
        if (s.has("notificationsSize"))         SnipinkoConfig.notificationsSize         = s.get("notificationsSize").getAsFloat();
        if (s.has("notificationsOpacity"))      SnipinkoConfig.notificationsOpacity      = s.get("notificationsOpacity").getAsInt();
        if (s.has("notificationsDuration"))     SnipinkoConfig.notificationsDuration     = s.get("notificationsDuration").getAsInt();
        if (s.has("notificationsAnimIn"))       SnipinkoConfig.notificationsAnimIn       = s.get("notificationsAnimIn").getAsString();
        if (s.has("notificationsAnimOut"))      SnipinkoConfig.notificationsAnimOut      = s.get("notificationsAnimOut").getAsString();
        if (s.has("notificationsFadeIn"))       SnipinkoConfig.notificationsFadeIn       = s.get("notificationsFadeIn").getAsFloat();
        if (s.has("notificationsFadeOut"))      SnipinkoConfig.notificationsFadeOut      = s.get("notificationsFadeOut").getAsFloat();
        if (s.has("notificationsFont"))         SnipinkoConfig.notificationsFont         = s.get("notificationsFont").getAsString();
        if (s.has("notificationsBg"))           SnipinkoConfig.notificationsBg           = s.get("notificationsBg").getAsString();
        if (s.has("notificationsColorIdx"))     SnipinkoConfig.notificationsColorIdx     = s.get("notificationsColorIdx").getAsInt();

        if (s.has("breakProgressColorIdx"))     SnipinkoConfig.breakProgressColorIdx     = s.get("breakProgressColorIdx").getAsInt();

        // Panel positions
        if (s.has("panelPos") && s.get("panelPos").isJsonObject()) {
            JsonObject panels = s.getAsJsonObject("panelPos");
            for (Map.Entry<String, JsonElement> e : panels.entrySet()) {
                if (SnipinkoConfig.panelPos.containsKey(e.getKey())) {
                    String[] parts = e.getValue().getAsString().split(",");
                    if (parts.length == 2) {
                        try {
                            SnipinkoConfig.panelPos.put(e.getKey(),
                                new int[]{Integer.parseInt(parts[0].trim()),
                                          Integer.parseInt(parts[1].trim())});
                        } catch (Exception ignored) {}
                    }
                }
            }
        }
    }
}
