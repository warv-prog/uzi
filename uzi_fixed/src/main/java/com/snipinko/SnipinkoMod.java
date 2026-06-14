// not rat bro XD
package com.snipinko;

import me.ksyz.accountmanager.AccountManager;
import me.ksyz.accountmanager.Events;
import myau.Myau;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod(modid = SnipinkoMod.MODID, version = SnipinkoMod.VERSION, name = SnipinkoMod.NAME, clientSideOnly = true)
public class SnipinkoMod {
    public static final String MODID   = "snipinko";
    public static final String VERSION = "1.0.0";
    public static final String NAME    = "Uzi";

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        SnipinkoConfig.init(event.getModConfigurationDirectory());
        SnipinkoKeyBinding.register();
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        
        new Myau();

        AccountManager.init();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new Events());

        
        ArrayListOverlay.register();
        TargetOverlay.register();
        TargetHudOverlay.register();
        WatermarkOverlay.register();
        ScaffoldBlocksOverlay.register();
        NotificationsOverlay.register();
        SessionInfoOverlay.register();
        ScoreboardOverlay.register();

        
        MinecraftForge.EVENT_BUS.register(new InputHandler());
        KillAuraWatcher.register();

        
        MinecraftForge.EVENT_BUS.register(new FontInitHook());
    }

    public static class InputHandler {
        @SubscribeEvent
        public void onKey(InputEvent.KeyInputEvent event) {
            if (SnipinkoKeyBinding.KEY_MENU != null
                    && SnipinkoKeyBinding.KEY_MENU.isPressed()
                    && Minecraft.getMinecraft().currentScreen == null) {
                Minecraft.getMinecraft().displayGuiScreen(new GuiSnipinko());
            }
        }
    }

    public static class FontInitHook {
        private boolean done = false;
        @SubscribeEvent
        public void onRenderTick(TickEvent.RenderTickEvent e) {
            if (!done && e.phase == TickEvent.Phase.START) {
                TrenchFontRenderer.INSTANCE.init();
                SansBoldFontRenderer.INSTANCE.init();
                done = true;
                MinecraftForge.EVENT_BUS.unregister(this);
            }
        }
    }
}
