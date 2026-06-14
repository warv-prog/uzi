package me.ksyz.accountmanager.auth;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Session;

public class SessionManager {
   private static final Minecraft mc = Minecraft.getMinecraft();
   private static Field field = null;

   private static Field getField() {
      if (field == null) {
         try {
            Field[] var0 = Minecraft.class.getDeclaredFields();
            int var1 = var0.length;

            for(int var2 = 0; var2 < var1; ++var2) {
               Field f = var0[var2];
               if (f.getType().isAssignableFrom(Session.class)) {
                  field = f;
                  field.setAccessible(true);
                  break;
               }
            }
         } catch (Exception var4) {
            field = null;
         }
      }

      return field;
   }

   public static Session get() {
      return mc.getSession();
   }

   public static void set(Session session) {
      try {
         getField().set(mc, session);
      } catch (Exception var2) {
      }

   }
}
