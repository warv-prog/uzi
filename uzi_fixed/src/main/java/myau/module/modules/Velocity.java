// not rat bro XD
package myau.module.modules;

import com.google.common.base.CaseFormat;
import myau.Myau;
import myau.enums.DelayModules;
import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.events.*;
import myau.mixin.IAccessorEntity;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.IntProperty;
import myau.property.properties.ModeProperty;
import myau.property.properties.PercentProperty;
import myau.util.ChatUtil;
import myau.util.MoveUtil;
import myau.util.PacketUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.network.play.client.C0BPacketEntityAction;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.network.play.server.S19PacketEntityStatus;
import net.minecraft.network.play.server.S27PacketExplosion;
import net.minecraft.potion.Potion;

public class Velocity extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    // ── core state ──────────────────────────────────────────────────────────
    private int  chanceCounter      = 0;
    private int  delayChanceCounter = 0;
    private boolean pendingExplosion = false;
    private boolean allowNext        = true;
    private boolean jumpFlag         = false;
    private boolean reverseFlag      = false;
    private boolean delayActive      = false;
    private boolean shouldJump       = false;
    private int     jumpCooldown     = 0;

    // ── grim (mode 6) state ──────────────────────────────────────────────────
    private int     grimFreezeTicks  = 0;
    private double  grimSavedMotionX = 0, grimSavedMotionY = 0, grimSavedMotionZ = 0;
    private boolean grimHasMotion    = false;

    // ── ncp (mode 7) state ───────────────────────────────────────────────────
    private boolean ncpAbsorbed = false;

    // ── spartan (mode 8) state ───────────────────────────────────────────────
    private boolean spartanShouldJump = false;

    // ── hypixel (mode 9) state ───────────────────────────────────────────────
    private boolean hypixelFirstAbsorbed = false;
    private int     hypixelAbsorbTick   = 0;

    // ── matrix (mode 10) state ──────────────────────────────────────────────
    private boolean matrixShouldJump    = false;
    private int     matrixJumpCooldown  = 0;

    // ── verus (mode 11) state ────────────────────────────────────────────────
    private int  verusZeroTick = 0;

    // ── intave (mode 13) state ───────────────────────────────────────────────
    private boolean intaveShouldSneak = false;

    // ── semi-vulcan (mode 15) state ──────────────────────────────────────────
    private double semiVulcanSavedX = 0, semiVulcanSavedZ = 0;
    private boolean semiVulcanHasMotion = false;
    private int     semiVulcanTick = 0;

    // ════════════════════════════════════════════════════════════════════════
    //  MODE LIST
    // ════════════════════════════════════════════════════════════════════════
    public final ModeProperty mode = new ModeProperty("mode", 0, new String[]{
        /* 0  */ "VANILLA",
        /* 1  */ "JUMP",
        /* 2  */ "DELAY",
        /* 3  */ "REVERSE",
        /* 4  */ "LEGIT_TEST",
        /* 5  */ "VULCAN",
        /* 6  */ "GRIM",
        /* 7  */ "NCP",
        /* 8  */ "SPARTAN",
        /* 9  */ "HYPIXEL",
        /* 10 */ "MATRIX",
        /* 11 */ "VERUS",
        /* 12 */ "AAC",
        /* 13 */ "INTAVE",
        /* 14 */ "POLAR",
        /* 15 */ "SEMIVULCAN"
    });

    // ── shared / legacy properties ───────────────────────────────────────────
    public final IntProperty     delayTicks        = new IntProperty    ("delay-ticks",      3,   1,  20,  () -> mode.getValue() == 2);
    public final PercentProperty delayChance        = new PercentProperty("delay-chance",     100,          () -> mode.getValue() == 2);
    public final PercentProperty chance             = new PercentProperty("chance",           100,          () -> mode.getValue() < 5);
    public final PercentProperty horizontal         = new PercentProperty("horizontal",       0,            () -> mode.getValue() < 5);
    public final PercentProperty vertical           = new PercentProperty("vertical",         100,          () -> mode.getValue() < 5);
    public final PercentProperty explosionHorizontal= new PercentProperty("explosions-hor",   100,          () -> mode.getValue() < 5);
    public final PercentProperty explosionVertical  = new PercentProperty("explosions-vert",  100,          () -> mode.getValue() < 5);
    public final BooleanProperty fakeCheck          = new BooleanProperty("fake-check",       true,         () -> mode.getValue() < 5);
    public final BooleanProperty debugLog           = new BooleanProperty("debug-log",        false,        () -> true);

    // ── grim (mode 6) ────────────────────────────────────────────────────────
    public final IntProperty grimValue = new IntProperty("grim-value", 3, 1, 10, () -> mode.getValue() == 6);

    // ── ncp (mode 7) ─────────────────────────────────────────────────────────
    // Cancel knockback while airborne; on ground halve XZ and jump.
    public final PercentProperty ncpHorizontalReduce = new PercentProperty("ncp-horizontal", 50, () -> mode.getValue() == 7);
    public final BooleanProperty ncpJumpReset        = new BooleanProperty("ncp-jump",       true, () -> mode.getValue() == 7);

    // ── spartan (mode 8) ──────────────────────────────────────────────────────
    // Reduce XZ by factor; jump immediately on ground hit.
    public final PercentProperty spartanReduce   = new PercentProperty("spartan-reduce",  60,  () -> mode.getValue() == 8);
    public final BooleanProperty spartanJump     = new BooleanProperty("spartan-jump",   true, () -> mode.getValue() == 8);

    // ── hypixel (mode 9) ──────────────────────────────────────────────────────
    // Absorb (cancel) 1st in-air packet; pass 2nd with XZ reduction.
    public final PercentProperty hypixelSecondHor = new PercentProperty("hypixel-2nd-hor",  50, () -> mode.getValue() == 9);
    public final IntProperty     hypixelAbsorbMs  = new IntProperty    ("hypixel-absorb-ms",800, 100, 3000, () -> mode.getValue() == 9);

    // ── matrix (mode 10) ──────────────────────────────────────────────────────
    // Zero XZ; keep Y at configurable percent; jump if grounded.
    public final PercentProperty matrixVertical = new PercentProperty("matrix-vertical", 50,   () -> mode.getValue() == 10);
    public final BooleanProperty matrixJump     = new BooleanProperty("matrix-jump",    true,  () -> mode.getValue() == 10);

    // ── verus (mode 11) ───────────────────────────────────────────────────────
    // Cancel packet; zero XZ for 1 tick then allow natural motion.
    public final IntProperty     verusZeroTicks  = new IntProperty    ("verus-zero-ticks", 1,  1, 5,    () -> mode.getValue() == 11);
    public final PercentProperty verusVertical   = new PercentProperty("verus-vertical",   80,           () -> mode.getValue() == 11);

    // ── aac (mode 12) ─────────────────────────────────────────────────────────
    // Classic AAC: reduce XZ by ~38%, subtract from Y so anticheat sees "normal" arc.
    public final PercentProperty aacHorizontal   = new PercentProperty("aac-horizontal",  62,   () -> mode.getValue() == 12);
    public final BooleanProperty aacPushDown     = new BooleanProperty("aac-push-y",     true,  () -> mode.getValue() == 12);
    public final BooleanProperty aacJump         = new BooleanProperty("aac-jump",        true, () -> mode.getValue() == 12);

    // ── intave (mode 13) ──────────────────────────────────────────────────────
    // Reduce XZ; send sneak START/STOP to satisfy intave desync check.
    public final PercentProperty intaveReduce    = new PercentProperty("intave-reduce",   60,  () -> mode.getValue() == 13);
    public final BooleanProperty intaveSneak     = new BooleanProperty("intave-sneak",   true, () -> mode.getValue() == 13);
    public final BooleanProperty intaveJump      = new BooleanProperty("intave-jump",    true, () -> mode.getValue() == 13);

    // ── polar (mode 14) ───────────────────────────────────────────────────────
    // Zero XZ entirely via KnockbackEvent; keep Y at configurable percent.
    public final PercentProperty polarVertical   = new PercentProperty("polar-vertical", 100,  () -> mode.getValue() == 14);
    public final BooleanProperty polarJump       = new BooleanProperty("polar-jump",    false, () -> mode.getValue() == 14);

    // ── semivulcan (mode 15) ──────────────────────────────────────────────────
    // Like Vulcan but also linearly blends XZ back from zero over N ticks.
    public final IntProperty     semiVulcanTicks   = new IntProperty    ("svulcan-ticks",    3,  1, 10,  () -> mode.getValue() == 15);
    public final PercentProperty semiVulcanXZBlend = new PercentProperty("svulcan-xz-blend", 30,           () -> mode.getValue() == 15);

    // ════════════════════════════════════════════════════════════════════════
    //  CONSTRUCTOR
    // ════════════════════════════════════════════════════════════════════════
    public Velocity() {
        super("Velocity", false);
    }

    // ════════════════════════════════════════════════════════════════════════
    //  HELPERS
    // ════════════════════════════════════════════════════════════════════════
    private boolean isInLiquidOrWeb() {
        return mc.thePlayer.isInWater()
            || mc.thePlayer.isInLava()
            || ((IAccessorEntity) mc.thePlayer).getIsInWeb();
    }

    private boolean canDelay() {
        KillAura ka = (KillAura) Myau.moduleManager.modules.get(KillAura.class);
        return mc.thePlayer.onGround && (!ka.isEnabled() || !ka.shouldAutoBlock());
    }

    private void debugVelocity(String label, double x, double y, double z) {
        if (debugLog.getValue()) {
            ChatUtil.sendFormatted(String.format(
                "%s%s (&otick: %d  x:%.2f  y:%.2f  z:%.2f&r)&r",
                Myau.clientName, label, mc.thePlayer.ticksExisted, x, y, z));
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  KNOCKBACK EVENT  (modes 0-4, 7-14)
    // ════════════════════════════════════════════════════════════════════════
    @EventTarget
    public void onKnockback(KnockbackEvent event) {
        if (!isEnabled() || event.isCancelled()) {
            pendingExplosion = false;
            allowNext = true;
            return;
        }

        int m = mode.getValue();

        // ── legacy modes 0-4 ────────────────────────────────────────────────
        if (m < 5) {
            if (!allowNext || !(Boolean) fakeCheck.getValue()) {
                allowNext = true;
                if (pendingExplosion) {
                    pendingExplosion = false;
                    applyExplosionKnockback(event);
                } else {
                    chanceCounter = chanceCounter % 100 + chance.getValue();
                    if (chanceCounter >= 100) {
                        jumpFlag  = (m == 1 || m == 2) && event.getY() > 0.0;
                        delayActive = (m == 3);
                        applySimpleKnockback(event);
                    }
                }
            }
            return;
        }

        // ── mode 7 : NCP ────────────────────────────────────────────────────
        if (m == 7) {
            if (isInLiquidOrWeb()) return;
            if (!mc.thePlayer.onGround) {
                // Absorb while airborne (NCP checks fail if you move extra when KB'd in air)
                if (!ncpAbsorbed) {
                    event.setCancelled(true);
                    ncpAbsorbed = true;
                } else {
                    // Pass the second one but halved
                    double factor = ncpHorizontalReduce.getValue() / 100.0;
                    event.setX(event.getX() * factor);
                    event.setZ(event.getZ() * factor);
                    ncpAbsorbed = false;
                }
            } else {
                // On ground: reduce and jump to reset flags
                double factor = ncpHorizontalReduce.getValue() / 100.0;
                event.setX(event.getX() * factor);
                event.setZ(event.getZ() * factor);
                if (ncpJumpReset.getValue()) {
                    jumpFlag = true;
                }
                ncpAbsorbed = false;
            }
            debugVelocity("NCP", event.getX(), event.getY(), event.getZ());
            return;
        }

        // ── mode 8 : SPARTAN ─────────────────────────────────────────────────
        if (m == 8) {
            if (isInLiquidOrWeb()) return;
            double factor = spartanReduce.getValue() / 100.0;
            event.setX(event.getX() * factor);
            event.setZ(event.getZ() * factor);
            if (spartanJump.getValue() && mc.thePlayer.onGround) {
                spartanShouldJump = true;
            }
            debugVelocity("Spartan", event.getX(), event.getY(), event.getZ());
            return;
        }

        // ── mode 9 : HYPIXEL ─────────────────────────────────────────────────
        if (m == 9) {
            if (isInLiquidOrWeb()) return;
            long now = System.currentTimeMillis();
            if (!mc.thePlayer.onGround) {
                if (!hypixelFirstAbsorbed || (now - hypixelAbsorbTick) > hypixelAbsorbMs.getValue()) {
                    // Cancel the first hit in air
                    event.setCancelled(true);
                    hypixelFirstAbsorbed = true;
                    hypixelAbsorbTick = (int) now;
                } else {
                    // Reduce subsequent
                    double factor = hypixelSecondHor.getValue() / 100.0;
                    event.setX(event.getX() * factor);
                    event.setZ(event.getZ() * factor);
                }
            } else {
                // On ground reset absorb state, reduce normally
                double factor = hypixelSecondHor.getValue() / 100.0;
                event.setX(event.getX() * factor);
                event.setZ(event.getZ() * factor);
                hypixelFirstAbsorbed = false;
            }
            debugVelocity("Hypixel", event.getX(), event.getY(), event.getZ());
            return;
        }

        // ── mode 10 : MATRIX ─────────────────────────────────────────────────
        if (m == 10) {
            if (isInLiquidOrWeb()) return;
            // Zero XZ, partial Y
            event.setX(mc.thePlayer.motionX);
            event.setZ(mc.thePlayer.motionZ);
            double yFactor = matrixVertical.getValue() / 100.0;
            event.setY(event.getY() * yFactor);
            if (matrixJump.getValue() && mc.thePlayer.onGround) {
                matrixShouldJump = true;
                matrixJumpCooldown = 2;
            }
            debugVelocity("Matrix", event.getX(), event.getY(), event.getZ());
            return;
        }

        // ── mode 11 : VERUS ───────────────────────────────────────────────────
        if (m == 11) {
            if (isInLiquidOrWeb()) return;
            // Cancel horizontal; allow partial vertical
            event.setX(mc.thePlayer.motionX);
            event.setZ(mc.thePlayer.motionZ);
            double yFactor = verusVertical.getValue() / 100.0;
            event.setY(event.getY() * yFactor);
            verusZeroTick = verusZeroTicks.getValue();
            debugVelocity("Verus", event.getX(), event.getY(), event.getZ());
            return;
        }

        // ── mode 12 : AAC ────────────────────────────────────────────────────
        if (m == 12) {
            if (isInLiquidOrWeb()) return;
            double factor = aacHorizontalReduce();
            event.setX(event.getX() * factor);
            event.setZ(event.getZ() * factor);
            if (aacPushDown.getValue() && !mc.thePlayer.onGround) {
                // Subtract from Y to counteract the upward push so AC sees a flatter arc
                event.setY(event.getY() - 0.015);
            }
            if (aacJump.getValue() && mc.thePlayer.onGround) {
                jumpFlag = true;
            }
            debugVelocity("AAC", event.getX(), event.getY(), event.getZ());
            return;
        }

        // ── mode 13 : INTAVE ─────────────────────────────────────────────────
        if (m == 13) {
            if (isInLiquidOrWeb()) return;
            double factor = intaveReduce.getValue() / 100.0;
            event.setX(event.getX() * factor);
            event.setZ(event.getZ() * factor);
            if (intaveSneak.getValue()) {
                intaveShouldSneak = true;
            }
            if (intaveJump.getValue() && mc.thePlayer.onGround) {
                jumpFlag = true;
            }
            debugVelocity("Intave", event.getX(), event.getY(), event.getZ());
            return;
        }

        // ── mode 14 : POLAR ───────────────────────────────────────────────────
        if (m == 14) {
            if (isInLiquidOrWeb()) return;
            // Zero XZ entirely
            event.setX(mc.thePlayer.motionX);
            event.setZ(mc.thePlayer.motionZ);
            double yFactor = polarVertical.getValue() / 100.0;
            event.setY(event.getY() * yFactor);
            if (polarJump.getValue() && mc.thePlayer.onGround) {
                jumpFlag = true;
            }
            debugVelocity("Polar", event.getX(), event.getY(), event.getZ());
            return;
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  PACKET EVENT  (modes 5, 6, 15)
    // ════════════════════════════════════════════════════════════════════════
    @EventTarget
    public void onPacket(PacketEvent event) {
        if (!isEnabled() || event.getType() != EventType.RECEIVE || event.isCancelled()) return;

        if (event.getPacket() instanceof S12PacketEntityVelocity) {
            S12PacketEntityVelocity pkt = (S12PacketEntityVelocity) event.getPacket();
            if (pkt.getEntityID() != mc.thePlayer.getEntityId()) return;

            int m = mode.getValue();

            // ── mode 5 : VULCAN ───────────────────────────────────────────────
            if (m == 5) {
                event.setCancelled(true);
                mc.thePlayer.motionY = (double) pkt.getMotionY() / 8000.0;
                debugVelocity("Vulcan", 0, mc.thePlayer.motionY, 0);
                return;
            }

            // ── mode 6 : GRIM ─────────────────────────────────────────────────
            if (m == 6) {
                event.setCancelled(true);
                grimSavedMotionX = mc.thePlayer.motionX;
                grimSavedMotionY = (double) pkt.getMotionY() / 8000.0;
                grimSavedMotionZ = mc.thePlayer.motionZ;
                grimHasMotion    = true;
                grimFreezeTicks  = grimValue.getValue();
                debugVelocity("Grim", grimSavedMotionX, grimSavedMotionY, grimSavedMotionZ);
                return;
            }

            // ── mode 15 : SEMIVULCAN ──────────────────────────────────────────
            if (m == 15) {
                event.setCancelled(true);
                // Accept full Y; blend XZ back from zero over N ticks
                mc.thePlayer.motionY = (double) pkt.getMotionY() / 8000.0;
                semiVulcanSavedX   = (double) pkt.getMotionX() / 8000.0;
                semiVulcanSavedZ   = (double) pkt.getMotionZ() / 8000.0;
                semiVulcanHasMotion = true;
                semiVulcanTick      = semiVulcanTicks.getValue();
                debugVelocity("SemiVulcan", semiVulcanSavedX, mc.thePlayer.motionY, semiVulcanSavedZ);
                return;
            }

            // ── delay (mode 2) packet-level guard ─────────────────────────────
            if (m == 2
                    && !reverseFlag
                    && !canDelay()
                    && !isInLiquidOrWeb()
                    && !pendingExplosion
                    && (!allowNext || !(Boolean) fakeCheck.getValue())) {
                delayChanceCounter = delayChanceCounter % 100 + delayChance.getValue();
                if (delayChanceCounter >= 100) {
                    Myau.delayManager.setDelayState(true, DelayModules.VELOCITY);
                    Myau.delayManager.delayedPacket.offer(pkt);
                    event.setCancelled(true);
                    reverseFlag = true;
                    return;
                }
            }

            debugVelocity("Pkt", (double)pkt.getMotionX()/8000, (double)pkt.getMotionY()/8000, (double)pkt.getMotionZ()/8000);

        } else if (event.getPacket() instanceof S27PacketExplosion) {
            S27PacketExplosion pkt = (S27PacketExplosion) event.getPacket();
            if (pkt.func_149149_c() != 0f || pkt.func_149144_d() != 0f || pkt.func_149147_e() != 0f) {
                pendingExplosion = true;
                if (explosionHorizontal.getValue() == 0 || explosionVertical.getValue() == 0) {
                    event.setCancelled(true);
                }
                debugVelocity("Explosion",
                    mc.thePlayer.motionX + pkt.func_149149_c(),
                    mc.thePlayer.motionY + pkt.func_149144_d(),
                    mc.thePlayer.motionZ + pkt.func_149147_e());
            }

        } else if (event.getPacket() instanceof S19PacketEntityStatus) {
            S19PacketEntityStatus pkt = (S19PacketEntityStatus) event.getPacket();
            Entity ent = pkt.getEntity(mc.theWorld);
            if (ent != null && ent.equals(mc.thePlayer) && pkt.getOpCode() == 2) {
                allowNext = false;
            }
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  UPDATE EVENT
    // ════════════════════════════════════════════════════════════════════════
    @EventTarget
    public void onUpdate(UpdateEvent event) {
        if (event.getType() != EventType.POST) return;

        int m = mode.getValue();

        // ── reverse/delay cleanup (modes 2-3) ────────────────────────────────
        if (reverseFlag && (canDelay() || isInLiquidOrWeb() || Myau.delayManager.getDelay() >= delayTicks.getValue())) {
            Myau.delayManager.setDelayState(false, DelayModules.VELOCITY);
            reverseFlag = false;
        }
        if (delayActive) {
            MoveUtil.setSpeed(MoveUtil.getSpeed(), MoveUtil.getMoveYaw());
            delayActive = false;
        }

        // ── mode 4 : LEGIT_TEST (jump reset) ─────────────────────────────────
        if (m == 4) {
            int ht = mc.thePlayer.hurtTime;
            if (ht >= 8) {
                if (jumpCooldown <= 0) { shouldJump = true; jumpCooldown = 2; }
            } else if (ht <= 1) {
                shouldJump = false; jumpCooldown = 0;
            }
            if (shouldJump && mc.thePlayer.onGround && jumpCooldown <= 0) {
                mc.thePlayer.jump();
                shouldJump = false;
            }
            if (jumpCooldown > 0) jumpCooldown--;
        }

        // ── mode 6 : GRIM freeze ticks ───────────────────────────────────────
        if (m == 6 && grimFreezeTicks > 0) {
            PacketUtil.sendPacketNoEvent(
                new net.minecraft.network.play.client.C08PacketPlayerBlockPlacement(
                    mc.thePlayer.inventory.getCurrentItem()));
            grimFreezeTicks--;
            if (grimFreezeTicks == 0 && grimHasMotion) {
                mc.thePlayer.motionX = grimSavedMotionX;
                mc.thePlayer.motionY = grimSavedMotionY;
                mc.thePlayer.motionZ = grimSavedMotionZ;
                grimHasMotion = false;
            }
        }

        // ── mode 8 : SPARTAN deferred jump ───────────────────────────────────
        if (m == 8 && spartanShouldJump && mc.thePlayer.onGround) {
            mc.thePlayer.jump();
            spartanShouldJump = false;
        }

        // ── mode 10 : MATRIX deferred jump ───────────────────────────────────
        if (m == 10) {
            if (matrixShouldJump && mc.thePlayer.onGround && matrixJumpCooldown <= 0) {
                mc.thePlayer.jump();
                matrixShouldJump = false;
            }
            if (matrixJumpCooldown > 0) matrixJumpCooldown--;
        }

        // ── mode 11 : VERUS XZ zero window ───────────────────────────────────
        if (m == 11 && verusZeroTick > 0) {
            mc.thePlayer.motionX = 0;
            mc.thePlayer.motionZ = 0;
            verusZeroTick--;
        }

        // ── mode 13 : INTAVE sneak desync ────────────────────────────────────
        if (m == 13 && intaveShouldSneak) {
            PacketUtil.sendPacket(new C0BPacketEntityAction(mc.thePlayer, C0BPacketEntityAction.Action.START_SNEAKING));
            PacketUtil.sendPacket(new C0BPacketEntityAction(mc.thePlayer, C0BPacketEntityAction.Action.STOP_SNEAKING));
            intaveShouldSneak = false;
        }

        // ── mode 15 : SEMIVULCAN XZ blend ────────────────────────────────────
        if (m == 15 && semiVulcanHasMotion && semiVulcanTick > 0) {
            double totalTicks = semiVulcanTicks.getValue();
            double ticksDone  = totalTicks - semiVulcanTick;
            double blend      = (semiVulcanXZBlend.getValue() / 100.0) * (ticksDone / totalTicks);
            mc.thePlayer.motionX = semiVulcanSavedX * blend;
            mc.thePlayer.motionZ = semiVulcanSavedZ * blend;
            semiVulcanTick--;
            if (semiVulcanTick == 0) semiVulcanHasMotion = false;
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  LIVING UPDATE  (jumpFlag flush)
    // ════════════════════════════════════════════════════════════════════════
    @EventTarget
    public void onLivingUpdate(LivingUpdateEvent event) {
        if (jumpFlag) {
            jumpFlag = false;
            if (mc.thePlayer.onGround
                    && mc.thePlayer.isSprinting()
                    && !mc.thePlayer.isPotionActive(Potion.jump)
                    && !isInLiquidOrWeb()) {
                mc.thePlayer.movementInput.jump = true;
            }
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  STRAFE EVENT  (grim + semivulcan motion lock)
    // ════════════════════════════════════════════════════════════════════════
    @EventTarget
    public void onStrafe(StrafeEvent event) {
        int m = mode.getValue();

        if (m == 6 && grimFreezeTicks > 0) {
            event.setStrafe(0f);
            event.setForward(0f);
            if (grimHasMotion) {
                mc.thePlayer.motionX = grimSavedMotionX;
                mc.thePlayer.motionZ = grimSavedMotionZ;
            }
        }

        if (m == 15 && semiVulcanHasMotion && semiVulcanTick > 0) {
            // Keep our blended motion from being overwritten by strafe
            if (semiVulcanHasMotion) {
                double totalTicks = semiVulcanTicks.getValue();
                double ticksDone  = totalTicks - semiVulcanTick;
                double blend      = (semiVulcanXZBlend.getValue() / 100.0) * (ticksDone / totalTicks);
                mc.thePlayer.motionX = semiVulcanSavedX * blend;
                mc.thePlayer.motionZ = semiVulcanSavedZ * blend;
            }
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  WORLD LOAD / DISABLE
    // ════════════════════════════════════════════════════════════════════════
    @EventTarget
    public void onLoadWorld(LoadWorldEvent event) {
        onDisabled();
    }

    @Override
    public void onDisabled() {
        pendingExplosion    = false;
        allowNext           = true;
        shouldJump          = false;
        jumpCooldown        = 0;
        jumpFlag            = false;
        reverseFlag         = false;
        delayActive         = false;

        grimFreezeTicks     = 0;
        grimHasMotion       = false;

        ncpAbsorbed         = false;
        spartanShouldJump   = false;
        hypixelFirstAbsorbed= false;
        hypixelAbsorbTick   = 0;
        matrixShouldJump    = false;
        matrixJumpCooldown  = 0;
        verusZeroTick       = 0;
        intaveShouldSneak   = false;
        semiVulcanHasMotion = false;
        semiVulcanTick      = 0;
    }

    // ════════════════════════════════════════════════════════════════════════
    //  SUFFIX
    // ════════════════════════════════════════════════════════════════════════
    @Override
    public String[] getSuffix() {
        return new String[]{CaseFormat.UPPER_UNDERSCORE.to(CaseFormat.UPPER_CAMEL, mode.getModeString())};
    }

    // ════════════════════════════════════════════════════════════════════════
    //  PRIVATE HELPERS
    // ════════════════════════════════════════════════════════════════════════
    private double aacHorizontalReduce() {
        return aacHorizontal.getValue() / 100.0;
    }

    private void applySimpleKnockback(KnockbackEvent event) {
        if (horizontal.getValue() > 0) {
            event.setX(event.getX() * horizontal.getValue() / 100.0);
            event.setZ(event.getZ() * horizontal.getValue() / 100.0);
        } else {
            event.setX(mc.thePlayer.motionX);
            event.setZ(mc.thePlayer.motionZ);
        }
        if (vertical.getValue() > 0) {
            event.setY(event.getY() * vertical.getValue() / 100.0);
        } else {
            event.setY(mc.thePlayer.motionY);
        }
    }

    private void applyExplosionKnockback(KnockbackEvent event) {
        if (explosionHorizontal.getValue() > 0) {
            event.setX(event.getX() * explosionHorizontal.getValue() / 100.0);
            event.setZ(event.getZ() * explosionHorizontal.getValue() / 100.0);
        } else {
            event.setX(mc.thePlayer.motionX);
            event.setZ(mc.thePlayer.motionZ);
        }
        if (explosionVertical.getValue() > 0) {
            event.setY(event.getY() * explosionVertical.getValue() / 100.0);
        } else {
            event.setY(mc.thePlayer.motionY);
        }
    }
}
