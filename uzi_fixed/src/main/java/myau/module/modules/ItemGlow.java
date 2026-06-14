// not rat bro XD
package myau.module.modules;

import com.snipinko.ArrayListOverlay;
import com.snipinko.SnipinkoConfig;
import myau.module.Module;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;

public class ItemGlow extends Module {

    // ── Fade phase (ticked in getArgb) ────────────────────────────────────────
    private float wavePhase = 0f;
    private long  lastMs    = -1L;

    public ItemGlow() {
        super("ItemGlow", false, false);
    }

    public boolean shouldGlow(ItemStack stack) {
        if (stack == null) return false;
        return stack.getItem() instanceof ItemSword
            || stack.getItem() instanceof ItemAxe;
    }

    /**
     * Returns the current ARGB glow color, animating the fade if enabled.
     */
    public int getArgb() {
        int mainColor = ArrayListOverlay.resolveModuleColor(SnipinkoConfig.glowItemColorIdx);

        if (!SnipinkoConfig.glowItemFade) {
            return mainColor;
        }

        // Advance phase
        long now = System.currentTimeMillis();
        if (lastMs < 0) lastMs = now;
        float dt = (now - lastMs) / 1000f;
        lastMs = now;
        wavePhase += dt * SnipinkoConfig.glowItemFadeSpeed * 2f * (float) Math.PI;
        if (wavePhase > 100000f) wavePhase -= 100000f;

        float t = (float)(0.5 + 0.5 * Math.sin(wavePhase)); // 0-1
        int secondColor = ArrayListOverlay.resolve2ndColor(SnipinkoConfig.glowItemFade2ndIdx);
        return lerpColor(secondColor, mainColor, t);
    }

    public float getWidth() {
        return Math.max(1f, Math.min(8f, SnipinkoConfig.glowItemWidth));
    }

    public boolean getGlowEnabled() {
        return SnipinkoConfig.glowItemGlowEnabled;
    }

    public float getGlowRadius() {
        return Math.max(2f, Math.min(20f, SnipinkoConfig.glowItemGlowRadius));
    }

    private static int lerpColor(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF, aa = (a >> 24) & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF, ba = (b >> 24) & 0xFF;
        return ((int)(aa + (ba - aa) * t) << 24)
             | ((int)(ar + (br - ar) * t) << 16)
             | ((int)(ag + (bg - ag) * t) << 8)
             |  (int)(ab + (bb - ab) * t);
    }
}
