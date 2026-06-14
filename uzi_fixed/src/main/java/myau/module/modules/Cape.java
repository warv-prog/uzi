// not rat bro XD
package myau.module.modules;

import myau.module.Module;
import myau.property.properties.ModeProperty;
import net.minecraft.util.ResourceLocation;

public class Cape extends Module {

    public final ModeProperty mode = new ModeProperty("mode", 0, new String[]{
        "Acrimony", "Astolfo", "Diablo", "Dortware", "Hanabi", "Black", "Grimac"
    });

    /**
     * When true: cape only shows on the local player.
     *            Other players fall through to vanilla (their real premium cape if any).
     * When false: everyone gets the chosen cape texture (old behaviour).
     */
    public boolean onlyMe = false;

    private static final ResourceLocation CAPE_ACRIMONY = new ResourceLocation("snipinko", "textures/capes/main.png");
    private static final ResourceLocation CAPE_ASTOLFO  = new ResourceLocation("snipinko", "textures/capes/astolfo.png");
    private static final ResourceLocation CAPE_DIABLO   = new ResourceLocation("snipinko", "textures/capes/diablo.png");
    private static final ResourceLocation CAPE_DORT     = new ResourceLocation("snipinko", "textures/capes/dort.png");
    private static final ResourceLocation CAPE_HANABI   = new ResourceLocation("snipinko", "textures/capes/hanabi.png");
    private static final ResourceLocation CAPE_BLACK    = new ResourceLocation("snipinko", "textures/capes/black.png");
    private static final ResourceLocation CAPE_GRIMAC   = new ResourceLocation("snipinko", "textures/capes/grimac.png");

    public Cape() {
        super("Cape", false, true);
    }

    public ResourceLocation getActiveCapeLocation() {
        switch (mode.getValue()) {
            case 0:  return CAPE_ACRIMONY;
            case 1:  return CAPE_ASTOLFO;
            case 2:  return CAPE_DIABLO;
            case 3:  return CAPE_DORT;
            case 4:  return CAPE_HANABI;
            case 5:  return CAPE_BLACK;
            case 6:  return CAPE_GRIMAC;
            default: return null;
        }
    }

    @Override
    public String[] getSuffix() {
        return new String[]{ mode.getModeString() };
    }
}
