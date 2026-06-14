package me.ksyz.accountmanager;

import java.lang.reflect.Field;
import java.util.Iterator;
import me.ksyz.accountmanager.auth.Account;
import me.ksyz.accountmanager.auth.SessionManager;
import me.ksyz.accountmanager.gui.GuiAccountManager;
import me.ksyz.accountmanager.utils.TextFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.client.event.GuiScreenEvent.ActionPerformedEvent;
import net.minecraftforge.client.event.GuiScreenEvent.InitGuiEvent.Post;
import net.minecraftforge.event.world.WorldEvent.Load;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent.Phase;
import net.minecraftforge.fml.common.gameevent.TickEvent.RenderTickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.apache.commons.lang3.StringUtils;

public class Events {
   private static final Minecraft mc = Minecraft.getMinecraft();

   @SubscribeEvent
   public void onRenderTick(RenderTickEvent event) {
      if (event.phase == Phase.END && mc.currentScreen != null) {
         if (mc.currentScreen instanceof GuiSelectWorld || mc.currentScreen instanceof GuiMultiplayer) {
            String text = TextFormatting.translate(String.format("&7Username: &3%s&r", SessionManager.get().getUsername()));
            GlStateManager.pushMatrix();
            mc.currentScreen.drawString(mc.fontRendererObj, text, 3, 3, -1);
            GlStateManager.popMatrix();
         }

      }
   }

   @SubscribeEvent
   public void initGuiEvent(Post event) {
      if (event.gui instanceof GuiSelectWorld || event.gui instanceof GuiMultiplayer) {
         event.buttonList.add(new GuiButton(69, event.gui.width - 106, 6, 100, 20, "Accounts"));
      }

      if (event.gui instanceof GuiDisconnected) {
         try {
            Field f = ReflectionHelper.findField(GuiDisconnected.class, new String[]{"message", "disconnectMessage"});
            IChatComponent message = (IChatComponent)f.get(event.gui);
            String text = message.getFormattedText().split("\n\n")[0];
            if (text.equals("§r§cYou are permanently banned from this server!") || text.equals("§r§cYour account has been blocked.")) {
               AccountManager.load();
               Iterator var18 = AccountManager.accounts.iterator();

               while(var18.hasNext()) {
                  Account account = (Account)var18.next();
                  if (mc.getSession().getUsername().equals(account.getUsername())) {
                     account.setUnban(-1L);
                  }
               }

               AccountManager.save();
               return;
            }

            if (text.matches("§r§cYou are temporarily banned for §r§f.*§r§c from this server!") || text.matches("§r§cYour account is temporarily blocked for §r§f.*§r§c from this server!")) {
               String unban = StringUtils.substringBetween(text, "§r§f", "§r§c");
               if (unban != null) {
                  long time = System.currentTimeMillis();
                  String[] var8 = unban.split(" ");
                  int var9 = var8.length;

                  for(int var10 = 0; var10 < var9; ++var10) {
                     String duration = var8[var10];
                     String type = duration.substring(duration.length() - 1);
                     long value = Long.parseLong(duration.substring(0, duration.length() - 1));
                     byte var16 = -1;
                     switch(type.hashCode()) {
                     case 100:
                        if (type.equals("d")) {
                           var16 = 0;
                        }
                        break;
                     case 104:
                        if (type.equals("h")) {
                           var16 = 1;
                        }
                        break;
                     case 109:
                        if (type.equals("m")) {
                           var16 = 2;
                        }
                        break;
                     case 115:
                        if (type.equals("s")) {
                           var16 = 3;
                        }
                     }

                     switch(var16) {
                     case 0:
                        time += value * 86400000L;
                        break;
                     case 1:
                        time += value * 3600000L;
                        break;
                     case 2:
                        time += value * 60000L;
                        break;
                     case 3:
                        time += value * 1000L;
                     }
                  }

                  AccountManager.load();
                  Iterator var20 = AccountManager.accounts.iterator();

                  while(var20.hasNext()) {
                     Account account = (Account)var20.next();
                     if (mc.getSession().getUsername().equals(account.getUsername())) {
                        account.setUnban(time);
                     }
                  }

                  AccountManager.save();
               }
            }
         } catch (Exception var17) {
         }
      }

   }

   @SubscribeEvent
   public void onClick(ActionPerformedEvent event) {
      if ((event.gui instanceof GuiSelectWorld || event.gui instanceof GuiMultiplayer) && event.button.id == 69) {
         mc.displayGuiScreen(new GuiAccountManager(event.gui));
      }

   }

   @SubscribeEvent
   public void onWorldLoad(Load event) {
      ServerData serverData = mc.getCurrentServerData();
      if (serverData != null) {
         String serverIP = serverData.serverIP;
         if (serverIP.endsWith("hypixel.net") || serverIP.endsWith("hypixel.io")) {
            AccountManager.load();
            Iterator var4 = AccountManager.accounts.iterator();

            while(var4.hasNext()) {
               Account account = (Account)var4.next();
               if (mc.getSession().getUsername().equals(account.getUsername())) {
                  account.setUnban(0L);
               }
            }

            AccountManager.save();
         }
      }

   }
}
