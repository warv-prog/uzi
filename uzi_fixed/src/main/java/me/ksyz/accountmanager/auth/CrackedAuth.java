package me.ksyz.accountmanager.auth;

import java.util.UUID;
import me.ksyz.accountmanager.AccountManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Session;

public class CrackedAuth {
   public static boolean login(String username) {
      if (username != null && !username.trim().isEmpty()) {
         AccountManager.addCrackedAccount(username);
         String uuid = getUUID(username);
         Session session = new Session(username, uuid, "accessToken", "legacy");
         setMinecraftSession(session);
         SessionManager.set(session);
         System.out.println("successfully logged in as: " + username);
         return true;
      } else {
         System.err.println("username cannot be null or empty!");
         return false;
      }
   }

   private static String getUUID(String name) {
      String offlinePlayerString = "offlinePlayer:" + name;
      return UUID.nameUUIDFromBytes(offlinePlayerString.getBytes()).toString().replace("-", "");
   }

   private static void setMinecraftSession(Session session) {
      try {
         Minecraft mc = Minecraft.getMinecraft();
         // Find the Session field by type — works on obfuscated and non-obfuscated builds
         for (java.lang.reflect.Field field : Minecraft.class.getDeclaredFields()) {
            if (field.getType() == Session.class) {
               field.setAccessible(true);
               field.set(mc, session);
               return;
            }
         }
         System.err.println("failed to set Minecraft session: Session field not found");
      } catch (Exception var3) {
         System.err.println("failed to set Minecraft session: " + var3.getMessage());
         var3.printStackTrace();
      }
   }
}
