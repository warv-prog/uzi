// not rat bro XD
package myau.module.modules;

import myau.event.EventTarget;
import myau.event.types.EventType;
import myau.events.AttackEvent;
import myau.events.PacketEvent;
import myau.events.TickEvent;
import myau.module.Module;
import myau.property.properties.BooleanProperty;
import myau.property.properties.IntProperty;
import myau.property.properties.ModeProperty;
import myau.property.properties.PercentProperty;
import myau.property.properties.FloatProperty;
import myau.util.ItemUtil;
import myau.util.RandomUtil;
import myau.util.TimerUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemSword;
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;

public class BlockHit extends Module {
    private static final Minecraft mc = Minecraft.getMinecraft();

    
    public final ModeProperty mode = new ModeProperty("mode", 0, new String[]{"VANILLA", "PACKET", "HEURISTIC", "SMART"});
    public final BooleanProperty raytrace = new BooleanProperty("raytrace", true);
    public final PercentProperty chance = new PercentProperty("chance", 100);
    public final IntProperty blockTicks = new IntProperty("block-ticks", 2, 1, 10);
    public final IntProperty unblockTicks = new IntProperty("unblock-ticks", 2, 1, 10);
    public final BooleanProperty autoBlock = new BooleanProperty("auto-block", true);
    public final BooleanProperty onlyWhileAttacking = new BooleanProperty("only-attacking", true);
    public final BooleanProperty checkCooldown = new BooleanProperty("check-cooldown", true);
    public final FloatProperty reactionDelay = new FloatProperty("reaction-delay", 100.0F, 0.0F, 500.0F, () -> mode.getValue() == 2 || mode.getValue() == 3);
    public final FloatProperty reactionVariance = new FloatProperty("reaction-variance", 50.0F, 0.0F, 200.0F, () -> mode.getValue() == 2 || mode.getValue() == 3);
    public final BooleanProperty postHitDelay = new BooleanProperty("post-hit-delay", true);
    public final IntProperty minPostDelay = new IntProperty("min-post-delay", 50, 0, 500, () -> postHitDelay.getValue());
    public final IntProperty maxPostDelay = new IntProperty("max-post-delay", 150, 0, 500, () -> postHitDelay.getValue());
    public final BooleanProperty smartPattern = new BooleanProperty("smart-pattern", true);
    public final BooleanProperty releaseOnMiss = new BooleanProperty("release-on-miss", true);

    
    private boolean shouldBlock = false;
    private int ticksUntilAction = 0;
    private boolean isBlocking = false;
    private int hitCounter = 0;
    private long lastAttackTime = 0;
    private long lastBlockTime = 0;
    private long scheduledBlockTime = 0;
    private final TimerUtil cooldownTimer = new TimerUtil();
    private EntityLivingBase lastTarget = null;
    private int blockPattern = 0; 

    
    private double[] reactionTimes = new double[10];
    private int reactionIndex = 0;

    public BlockHit() {
        super("BlockHit", false);

        
        for (int i = 0; i < reactionTimes.length; i++) {
            reactionTimes[i] = 150.0 + RandomUtil.nextDouble(-30.0, 30.0);
        }
    }

    @Override
    public void onEnabled() {
        shouldBlock = false;
        ticksUntilAction = 0;
        isBlocking = false;
        hitCounter = 0;
        lastAttackTime = 0;
        lastBlockTime = 0;
        scheduledBlockTime = 0;
        lastTarget = null;
        blockPattern = 0;
        cooldownTimer.reset();
    }

    @Override
    public void onDisabled() {
        if (isBlocking && mc.thePlayer != null) {
            unblock();
        }
    }

    @EventTarget
    public void onAttack(AttackEvent event) {
        if (!this.isEnabled() || mc.thePlayer == null) return;

        
        if (!isHoldingSword()) return;

        Entity target = event.getTarget();

        
        if (raytrace.getValue()) {
            if (mc.objectMouseOver == null || mc.objectMouseOver.entityHit == null) {
                if (releaseOnMiss.getValue() && isBlocking) {
                    unblock();
                }
                return;
            }
        }

        
        if (RandomUtil.nextInt(0, 100) > chance.getValue()) return;

        
        if (checkCooldown.getValue() && !canAttack()) {
            return;
        }

        
        lastAttackTime = System.currentTimeMillis();
        hitCounter++;

        if (target instanceof EntityLivingBase) {
            lastTarget = (EntityLivingBase) target;
        }

        
        if (autoBlock.getValue()) {
            scheduleBlock();
        }
    }

    
    private void scheduleBlock() {
        long currentTime = System.currentTimeMillis();
        long delay = 0;

        switch (mode.getValue()) {
            case 0: 
                shouldBlock = true;
                ticksUntilAction = 1;
                break;

            case 1: 
                delay = postHitDelay.getValue() ?
                        RandomUtil.nextInt(minPostDelay.getValue(), maxPostDelay.getValue()) : 0;
                scheduledBlockTime = currentTime + delay;
                shouldBlock = true;
                break;

            case 2: 
                delay = calculateHeuristicDelay();
                scheduledBlockTime = currentTime + (long)delay;
                shouldBlock = true;
                break;

            case 3: 
                delay = calculateSmartDelay();
                scheduledBlockTime = currentTime + (long)delay;
                shouldBlock = true;
                break;
        }
    }

    
    private long calculateHeuristicDelay() {
        
        double baseDelay = reactionDelay.getValue();
        double variance = reactionVariance.getValue();
        double newReaction = baseDelay + RandomUtil.nextDouble(-variance, variance);

        reactionTimes[reactionIndex] = newReaction;
        reactionIndex = (reactionIndex + 1) % reactionTimes.length;

        
        double avgReaction = 0;
        for (double time : reactionTimes) {
            avgReaction += time;
        }
        avgReaction /= reactionTimes.length;

        
        return (long)(newReaction * 0.8 + avgReaction * 0.2);
    }

    
    private long calculateSmartDelay() {
        blockPattern++;

        
        long baseDelay = calculateHeuristicDelay();

        switch (blockPattern % 5) {
            case 0: return baseDelay;
            case 1: return baseDelay + 20;
            case 2: return baseDelay - 10;
            case 3: return baseDelay + 30;
            case 4: return baseDelay + 5;
        }

        return baseDelay;
    }

    
    private boolean canAttack() {
        if (mc.thePlayer == null) return false;

        
        
        long timeSinceAttack = System.currentTimeMillis() - lastAttackTime;
        return timeSinceAttack >= 500; 
    }

    @EventTarget
    public void onPacket(PacketEvent event) {
        if (!this.isEnabled() || event.getType() != EventType.SEND) return;

        
        if (event.getPacket() instanceof C02PacketUseEntity) {
            C02PacketUseEntity packet = (C02PacketUseEntity) event.getPacket();
            if (packet.getAction() == C02PacketUseEntity.Action.ATTACK) {
                cooldownTimer.reset();
            }
        }
    }

    @EventTarget
    public void onTick(TickEvent event) {
        if (!this.isEnabled() || mc.thePlayer == null) return;

        if (!isHoldingSword()) {
            if (isBlocking) {
                unblock();
            }
            return;
        }

        
        if (onlyWhileAttacking.getValue() && hitCounter == 0) {
            if (isBlocking) {
                unblock();
            }
            return;
        }

        
        long currentTime = System.currentTimeMillis();
        if (shouldBlock && scheduledBlockTime > 0 && currentTime >= scheduledBlockTime) {
            scheduledBlockTime = 0;
        }

        
        if (ticksUntilAction > 0) {
            ticksUntilAction--;
            return;
        }

        
        if (shouldBlock && !isBlocking && (scheduledBlockTime == 0 || currentTime >= scheduledBlockTime)) {
            block();
            ticksUntilAction = blockTicks.getValue();
            shouldBlock = false;
        } else if (isBlocking) {
            
            long blockDuration = currentTime - lastBlockTime;
            int unblockDelay = unblockTicks.getValue() * 50; 

            if (blockDuration >= unblockDelay) {
                unblock();
                ticksUntilAction = 0;
            }
        }

        
        if (hitCounter > 0) {
            long inactiveTime = currentTime - lastAttackTime;
            if (inactiveTime > 1000) { 
                hitCounter--;
            }
        }

        
        if (lastTarget != null && (lastTarget.isDead || lastTarget.getHealth() <= 0)) {
            lastTarget = null;
            if (isBlocking && releaseOnMiss.getValue()) {
                unblock();
            }
        }
    }

    
    private void block() {
        if (mc.thePlayer == null || !isHoldingSword()) return;

        if (mode.getValue() == 1 || mode.getValue() == 2 || mode.getValue() == 3) {
            
            blockPacket();
        } else {
            
            blockVanilla();
        }

        isBlocking = true;
        lastBlockTime = System.currentTimeMillis();
    }

    
    private void blockVanilla() {
        mc.thePlayer.sendQueue.addToSendQueue(
                new C08PacketPlayerBlockPlacement(mc.thePlayer.inventory.getCurrentItem())
        );
    }

    
    private void blockPacket() {
        
        mc.thePlayer.sendQueue.addToSendQueue(
                new C07PacketPlayerDigging(
                        C07PacketPlayerDigging.Action.RELEASE_USE_ITEM,
                        BlockPos.ORIGIN,
                        EnumFacing.DOWN
                )
        );

        
        mc.thePlayer.sendQueue.addToSendQueue(
                new C08PacketPlayerBlockPlacement(mc.thePlayer.inventory.getCurrentItem())
        );
    }

    
    private void unblock() {
        if (mc.thePlayer == null) return;

        if (mode.getValue() == 1 || mode.getValue() == 2 || mode.getValue() == 3) {
            
            mc.thePlayer.sendQueue.addToSendQueue(
                    new C07PacketPlayerDigging(
                            C07PacketPlayerDigging.Action.RELEASE_USE_ITEM,
                            BlockPos.ORIGIN,
                            EnumFacing.DOWN
                    )
            );
        } else {
            
            mc.playerController.onStoppedUsingItem(mc.thePlayer);
        }

        isBlocking = false;
    }

    
    private boolean isHoldingSword() {
        return mc.thePlayer != null &&
                mc.thePlayer.getHeldItem() != null &&
                mc.thePlayer.getHeldItem().getItem() instanceof ItemSword;
    }

    @Override
    public String[] getSuffix() {
        String[] modes = {"Vanilla", "Packet", "Heuristic", "Smart"};
        return new String[]{modes[mode.getValue()]};
    }
}
