// not rat bro XD
package myau.module.modules;

import myau.Myau;
import myau.event.EventTarget;
import myau.events.TickEvent;
import myau.event.types.EventType;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.IntProperty;
import myau.util.KeyBindUtil;
import myau.util.RandomUtil;
import myau.util.TeamUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;

public class TriggerBot extends Module {

    private static final Minecraft mc = Minecraft.getMinecraft();

    // ── CPS range ─────────────────────────────────────────────────────────
    public final IntProperty minCps = new IntProperty("MinCPS", 10, 1, 20);
    public final IntProperty maxCps = new IntProperty("MaxCPS", 12, 1, 20);

    // ── Target filters ────────────────────────────────────────────────────
    public final BooleanProperty players  = new BooleanProperty("Players",  true);
    public final BooleanProperty mobs     = new BooleanProperty("Mobs",     false);
    public final BooleanProperty animals  = new BooleanProperty("Animals",  false);
    public final BooleanProperty friends  = new BooleanProperty("Friends",  false);

    // ── Extras ────────────────────────────────────────────────────────────
    /** Only trigger when KillAura is also enabled */
    public final BooleanProperty onlyOnKA = new BooleanProperty("OnlyOnKA", false);

    // ── State ─────────────────────────────────────────────────────────────
    private long lastClick = 0L;
    private long delay     = 0L;

    public TriggerBot() {
        super("TriggerBot", false, false);
        delay = nextDelay();
    }

    @Override
    public void onDisabled() {
        lastClick = 0L;
        delay     = nextDelay();
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (!isEnabled() || event.getType() != EventType.PRE) return;
        if (mc.thePlayer == null || mc.theWorld == null) return;
        if (mc.currentScreen != null) return;

        // OnlyOnKA gate
        if (onlyOnKA.getValue()) {
            KillAura ka = (KillAura) Myau.moduleManager.modules.get(KillAura.class);
            if (ka == null || !ka.isEnabled()) return;
        }

        // Check crosshair target
        MovingObjectPosition mop = mc.objectMouseOver;
        if (mop == null || mop.entityHit == null) return;

        Entity hit = mop.entityHit;
        if (!shouldTarget(hit)) return;

        // Click delay check
        long now = System.currentTimeMillis();
        if (now - lastClick < delay) return;

        // Fire — uses KeyBinding.onTick same as vanilla left click
        KeyBindUtil.pressKeyOnce(mc.gameSettings.keyBindAttack.getKeyCode());
        lastClick = now;
        delay     = nextDelay();
    }

    /** Returns true if this entity should be attacked */
    private boolean shouldTarget(Entity e) {
        if (!(e instanceof EntityLivingBase)) return false;
        EntityLivingBase living = (EntityLivingBase) e;
        if (living.isDead || living.getHealth() <= 0) return false;
        // Never self
        if (e == mc.thePlayer) return false;

        if (e instanceof EntityPlayer) {
            EntityPlayer ep = (EntityPlayer) e;
            if (!friends.getValue() && TeamUtil.isFriend(ep)) return false;
            return players.getValue();
        }
        if (e instanceof EntityMob)    return mobs.getValue();
        if (e instanceof EntityAnimal) return animals.getValue();
        return false;
    }

    /** Randomises delay between MinCPS and MaxCPS clicks/sec */
    private long nextDelay() {
        int lo = Math.min(minCps.getValue(), maxCps.getValue());
        int hi = Math.max(minCps.getValue(), maxCps.getValue());
        if (hi <= 0) return 100L;
        int cps = RandomUtil.nextInt(lo, hi);
        return 1000L / cps;
    }
}
