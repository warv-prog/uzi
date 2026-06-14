// not rat bro XD
package com.snipinko;

import myau.Myau;
import myau.module.modules.KillAura;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.entity.projectile.EntityEgg;
import net.minecraft.item.*;
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class KillAuraWatcher {

    
    public static void onAttackPacket(EntityLivingBase target) {
        TargetHudOverlay.notifyAttack(target);
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new KillAuraWatcher());
    }

    
    private final Map<Integer, EntityLivingBase> projectileNearestOnLaunch = new HashMap<>();

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return;
        if (Myau.moduleManager == null) return;

        
        KillAura ka = (KillAura) Myau.moduleManager.getModule(KillAura.class);
        if (ka != null) {
            EntityLivingBase target = ka.getTarget();
            if (target != null && !target.isDead && target.getHealth() > 0f) {
                
                TargetHudOverlay.updateTarget(target);
            } else if (!ka.isEnabled()) {
                TargetHudOverlay.clearTarget();
            }
        }

        
        
        for (Object obj : mc.theWorld.loadedEntityList) {
            if (!(obj instanceof IProjectile)) continue;
            if (!(obj instanceof EntitySnowball || obj instanceof EntityEgg || obj instanceof EntityArrow)) continue;
            net.minecraft.entity.Entity projEnt = (net.minecraft.entity.Entity) obj;
            
            boolean isOurs = false;
            if (obj instanceof EntityArrow) {
                isOurs = ((EntityArrow)obj).shootingEntity == mc.thePlayer;
            } else if (obj instanceof EntitySnowball) {
                isOurs = ((EntitySnowball)obj).getThrower() == mc.thePlayer;
            } else if (obj instanceof EntityEgg) {
                isOurs = ((EntityEgg)obj).getThrower() == mc.thePlayer;
            }
            if (!isOurs) continue;

            int eid = projEnt.getEntityId();
            if (!projectileNearestOnLaunch.containsKey(eid)) {
                
                EntityLivingBase nearest = findNearestEnemy(mc);
                if (nearest != null) {
                    projectileNearestOnLaunch.put(eid, nearest);
                }
            }
        }

        
        Iterator<Map.Entry<Integer, EntityLivingBase>> it = projectileNearestOnLaunch.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, EntityLivingBase> entry = it.next();
            if (mc.theWorld.getEntityByID(entry.getKey()) == null) {
                
                EntityLivingBase hitTarget = entry.getValue();
                if (hitTarget != null && !hitTarget.isDead && hitTarget.getHealth() > 0f) {
                    TargetHudOverlay.notifyAttack(hitTarget);
                }
                it.remove();
            }
        }

        
        if (projectileNearestOnLaunch.size() > 32) {
            projectileNearestOnLaunch.clear();
        }
    }

    private static EntityLivingBase findNearestEnemy(Minecraft mc) {
        EntityLivingBase best = null;
        double bd = 64.0;
        for (Object obj : mc.theWorld.loadedEntityList) {
            if (!(obj instanceof EntityPlayer)) continue;
            EntityLivingBase e = (EntityLivingBase) obj;
            if (e == mc.thePlayer || e.isDead || e.getHealth() <= 0f) continue;
            double d = mc.thePlayer.getDistanceToEntity(e);
            if (d < bd) { bd = d; best = e; }
        }
        return best;
    }
}
