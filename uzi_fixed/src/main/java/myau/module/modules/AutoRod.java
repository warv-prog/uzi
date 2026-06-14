// not rat bro XD
package myau.module.modules;

import myau.Myau;
import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.events.TickEvent;
import myau.mixin.IAccessorEntityPlayer;
import myau.mixin.IAccessorMinecraft;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.util.PacketUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;

public class AutoRod extends Module {

    private static final Minecraft mc = Minecraft.getMinecraft();

    // ── Bow settings ─────────────────────────────────────────────────────
    public final BooleanProperty bow = new BooleanProperty("Bow", true);
    public final BooleanProperty releaseArrow = new BooleanProperty(
        "ReleaseArrow", true, () -> this.bow.getValue());
    public final BooleanProperty autoCharge = new BooleanProperty(
        "AutoCharge", true, () -> this.bow.getValue());

    // ── Rod settings ─────────────────────────────────────────────────────
    public final BooleanProperty rod = new BooleanProperty("Rod", true);
    public final BooleanProperty takeBack = new BooleanProperty(
        "TakeBack", true, () -> this.rod.getValue());

    // AutoSwitch: find rod in hotbar and switch to it silently
    public final BooleanProperty autoSwitch = new BooleanProperty(
        "AutoSwitch", false, () -> this.rod.getValue());

    // Silent switch: restore slot after action (C09 swap-back, not visible in hand)
    public final BooleanProperty silentSwitch = new BooleanProperty(
        "SilentSwitch", false, () -> this.rod.getValue() && this.autoSwitch.getValue());

    // OnlyOnKillAura: only cast/retrieve when KillAura has a target
    public final BooleanProperty onlyOnKillAura = new BooleanProperty(
        "OnlyOnKA", false, () -> this.rod.getValue());

    // ── Internal state ────────────────────────────────────────────────────
    private int     prevSlot      = -1;
    private boolean rodThrown     = false;
    private boolean waitingCast   = false;
    private int     rodSlot       = -1;   // slot we switched from for silent switch

    private int  bowDrawTicks  = 0;
    private boolean bowPulling = false;

    public AutoRod() {
        super("AutoRod", false, true);
    }

    @Override
    public void onDisabled() {
        prevSlot    = -1;
        rodThrown   = false;
        waitingCast = false;
        rodSlot     = -1;
        bowPulling  = false;
        bowDrawTicks = 0;
        if (mc.thePlayer != null && mc.thePlayer.isUsingItem()) {
            stopUsingItem();
        }
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (!isEnabled()) return;
        if (event.getType() != EventType.PRE) return;
        if (mc.thePlayer == null || mc.theWorld == null) return;

        int curSlot = mc.thePlayer.inventory.currentItem;
        ItemStack held = mc.thePlayer.getHeldItem();
        boolean justSwitched = (prevSlot != curSlot);

        // ── ROD ──────────────────────────────────────────────────────────
        if (rod.getValue()) {
            // AutoSwitch: if not holding rod, find one in hotbar
            if (autoSwitch.getValue() && (held == null || !(held.getItem() instanceof ItemFishingRod))) {
                int foundSlot = findRodSlot();
                if (foundSlot >= 0) {
                    // Check KA gate
                    if (!onlyOnKillAura.getValue() || killAuraHasTarget()) {
                        if (silentSwitch.getValue()) {
                            // Silent: C09 to rod slot, cast, C09 back — no client-side currentItem change
                            PacketUtil.sendPacketNoEvent(new C09PacketHeldItemChange(foundSlot));
                            ItemStack rodStack = mc.thePlayer.inventory.getStackInSlot(foundSlot);
                            if (rodStack != null) {
                                PacketUtil.sendPacket(new C08PacketPlayerBlockPlacement(rodStack));
                            }
                            PacketUtil.sendPacketNoEvent(new C09PacketHeldItemChange(curSlot));
                            rodThrown = true;
                        } else {
                            // Normal auto-switch: switch client + server
                            mc.thePlayer.inventory.currentItem = foundSlot;
                            PacketUtil.sendPacket(new C09PacketHeldItemChange(foundSlot));
                            ItemStack rodStack = mc.thePlayer.inventory.getStackInSlot(foundSlot);
                            if (rodStack != null) {
                                PacketUtil.sendPacket(new C08PacketPlayerBlockPlacement(rodStack));
                            }
                            rodThrown = true;
                        }
                        prevSlot = mc.thePlayer.inventory.currentItem;
                        return;
                    }
                }
            }

            if (held != null && held.getItem() instanceof ItemFishingRod) {
                // KA gate check
                if (onlyOnKillAura.getValue() && !killAuraHasTarget()) {
                    prevSlot = curSlot;
                    return;
                }

                boolean bobberOut = mc.thePlayer.fishEntity != null;

                if (justSwitched && !bobberOut && !waitingCast) {
                    // BadPacketsA fix: always sync slot before C08 (server must know our slot)
                    PacketUtil.sendPacket(new C09PacketHeldItemChange(curSlot));
                    castRod();
                    rodThrown = true;
                }

                if (takeBack.getValue() && rodThrown && bobberOut) {
                    EntityFishHook hook = mc.thePlayer.fishEntity;
                    if (hook != null) {
                        double speed = Math.sqrt(
                            hook.motionX * hook.motionX +
                            hook.motionY * hook.motionY +
                            hook.motionZ * hook.motionZ);
                        if (speed < 0.05) {
                            // PacketOrderE fix: retrieve = C08 only (same action as cast)
                            // No C09 between cast and retrieve — maintains packet order
                            castRod();
                            rodThrown   = false;
                            waitingCast = true;
                        }
                    }
                }

                if (waitingCast && !bobberOut) {
                    waitingCast = false;
                    // Re-cast: C09 sync then C08
                    PacketUtil.sendPacket(new C09PacketHeldItemChange(curSlot));
                    castRod();
                    rodThrown = true;
                }

            } else {
                rodThrown   = false;
                waitingCast = false;
            }
        }

        // ── BOW ──────────────────────────────────────────────────────────
        if (bow.getValue() && held != null && held.getItem() instanceof ItemBow) {
            if (autoCharge.getValue() && justSwitched && !mc.thePlayer.isUsingItem()) {
                startBowDraw(held);
                bowPulling   = true;
                bowDrawTicks = 0;
            }
            if (!bowPulling && mc.thePlayer.isUsingItem() && !justSwitched) {
                bowPulling   = true;
                bowDrawTicks = 0;
            }
            if (bowPulling && mc.thePlayer.isUsingItem()) {
                bowDrawTicks++;
            }
            if (releaseArrow.getValue() && bowPulling && mc.thePlayer.isUsingItem()
                    && bowDrawTicks >= 20) {
                stopUsingItem();
                bowPulling   = false;
                bowDrawTicks = 0;
                if (autoCharge.getValue()) {
                    startBowDraw(held);
                    bowPulling   = true;
                    bowDrawTicks = 0;
                }
            }
            if (bowPulling && !mc.thePlayer.isUsingItem()) {
                bowPulling   = false;
                bowDrawTicks = 0;
            }
        } else {
            if (bowPulling) {
                if (mc.thePlayer != null && mc.thePlayer.isUsingItem()) stopUsingItem();
                bowPulling   = false;
                bowDrawTicks = 0;
            }
        }

        prevSlot = curSlot;
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    /** Find first fishing rod slot in hotbar, or -1 */
    private int findRodSlot() {
        for (int i = 0; i < 9; i++) {
            ItemStack s = mc.thePlayer.inventory.getStackInSlot(i);
            if (s != null && s.getItem() instanceof ItemFishingRod) return i;
        }
        return -1;
    }

    /** Returns true if KillAura module is enabled and has a target */
    private boolean killAuraHasTarget() {
        KillAura ka = (KillAura) Myau.moduleManager.modules.get(KillAura.class);
        return ka != null && ka.isEnabled() && ka.getTarget() != null;
    }

    /**
     * Cast / retrieve rod.
     * Only sends C08 — the caller is responsible for sending C09 first when needed.
     * This preserves packet order (no C09 between cast and retrieve = no PacketOrderE).
     */
    private void castRod() {
        ItemStack stack = mc.thePlayer.getHeldItem();
        if (stack == null) return;
        PacketUtil.sendPacket(new C08PacketPlayerBlockPlacement(stack));
        ((IAccessorMinecraft) mc).setRightClickDelayTimer(0);
    }

    private void startBowDraw(ItemStack bowStack) {
        PacketUtil.sendPacket(new C08PacketPlayerBlockPlacement(bowStack));
        IAccessorEntityPlayer player = (IAccessorEntityPlayer) mc.thePlayer;
        player.setItemInUse(bowStack);
        player.setItemInUseCount(bowStack.getItem().getMaxItemUseDuration(bowStack));
    }

    private void stopUsingItem() {
        PacketUtil.sendPacket(new C07PacketPlayerDigging(
            C07PacketPlayerDigging.Action.RELEASE_USE_ITEM,
            BlockPos.ORIGIN, EnumFacing.DOWN));
        mc.thePlayer.stopUsingItem();
    }
}
