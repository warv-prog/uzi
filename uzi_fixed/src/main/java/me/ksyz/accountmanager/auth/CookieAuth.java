package me.ksyz.accountmanager.auth;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;
import javax.net.ssl.HttpsURLConnection;
import me.ksyz.accountmanager.AccountManager;
import me.ksyz.accountmanager.gui.GuiAccountManager;
import me.ksyz.accountmanager.gui.GuiCookieAuth;
import me.ksyz.accountmanager.utils.Notification;
import me.ksyz.accountmanager.utils.TextFormatting;
import net.minecraft.util.Session;

public class CookieAuth {
   private static final ExecutorService executor = Executors.newFixedThreadPool(4);
   private static final Gson gson = new Gson();

   public static CompletableFuture<Boolean> addAccountFromCookieFile(File cookieFile, GuiCookieAuth gui) {
      CompletableFuture<Boolean> future = new CompletableFuture();
      executor.execute(() -> {
         try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(cookieFile), StandardCharsets.UTF_8));
            Throwable var4 = null;

            try {
               gui.status = "&fReading cookie file...&r";
               Map<String, String> cookieMap = parseCookies(reader);
               if (!cookieMap.isEmpty()) {
                  gui.status = "&fBuilding cookie string...&r";
                  authenticateWithCookies(cookieMap, gui).whenComplete((result, ex) -> {
                     if (ex != null) {
                        System.err.println("[CookieAuth] Authentication failed: " + ex.getMessage());
                        ex.printStackTrace();
                        gui.status = "&cAuthentication failed: " + ex.getMessage() + "&r";
                        future.complete(false);
                     } else {
                        future.complete(result);
                     }

                  });
                  return;
               }

               gui.status = "&cNo valid Microsoft cookies found&r";
               future.complete(false);
            } catch (Throwable var16) {
               var4 = var16;
               throw var16;
            } finally {
               if (reader != null) {
                  if (var4 != null) {
                     try {
                        reader.close();
                     } catch (Throwable var15) {
                        var4.addSuppressed(var15);
                     }
                  } else {
                     reader.close();
                  }
               }

            }

         } catch (Exception var18) {
            gui.status = "&cError processing cookie file&r";
            var18.printStackTrace();
            future.complete(false);
         }
      });
      return future;
   }

   private static Map<String, String> parseCookies(BufferedReader reader) throws IOException {
      LinkedHashMap cookies = new LinkedHashMap();

      while(true) {
         String domain;
         String name;
         String value;
         do {
            String[] parts;
            do {
               String line;
               do {
                  do {
                     do {
                        if ((line = reader.readLine()) == null) {
                           return cookies;
                        }

                        line = line.trim();
                     } while(line.isEmpty());
                  } while(line.startsWith("#"));
               } while(!line.contains("\t"));

               parts = line.split("\t");
            } while(parts.length < 7);

            domain = parts[0].toLowerCase();
            name = parts[5].trim();
            value = parts.length > 6 ? parts[6].trim() : "";
         } while(!domain.contains("login.live.com") && !domain.equals(".live.com") && !domain.equals("login.live.com") && !domain.equals(".account.microsoft.com"));

         if (value.equals("Disabled") || value.isEmpty()) {
            value = "Disabled";
         }

         if (!cookies.containsKey(name)) {
            cookies.put(name, value);
         }
      }
   }

   private static String buildCookieHeader(Map<String, String> cookies, boolean useJSH) {
      List<String> cookieOrder = new ArrayList(Arrays.asList(useJSH ? "JSH" : "JSHP", "MSPAuth", "MSPBack", "MSPProf", "MSPRequ", "MSPSoftVis", "NAP", "OParams", "PPLState", "WLSSC"));
      List<String> extraCookies = new ArrayList();
      Iterator var4 = cookies.keySet().iterator();

      while(true) {
         String name;
         do {
            do {
               if (!var4.hasNext()) {
                  cookieOrder.addAll(extraCookies);
                  StringBuilder cookieHeader = new StringBuilder();
                  Iterator var8 = cookieOrder.iterator();

                  while(var8.hasNext()) {
                     String cookieName = (String)var8.next();
                     if (cookies.containsKey(cookieName)) {
                        if (cookieHeader.length() > 0) {
                           cookieHeader.append("; ");
                        }

                        cookieHeader.append(cookieName).append("=").append((String)cookies.get(cookieName));
                     }
                  }

                  return cookieHeader.toString();
               }

               name = (String)var4.next();
            } while(cookieOrder.contains(name));
         } while(!name.equals("__Host-MSAAUTH") && !name.startsWith("__Host-") && !name.equals("uaid"));

         extraCookies.add(name);
      }
   }

   private static String getAccessTokenFromCookie(Map<String, String> cookies, boolean useJSH) throws Exception {
      String cookieHeader = buildCookieHeader(cookies, useJSH);
      String oauthUrl = "https://login.live.com/oauth20_authorize.srf?redirect_uri=https://sisu.xboxlive.com/connect/oauth/XboxLive&response_type=token&client_id=000000004420578E&scope=XboxLive.Signin%20XboxLive.offline_access";
      HttpsURLConnection conn = (HttpsURLConnection)(new URL(oauthUrl)).openConnection();
      conn.setRequestMethod("GET");
      conn.setRequestProperty("Host", "login.live.com");
      conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/142.0.0.0 Safari/537.36");
      conn.setRequestProperty("Cookie", cookieHeader);
      conn.setRequestProperty("Accept-Encoding", "gzip");
      conn.setRequestProperty("Connection", "keep-alive");
      conn.setRequestProperty("Accept", "*/*");
      conn.setRequestProperty("Accept-Language", "en-US,en;q=0.9");
      conn.setInstanceFollowRedirects(false);
      conn.connect();
      int responseCode = conn.getResponseCode();
      String location = conn.getHeaderField("Location");
      conn.disconnect();
      if (responseCode == 302 && location != null && location.contains("#access_token=")) {
         String fragment = location.split("#", 2)[1];
         Map<String, String> params = new HashMap();
         String[] var9 = fragment.split("&");
         int var10 = var9.length;

         for(int var11 = 0; var11 < var10; ++var11) {
            String param = var9[var11];
            if (param.contains("=")) {
               String[] kv = param.split("=", 2);
               params.put(kv[0], kv[1]);
            }
         }

         String accessToken = (String)params.get("access_token");
         if (accessToken != null) {
            return URLDecoder.decode(accessToken, StandardCharsets.UTF_8.name());
         }
      }

      return null;
   }

   private static CompletableFuture<Boolean> authenticateWithCookies(Map<String, String> cookies, GuiCookieAuth gui) {
      return CompletableFuture.supplyAsync(() -> {
         try {
            gui.status = "&fStarting authentication process...&r";
            boolean hasJSHP = cookies.containsKey("JSHP");
            boolean hasJSH = cookies.containsKey("JSH");
            String accessToken = null;
            if (hasJSHP) {
               gui.status = "&fTrying authentication with JSHP...&r";

               try {
                  accessToken = getAccessTokenFromCookie(cookies, false);
               } catch (Exception var47) {
                  System.err.println("[CookieAuth] JSHP attempt failed: " + var47.getMessage());
               }
            }

            if (accessToken == null && hasJSH) {
               gui.status = "&fTrying authentication with JSH...&r";

               try {
                  accessToken = getAccessTokenFromCookie(cookies, true);
               } catch (Exception var46) {
                  System.err.println("[CookieAuth] JSH attempt failed: " + var46.getMessage());
               }
            }

            if (accessToken == null) {
               gui.status = "&cFailed to get access token&r";
               return false;
            } else {
               gui.status = "&fAuthenticating with Xbox Live...&r";
               JsonObject xboxPayload = new JsonObject();
               JsonObject xboxProps = new JsonObject();
               xboxProps.addProperty("AuthMethod", "RPS");
               xboxProps.addProperty("SiteName", "user.auth.xboxlive.com");
               xboxProps.addProperty("RpsTicket", "d=" + accessToken);
               xboxPayload.add("Properties", xboxProps);
               xboxPayload.addProperty("RelyingParty", "http://auth.xboxlive.com");
               xboxPayload.addProperty("TokenType", "JWT");
               HttpsURLConnection xboxConn = (HttpsURLConnection)(new URL("https://user.auth.xboxlive.com/user/authenticate")).openConnection();
               xboxConn.setRequestMethod("POST");
               xboxConn.setRequestProperty("Content-Type", "application/json");
               xboxConn.setRequestProperty("User-Agent", "Go-http-client/1.1");
               xboxConn.setRequestProperty("X-Xbl-Contract-Version", "0");
               xboxConn.setDoOutput(true);
               OutputStream os = xboxConn.getOutputStream();
               Throwable var9 = null;

               try {
                  os.write(gson.toJson(xboxPayload).getBytes(StandardCharsets.UTF_8));
               } catch (Throwable var45) {
                  var9 = var45;
                  throw var45;
               } finally {
                  if (os != null) {
                     if (var9 != null) {
                        try {
                           os.close();
                        } catch (Throwable var43) {
                           var9.addSuppressed(var43);
                        }
                     } else {
                        os.close();
                     }
                  }

               }

               if (xboxConn.getResponseCode() != 200) {
                  gui.status = "&cXbox Live authentication failed&r";
                  return false;
               } else {
                  JsonObject xboxData = (JsonObject)gson.fromJson(new InputStreamReader(xboxConn.getInputStream(), StandardCharsets.UTF_8), JsonObject.class);
                  xboxConn.disconnect();
                  String xboxToken = xboxData.get("Token").getAsString();
                  JsonObject displayClaims = xboxData.getAsJsonObject("DisplayClaims");
                  String uhs = displayClaims.getAsJsonArray("xui").get(0).getAsJsonObject().get("uhs").getAsString();
                  gui.status = "&fGetting XSTS token...&r";
                  JsonObject xstsPayload = new JsonObject();
                  JsonObject xstsProps = new JsonObject();
                  xstsProps.addProperty("SandboxId", "RETAIL");
                  xstsProps.add("UserTokens", gson.toJsonTree(Collections.singletonList(xboxToken)));
                  xstsPayload.add("Properties", xstsProps);
                  xstsPayload.addProperty("RelyingParty", "rp://api.minecraftservices.com/");
                  xstsPayload.addProperty("TokenType", "JWT");
                  HttpsURLConnection xstsConn = (HttpsURLConnection)(new URL("https://xsts.auth.xboxlive.com/xsts/authorize")).openConnection();
                  xstsConn.setRequestMethod("POST");
                  xstsConn.setRequestProperty("Content-Type", "application/json");
                  xstsConn.setRequestProperty("User-Agent", "Go-http-client/1.1");
                  xstsConn.setRequestProperty("X-Xbl-Contract-Version", "0");
                  xstsConn.setDoOutput(true);
                  OutputStream osx = xstsConn.getOutputStream();
                  Throwable var16 = null;

                  try {
                     osx.write(gson.toJson(xstsPayload).getBytes(StandardCharsets.UTF_8));
                  } catch (Throwable var44) {
                     var16 = var44;
                     throw var44;
                  } finally {
                     if (osx != null) {
                        if (var16 != null) {
                           try {
                              osx.close();
                           } catch (Throwable var42) {
                              var16.addSuppressed(var42);
                           }
                        } else {
                           osx.close();
                        }
                     }

                  }

                  if (xstsConn.getResponseCode() != 200) {
                     gui.status = "&cXSTS authentication failed&r";
                     return false;
                  } else {
                     JsonObject xstsData = (JsonObject)gson.fromJson(new InputStreamReader(xstsConn.getInputStream(), StandardCharsets.UTF_8), JsonObject.class);
                     xstsConn.disconnect();
                     String xstsToken = xstsData.get("Token").getAsString();
                     String xblToken = "XBL3.0 x=" + uhs + ";" + xstsToken;
                     gui.status = "&fAuthenticating with Minecraft...&r";
                     CookieAuth.McResponse mcRes = postMinecraftLogin(xblToken);
                     if (mcRes != null && mcRes.access_token != null) {
                        gui.status = "&fRetrieving Minecraft profile...&r";
                        CookieAuth.ProfileResponse profileRes = getMinecraftProfile(mcRes.access_token);
                        if (profileRes != null && profileRes.name != null) {
                           gui.status = "&aCreating Minecraft session...&r";
                           Session session = new Session(profileRes.name, profileRes.id, mcRes.access_token, "mojang");
                           gui.status = "&aSaving account details...&r";
                           AccountManager.accounts.add(new Account("", mcRes.access_token, profileRes.name, profileRes.id, 0L, AccountType.PREMIUM));
                           AccountManager.save();
                           SessionManager.set(session);
                           System.out.println("[AuthFlow] Successfully logged in as " + session.getUsername());
                           gui.status = "&aSuccessfully logged in as " + session.getUsername() + "&r";
                           return true;
                        } else {
                           System.err.println("[AuthFlow] Failed to get Minecraft profile");
                           gui.status = "&cFailed to get Minecraft profile&r";
                           return false;
                        }
                     } else {
                        System.err.println("[AuthFlow] Failed to get Minecraft access token");
                        gui.status = "&cFailed to get Minecraft access token&r";
                        return false;
                     }
                  }
               }
            }
         } catch (Exception var50) {
            System.err.println("[AuthFlow] Authentication failed: " + var50.getMessage());
            var50.printStackTrace();
            gui.status = "&cAuthentication failed: " + var50.getMessage() + "&r";
            return false;
         }
      });
   }

   public static CookieAuth.McResponse postMinecraftLogin(String xblToken) throws Exception {
      GuiAccountManager.notification = new Notification(TextFormatting.translate("&7Logging into Minecraft services..."), 5000L);
      String url = "https://api.minecraftservices.com/authentication/login_with_xbox";
      String payload = "{\"identityToken\":\"" + xblToken + "\",\"ensureLegacyEnabled\":true}";
      HttpsURLConnection conn = (HttpsURLConnection)(new URL(url)).openConnection();
      conn.setRequestMethod("POST");
      conn.setRequestProperty("Content-Type", "application/json");
      conn.setRequestProperty("Accept", "application/json");
      conn.setDoOutput(true);
      OutputStream os = conn.getOutputStream();
      Throwable var5 = null;

      try {
         os.write(payload.getBytes(StandardCharsets.UTF_8));
      } catch (Throwable var68) {
         var5 = var68;
         throw var68;
      } finally {
         if (os != null) {
            if (var5 != null) {
               try {
                  os.close();
               } catch (Throwable var65) {
                  var5.addSuppressed(var65);
               }
            } else {
               os.close();
            }
         }

      }

      int responseCode = conn.getResponseCode();
      if (responseCode != 200) {
         String errorResponse = (String)(new BufferedReader(new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8))).lines().collect(Collectors.joining("\n"));
         throw new IOException("HTTP error code: " + responseCode + ", Response: " + errorResponse);
      } else {
         StringBuilder response = new StringBuilder();

         try {
            InputStream is = conn.getInputStream();
            Throwable var7 = null;

            try {
               BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
               Throwable var9 = null;

               try {
                  String line;
                  try {
                     while((line = reader.readLine()) != null) {
                        response.append(line);
                     }
                  } catch (Throwable var70) {
                     var9 = var70;
                     throw var70;
                  }
               } finally {
                  if (reader != null) {
                     if (var9 != null) {
                        try {
                           reader.close();
                        } catch (Throwable var67) {
                           var9.addSuppressed(var67);
                        }
                     } else {
                        reader.close();
                     }
                  }

               }
            } catch (Throwable var72) {
               var7 = var72;
               throw var72;
            } finally {
               if (is != null) {
                  if (var7 != null) {
                     try {
                        is.close();
                     } catch (Throwable var66) {
                        var7.addSuppressed(var66);
                     }
                  } else {
                     is.close();
                  }
               }

            }
         } finally {
            conn.disconnect();
         }

         return (CookieAuth.McResponse)gson.fromJson(response.toString(), CookieAuth.McResponse.class);
      }
   }

   public static CookieAuth.ProfileResponse getMinecraftProfile(String accessToken) throws Exception {
      GuiAccountManager.notification = new Notification(TextFormatting.translate("&7Fetching Minecraft profile..."), 5000L);
      String url = "https://api.minecraftservices.com/minecraft/profile";
      HttpsURLConnection conn = (HttpsURLConnection)(new URL(url)).openConnection();
      conn.setRequestMethod("GET");
      conn.setRequestProperty("Authorization", "Bearer " + accessToken);
      conn.setRequestProperty("Accept", "application/json");
      int responseCode = conn.getResponseCode();
      if (responseCode != 200) {
         String errorResponse = (String)(new BufferedReader(new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8))).lines().collect(Collectors.joining("\n"));
         throw new IOException("HTTP error code: " + responseCode + ", Response: " + errorResponse);
      } else {
         StringBuilder response = new StringBuilder();

         try {
            InputStream is = conn.getInputStream();
            Throwable var6 = null;

            try {
               BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
               Throwable var8 = null;

               try {
                  String line;
                  try {
                     while((line = reader.readLine()) != null) {
                        response.append(line);
                     }
                  } catch (Throwable var43) {
                     var8 = var43;
                     throw var43;
                  }
               } finally {
                  if (reader != null) {
                     if (var8 != null) {
                        try {
                           reader.close();
                        } catch (Throwable var42) {
                           var8.addSuppressed(var42);
                        }
                     } else {
                        reader.close();
                     }
                  }

               }
            } catch (Throwable var45) {
               var6 = var45;
               throw var45;
            } finally {
               if (is != null) {
                  if (var6 != null) {
                     try {
                        is.close();
                     } catch (Throwable var41) {
                        var6.addSuppressed(var41);
                     }
                  } else {
                     is.close();
                  }
               }

            }
         } finally {
            conn.disconnect();
         }

         return (CookieAuth.ProfileResponse)gson.fromJson(response.toString(), CookieAuth.ProfileResponse.class);
      }
   }

   public static void shutdown() {
      executor.shutdown();
   }

   public static class ProfileResponse {
      public String name;
      public String id;
   }

   public static class McResponse {
      public String access_token;
   }
}
