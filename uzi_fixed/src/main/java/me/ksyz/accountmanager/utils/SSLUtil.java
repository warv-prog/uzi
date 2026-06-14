package me.ksyz.accountmanager.utils;

import javax.net.ssl.SSLContext;

public class SSLUtil {
   private static SSLContext ctx;

   public static SSLContext getSSLContext() {
      return ctx;
   }

   static {
      try {
         ctx = SSLContext.getDefault();
      } catch (Exception var1) {
         throw new RuntimeException("Failed to initialize SSLContext", var1);
      }
   }
}
