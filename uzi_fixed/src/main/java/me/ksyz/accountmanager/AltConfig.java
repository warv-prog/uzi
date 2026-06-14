// not rat bro XD
package me.ksyz.accountmanager;

import com.google.gson.*;
import me.ksyz.accountmanager.alts.Alt;
import me.ksyz.accountmanager.gui.AltManagerScreen;
import net.minecraft.client.Minecraft;

import java.io.*;
import java.util.Map;

/**
 * Persists the alt list to alts.json in the .minecraft directory.
 * Format matches AltConfig from the reference implementation.
 */
public class AltConfig {

    private static final File   FILE = new File(Minecraft.getMinecraft().mcDataDir, "alts.json");
    private static final Gson   GSON = new GsonBuilder().setPrettyPrinting().create();

    public static void save() {
        JsonObject root = new JsonObject();
        for (Alt alt : AltManagerScreen.getAlts()) {
            JsonObject obj = new JsonObject();
            obj.addProperty("token",   alt.getToken());
            obj.addProperty("uuid",    alt.getUuid());
            obj.addProperty("premium", alt.isPremium());
            root.add(alt.getName(), obj);
        }
        try (PrintWriter pw = new PrintWriter(new FileWriter(FILE))) {
            pw.println(GSON.toJson(root));
        } catch (IOException e) {
            System.err.println("[AltConfig] Failed to save: " + e.getMessage());
        }
    }

    public static void load() {
        if (!FILE.exists()) return;
        try (Reader reader = new FileReader(FILE)) {
            JsonElement el = new JsonParser().parse(reader);
            if (!el.isJsonObject()) return;
            AltManagerScreen.getAlts().clear();
            for (Map.Entry<String, JsonElement> entry : el.getAsJsonObject().entrySet()) {
                String     name = entry.getKey();
                JsonObject obj  = entry.getValue().getAsJsonObject();
                String     tok  = obj.has("token")   ? obj.get("token").getAsString()   : "";
                String     uuid = obj.has("uuid")    ? obj.get("uuid").getAsString()    : "";
                boolean    prem = obj.has("premium") && obj.get("premium").getAsBoolean();
                AltManagerScreen.getAlts().add(new Alt(name, tok, uuid, prem));
            }
        } catch (IOException e) {
            System.err.println("[AltConfig] Failed to load: " + e.getMessage());
        }
    }
}
