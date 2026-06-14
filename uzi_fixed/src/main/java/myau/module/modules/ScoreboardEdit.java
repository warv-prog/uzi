// not rat bro XD
package myau.module.modules;

import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.ModeProperty;
import myau.property.properties.TextProperty;
import net.minecraft.client.Minecraft;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;

import java.util.regex.Pattern;

public class ScoreboardEdit extends Module {

    private static final Minecraft mc = Minecraft.getMinecraft();

    public final TextProperty find    = new TextProperty("Find",    "");
    public final TextProperty replace = new TextProperty("Replace", "");

    // 0=None, 1=White, 2=Red, 3=Orange, 4=Yellow, 5=Green, 6=SkyBlue, 7=Indigo, 8=Purple
    public final ModeProperty color = new ModeProperty("Color", 0,
        new String[]{"None","White","Red","Orange","Yellow","Green","SkyBlue","Indigo","Purple"});

    // Show/hide the entire scoreboard sidebar
    public final BooleanProperty showScoreboard = new BooleanProperty("Show", true);

    private static final String[] COLOR_CODES = {
        "",        // 0 None
        "\u00a7f", // 1 White
        "\u00a7c", // 2 Red
        "\u00a76", // 3 Orange
        "\u00a7e", // 4 Yellow
        "\u00a7a", // 5 Green
        "\u00a7b", // 6 Sky Blue
        "\u00a79", // 7 Indigo
        "\u00a7d", // 8 Purple
    };

    public ScoreboardEdit() {
        // true = enabled by default, false = not hidden
        super("ScoreboardEdit", true, false);
    }

    /** Called every time the module would be toggled — prevent disabling. */
    @Override
    public boolean toggle() {
        // Always stay enabled — cannot be turned off
        if (!isEnabled()) setEnabled(true);
        return false;
    }

    /**
     * Returns true if the scoreboard sidebar should be rendered.
     * Called by MixinGuiIngameForge to suppress or show the sidebar.
     */
    public boolean shouldShowSidebar() {
        return showScoreboard.getValue();
    }

    /**
     * Called by MixinFontRenderer on every rendered string.
     * Handles color-code-embedded text (strips §codes if plain match fails).
     */
    // Cached compiled pattern  rebuilt only when the find text changes
    private String  cachedFind    = null;
    private Pattern cachedPattern = null;
    private String  cachedFindLC  = null;

    private Pattern getPattern() {
        String f = find.getValue();
        if (f == null || f.isEmpty()) return null;
        if (!f.equals(cachedFind)) {
            cachedFind   = f;
            cachedFindLC = f.toLowerCase();
            cachedPattern = Pattern.compile("(?i)" + Pattern.quote(f));
        }
        return cachedPattern;
    }

    public String apply(String input) {
        if (input == null || input.isEmpty()) return input;
        Pattern pat = getPattern();
        if (pat == null) return input;            // find field is empty - nothing to do

        String r = replace.getValue();
        if (r == null) r = "";
        int ci = color.getValue();
        String colorCode = (ci >= 0 && ci < COLOR_CODES.length) ? COLOR_CODES[ci] : "";
        String replacement = colorCode + r;

        // Pass 1: raw string
        if (input.toLowerCase().contains(cachedFindLC)) {
            return pat.matcher(input).replaceAll(replacement);
        }
        // Pass 2: strip section-sign codes then try again
        String stripped = input.replaceAll("\u00a7[0-9a-fA-FrRkKlLmMnNoO]", "");
        if (stripped.toLowerCase().contains(cachedFindLC)) {
            return pat.matcher(stripped).replaceAll(replacement);
        }
        return input;
    }
}
