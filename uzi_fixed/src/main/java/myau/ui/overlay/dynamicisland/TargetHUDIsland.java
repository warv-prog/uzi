// not rat bro XD
package myau.ui.overlay.dynamicisland;

import myau.events.Render2DEvent;

public class TargetHUDIsland implements CustomIslandTrigger {
    @Override public boolean isAvailable() { return false; }
    @Override public float getIslandX() { return 0; }
    @Override public float getIslandY() { return 0; }
    @Override public void renderIsland(Render2DEvent event, float x, float y, float w, float h, float progress) {}
    @Override public float getIslandWidth() { return 0; }
    @Override public float getIslandHeight() { return 0; }
    @Override public int getIslandPriority() { return -1; }
}
