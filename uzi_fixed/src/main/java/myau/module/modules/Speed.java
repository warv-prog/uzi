// not rat bro XD
package myau.module.modules;

import com.google.common.base.CaseFormat;
import myau.Myau;
import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.event.types.Priority;
import myau.events.LivingUpdateEvent;
import myau.events.StrafeEvent;
import myau.events.UpdateEvent;
import myau.mixin.IAccessorEntity;
import myau.module.Module;
import myau.util.MoveUtil;
import myau.property.properties.FloatProperty;
import myau.property.properties.ModeProperty;
import myau.property.properties.PercentProperty;
import net.minecraft.client.Minecraft;

public class Speed extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    
    public final ModeProperty mode = new ModeProperty("mode", 0, new String[]{"CUSTOM", "VULCAN", "VULCANYPORT", "VELOCITY"});

    
    public final FloatProperty multiplier = new FloatProperty("multiplier", 1.0F, 0.0F, 10.0F,
            () -> this.mode.getValue() == 0);
    public final FloatProperty friction = new FloatProperty("friction", 1.0F, 0.0F, 10.0F,
            () -> this.mode.getValue() == 0);
    public final PercentProperty strafe = new PercentProperty("strafe", 0,
            () -> this.mode.getValue() == 0);

    // per-mode state
    private int     offGroundTicks  = 0;
    private boolean yPortJumped     = false;
    private boolean velocityJumped  = false;

    // VulcanYPort properties (mode 2)
    public final FloatProperty vulcanYPortSpeed = new FloatProperty("vulcanyport-speed", 0.55f, 0.1f, 2.0f,
            () -> this.mode.getValue() == 2);
    public final FloatProperty vulcanYPortDown  = new FloatProperty("vulcanyport-down",  0.0625f, 0.01f, 0.25f,
            () -> this.mode.getValue() == 2);

    // Velocity mode properties (mode 3)
    public final FloatProperty velocitySpeed    = new FloatProperty("velocity-speed", 0.9f, 0.1f, 3.0f,
            () -> this.mode.getValue() == 3);
    public final myau.property.properties.BooleanProperty velocityBHop = new myau.property.properties.BooleanProperty("velocity-bhop", true,
            () -> this.mode.getValue() == 3);

    private boolean canBoost() {
        Scaffold scaffold = (Scaffold) Myau.moduleManager.modules.get(Scaffold.class);
        return !scaffold.isEnabled() && MoveUtil.isForwardPressed()
                && mc.thePlayer.getFoodStats().getFoodLevel() > 6
                && !mc.thePlayer.isSneaking()
                && !mc.thePlayer.isInWater()
                && !mc.thePlayer.isInLava()
                && !((IAccessorEntity) mc.thePlayer).getIsInWeb();
    }

    public Speed() {
        super("Speed", false);
    }

    

    @EventTarget(Priority.LOW)
    public void onStrafe(StrafeEvent event) {
        if (!this.isEnabled() || this.mode.getValue() != 0) return;
        if (this.canBoost()) {
            if (mc.thePlayer.onGround) {
                mc.thePlayer.motionY = 0.42F;
                MoveUtil.setSpeed(
                        MoveUtil.getJumpMotion() * (double) this.multiplier.getValue().floatValue(),
                        MoveUtil.getMoveYaw()
                );
            } else {
                if (this.friction.getValue() != 1.0F) {
                    event.setFriction(event.getFriction() * this.friction.getValue());
                }
                if (this.strafe.getValue() > 0) {
                    double speed = MoveUtil.getSpeed();
                    MoveUtil.setSpeed(speed * (double) ((float) (100 - this.strafe.getValue()) / 100.0F), MoveUtil.getDirectionYaw());
                    MoveUtil.addSpeed(
                            speed * (double) ((float) this.strafe.getValue().intValue() / 100.0F), MoveUtil.getMoveYaw()
                    );
                    MoveUtil.setSpeed(speed);
                }
            }
        }
    }

    @EventTarget(Priority.LOW)
    public void onLivingUpdate(LivingUpdateEvent event) {
        if (!this.isEnabled()) return;
        if (this.mode.getValue() == 0 && this.canBoost()) {
            mc.thePlayer.movementInput.jump = false;
        }
    }

    
    
    
    
    
    
    

    @EventTarget(Priority.LOW)
    public void onUpdate(UpdateEvent event) {
        if (!this.isEnabled()) return;
        if (event.getType() != EventType.PRE) return;

        // ── mode 1: VULCAN (basic bhop) ──────────────────────────────────────
        if (this.mode.getValue() == 1) {
            if (mc.thePlayer.onGround) offGroundTicks = 0; else offGroundTicks++;
            if (!MoveUtil.isMoving()) return;
            mc.thePlayer.movementInput.jump = true;
            if (mc.thePlayer.onGround) MoveUtil.setSpeed(MoveUtil.getSpeed(), MoveUtil.getMoveYaw());
            if (offGroundTicks <= 2)   MoveUtil.setSpeed(MoveUtil.getSpeed(), MoveUtil.getMoveYaw());
            if (offGroundTicks > 3 && mc.thePlayer.ticksExisted % 5 == 0) {
                mc.thePlayer.motionY = -0.25;
                mc.thePlayer.motionX *= 0.9;
                mc.thePlayer.motionZ *= 0.9;
            }
        }

        // ── mode 2: VULCANYPORT ───────────────────────────────────────────────
        if (this.mode.getValue() == 2) {
            if (!MoveUtil.isMoving() || mc.thePlayer.isSneaking()) return;
            float spd = vulcanYPortSpeed.getValue();
            if (mc.thePlayer.onGround) {
                offGroundTicks = 0;
                // Y-port: nudge player slightly below current ground level on landing
                // so consecutive jump distances don't accumulate flags on Vulcan
                if (yPortJumped) {
                    mc.thePlayer.posY -= (double) vulcanYPortDown.getValue();
                    yPortJumped = false;
                }
                mc.thePlayer.motionY = MoveUtil.getJumpMotion();
                MoveUtil.setSpeed(MoveUtil.getBaseMoveSpeed() * spd, MoveUtil.getMoveYaw());
                yPortJumped = true;
            } else {
                offGroundTicks++;
                if (offGroundTicks <= 1) {
                    MoveUtil.setSpeed(MoveUtil.getBaseMoveSpeed() * spd, MoveUtil.getMoveYaw());
                } else {
                    // Gradual speed decay to stay under Vulcan's per-tick speed limit
                    double decayed = Math.max(
                            MoveUtil.getBaseMoveSpeed(),
                            MoveUtil.getSpeed() * (0.91 - (offGroundTicks - 1) * 0.02));
                    MoveUtil.setSpeed(decayed, MoveUtil.getMoveYaw());
                }
            }
        }

        // ── mode 3: VELOCITY ─────────────────────────────────────────────────
        if (this.mode.getValue() == 3) {
            if (!MoveUtil.isMoving() || mc.thePlayer.isSneaking()) return;
            float spd = velocitySpeed.getValue();
            if (mc.thePlayer.onGround) {
                velocityJumped = false;
                if (velocityBHop.getValue()) {
                    mc.thePlayer.motionY = MoveUtil.getJumpMotion();
                    MoveUtil.setSpeed(MoveUtil.getBaseMoveSpeed() * spd, MoveUtil.getMoveYaw());
                    velocityJumped = true;
                }
            } else if (velocityJumped) {
                MoveUtil.setSpeed(MoveUtil.getSpeed() * spd, MoveUtil.getMoveYaw());
            }
        }
    }

    @Override
    public void onDisabled() {
        offGroundTicks = 0;
        yPortJumped    = false;
        velocityJumped = false;
    }

    @Override
    public String[] getSuffix() {
        return new String[]{CaseFormat.UPPER_UNDERSCORE.to(CaseFormat.UPPER_CAMEL, this.mode.getModeString())};
    }
}
