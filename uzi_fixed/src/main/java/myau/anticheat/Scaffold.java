// not rat bro XD
package myau.anticheat;

import net.minecraft.block.Block;
import net.minecraft.block.BlockAir;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.HashMap;
import java.util.Map;

public class Scaffold {

    private final Map<String, Long> scaffoldStartTime = new HashMap<>();
    private final Map<String, Integer> blockPlaceCount = new HashMap<>();
    private static final Minecraft mc = Minecraft.getMinecraft();

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && mc.thePlayer != null && mc.theWorld != null) {
            World world = mc.theWorld;
            long currentTick = world.getTotalWorldTime();

            for (EntityPlayer player : world.playerEntities) {
                if (player == mc.thePlayer) continue;

                
                if (player.motionY < 0 && !player.onGround) {

                    
                    BlockPos playerPos = new BlockPos(player.posX, player.posY - 1, player.posZ);
                    Block blockBelow = world.getBlockState(playerPos).getBlock();

                    
                    if (!(blockBelow instanceof BlockAir)) {
                        scaffoldStartTime.putIfAbsent(player.getName(), currentTick);
                        int placeCount = blockPlaceCount.getOrDefault(player.getName(), 0) + 1;
                        blockPlaceCount.put(player.getName(), placeCount);

                        
                        if (placeCount > 15) {
                            flag.receiveSignal(player.getName(), "Scaffold");
                            blockPlaceCount.put(player.getName(), 0);
                        }
                    }
                } else {
                    blockPlaceCount.put(player.getName(), 0);
                }

                
                if (player.motionY > 0.1 && !player.onGround) {
                    int placeCount = blockPlaceCount.getOrDefault(player.getName(), 0);

                    
                    if (placeCount > 5) {
                        long startTime = scaffoldStartTime.getOrDefault(player.getName(), currentTick);
                        long duration = currentTick - startTime;

                        
                        if (duration < 20 && duration > 0) {
                            flag.receiveSignal(player.getName(), "Scaffold");
                        }
                    }
                }

                
                if (player.motionY < -0.1) {
                    BlockPos belowPlayer = new BlockPos(player.posX, player.posY - 1.5, player.posZ);
                    Block blockBelowCheck = world.getBlockState(belowPlayer).getBlock();

                    if (!(blockBelowCheck instanceof BlockAir) && !player.onGround) {
                        scaffoldStartTime.putIfAbsent(player.getName(), currentTick);
                        long scaffoldDuration = currentTick - scaffoldStartTime.getOrDefault(player.getName(), currentTick);

                        if (scaffoldDuration > 40) {
                            flag.receiveSignal(player.getName(), "Scaffold");
                            scaffoldStartTime.put(player.getName(), currentTick);
                        }
                    } else {
                        scaffoldStartTime.remove(player.getName());
                    }
                }
            }
        }
    }
}
