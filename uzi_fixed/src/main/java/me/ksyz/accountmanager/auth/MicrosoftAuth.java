package me.ksyz.accountmanager.auth;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.sun.net.httpserver.HttpServer;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import javax.net.ssl.SSLSocketFactory;
import me.ksyz.accountmanager.utils.SSLUtil;
import net.minecraft.util.Session;
import net.minecraft.util.Session.Type;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.http.HttpResponse;
import org.apache.http.NameValuePair;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.client.utils.URLEncodedUtils;
import org.apache.http.conn.ssl.BrowserCompatHostnameVerifier;
import org.apache.http.conn.ssl.SSLConnectionSocketFactory;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.util.EntityUtils;

public final class MicrosoftAuth {
   public static final RequestConfig REQUEST_CONFIG = RequestConfig.custom().setConnectionRequestTimeout(30000).setConnectTimeout(30000).setSocketTimeout(30000).build();
   public static final String CLIENT_ID = "42a60a84-599d-44b2-a7c6-b00cdef1d6a2";
   public static final int PORT = 25575;

   public static URI getMSAuthLink(String state) {
      try {
         URIBuilder uriBuilder = (new URIBuilder("https://login.live.com/oauth20_authorize.srf")).addParameter("client_id", "42a60a84-599d-44b2-a7c6-b00cdef1d6a2").addParameter("response_type", "code").addParameter("redirect_uri", String.format("http://localhost:%d/callback", 25575)).addParameter("scope", "XboxLive.signin XboxLive.offline_access").addParameter("state", state).addParameter("prompt", "select_account");
         return uriBuilder.build();
      } catch (Exception var2) {
         return null;
      }
   }

   public static CompletableFuture<String> acquireMSAuthCode(String state, Executor executor) {
      return CompletableFuture.supplyAsync(() -> {
         try {
            HttpServer server = HttpServer.create(new InetSocketAddress(25575), 0);
            CountDownLatch latch = new CountDownLatch(1);
            AtomicReference<String> authCode = new AtomicReference((Object)null);
            AtomicReference<String> errorMsg = new AtomicReference((Object)null);
            server.createContext("/callback", (exchange) -> {
               Map<String, String> query = (Map)URLEncodedUtils.parse(exchange.getRequestURI().toString().replaceAll("/callback\\?", ""), StandardCharsets.UTF_8).stream().collect(Collectors.toMap(NameValuePair::getName, NameValuePair::getValue));
               if (!state.equals(query.get("state"))) {
                  errorMsg.set(String.format("State mismatch! Expected '%s' but got '%s'.", state, query.get("state")));
               } else if (query.containsKey("code")) {
                  authCode.set(query.get("code"));
               } else if (query.containsKey("error")) {
                  errorMsg.set(String.format("%s: %s", query.get("error"), query.get("error_description")));
               }

               InputStream stream = MicrosoftAuth.class.getResourceAsStream("/callback.html");
               byte[] response = stream != null ? IOUtils.toByteArray(stream) : new byte[0];
               exchange.getResponseHeaders().add("Content-Type", "text/html");
               exchange.sendResponseHeaders(200, (long)response.length);
               exchange.getResponseBody().write(response);
               exchange.getResponseBody().close();
               latch.countDown();
            });

            String var5;
            try {
               server.start();
               latch.await();
               var5 = (String)Optional.ofNullable(authCode.get()).filter((code) -> {
                  return !StringUtils.isBlank(code);
               }).orElseThrow(() -> {
                  return new Exception((String)Optional.ofNullable(errorMsg.get()).orElse("There was no auth code or error description present."));
               });
            } finally {
               server.stop(2);
            }

            return var5;
         } catch (InterruptedException var11) {
            throw new CancellationException("Microsoft auth code acquisition was cancelled!");
         } catch (Exception var12) {
            throw new CompletionException("Unable to acquire Microsoft auth code!", var12);
         }
      }, executor);
   }

   private static CloseableHttpClient createTrustedHttpClient() {
      try {
         SSLSocketFactory socketFactory = SSLUtil.getSSLContext().getSocketFactory();
         SSLConnectionSocketFactory sslsf = new SSLConnectionSocketFactory(socketFactory, new String[]{"TLSv1.2"}, (String[])null, new BrowserCompatHostnameVerifier());
         return HttpClientBuilder.create().setSSLSocketFactory(sslsf).build();
      } catch (Exception var2) {
         var2.printStackTrace();
         return HttpClients.createDefault();
      }
   }

   public static CompletableFuture<Map<String, String>> acquireMSAccessTokens(String authCode, Executor executor) {
      return CompletableFuture.supplyAsync(() -> {
         try {
            CloseableHttpClient client = createTrustedHttpClient();
            Throwable var2 = null;

            Map<String, String> var9;
            try {
               HttpPost request = new HttpPost(URI.create("https://login.live.com/oauth20_token.srf"));
               request.setConfig(REQUEST_CONFIG);
               request.setHeader("Content-Type", "application/x-www-form-urlencoded");
               request.setEntity(new UrlEncodedFormEntity(Arrays.asList(new BasicNameValuePair("client_id", "42a60a84-599d-44b2-a7c6-b00cdef1d6a2"), new BasicNameValuePair("grant_type", "authorization_code"), new BasicNameValuePair("code", authCode), new BasicNameValuePair("redirect_uri", String.format("http://localhost:%d/callback", 25575))), "UTF-8"));
               HttpResponse res = client.execute(request);
               JsonObject json = (new JsonParser()).parse(EntityUtils.toString(res.getEntity())).getAsJsonObject();
               String accessToken = (String)Optional.ofNullable(json.get("access_token")).map(JsonElement::getAsString).filter((token) -> {
                  return !StringUtils.isBlank(token);
               }).orElseThrow(() -> {
                  return new Exception(json.has("error") ? String.format("%s: %s", json.get("error").getAsString(), json.get("error_description").getAsString()) : "There was no Microsoft access token or error description present.");
               });
               String refreshToken = (String)Optional.ofNullable(json.get("refresh_token")).map(JsonElement::getAsString).filter((token) -> {
                  return !StringUtils.isBlank(token);
               }).orElseThrow(() -> {
                  return new Exception(json.has("error") ? String.format("%s: %s", json.get("error").getAsString(), json.get("error_description").getAsString()) : "There was no Microsoft refresh token or error description present.");
               });
               Map<String, String> result = new HashMap();
               result.put("access_token", accessToken);
               result.put("refresh_token", refreshToken);
               var9 = result;
            } catch (Throwable var20) {
               var2 = var20;
               throw var20;
            } finally {
               if (client != null) {
                  if (var2 != null) {
                     try {
                        client.close();
                     } catch (Throwable var19) {
                        var2.addSuppressed(var19);
                     }
                  } else {
                     client.close();
                  }
               }

            }

            return var9;
         } catch (InterruptedException var22) {
            throw new CancellationException("Microsoft access tokens acquisition was cancelled!");
         } catch (Exception var23) {
            throw new CompletionException("Unable to acquire Microsoft access tokens!", var23);
         }
      }, executor);
   }

   public static CompletableFuture<Map<String, String>> refreshMSAccessTokens(String msToken, Executor executor) {
      return CompletableFuture.supplyAsync(() -> {
         try {
            CloseableHttpClient client = createTrustedHttpClient();
            Throwable var2 = null;

            Map<String, String> var9;
            try {
               HttpPost request = new HttpPost(URI.create("https://login.live.com/oauth20_token.srf"));
               request.setConfig(REQUEST_CONFIG);
               request.setHeader("Content-Type", "application/x-www-form-urlencoded");
               request.setEntity(new UrlEncodedFormEntity(Arrays.asList(new BasicNameValuePair("client_id", "42a60a84-599d-44b2-a7c6-b00cdef1d6a2"), new BasicNameValuePair("grant_type", "refresh_token"), new BasicNameValuePair("refresh_token", msToken), new BasicNameValuePair("redirect_uri", String.format("http://localhost:%d/callback", 25575))), "UTF-8"));
               HttpResponse res = client.execute(request);
               JsonObject json = (new JsonParser()).parse(EntityUtils.toString(res.getEntity())).getAsJsonObject();
               String accessToken = (String)Optional.ofNullable(json.get("access_token")).map(JsonElement::getAsString).filter((token) -> {
                  return !StringUtils.isBlank(token);
               }).orElseThrow(() -> {
                  return new Exception(json.has("error") ? String.format("%s: %s", json.get("error").getAsString(), json.get("error_description").getAsString()) : "There was no Microsoft access token or error description present.");
               });
               String refreshToken = (String)Optional.ofNullable(json.get("refresh_token")).map(JsonElement::getAsString).filter((token) -> {
                  return !StringUtils.isBlank(token);
               }).orElseThrow(() -> {
                  return new Exception(json.has("error") ? String.format("%s: %s", json.get("error").getAsString(), json.get("error_description").getAsString()) : "There was no Microsoft refresh token or error description present.");
               });
               Map<String, String> result = new HashMap();
               result.put("access_token", accessToken);
               result.put("refresh_token", refreshToken);
               var9 = result;
            } catch (Throwable var20) {
               var2 = var20;
               throw var20;
            } finally {
               if (client != null) {
                  if (var2 != null) {
                     try {
                        client.close();
                     } catch (Throwable var19) {
                        var2.addSuppressed(var19);
                     }
                  } else {
                     client.close();
                  }
               }

            }

            return var9;
         } catch (InterruptedException var22) {
            throw new CancellationException("Microsoft access tokens acquisition was cancelled!");
         } catch (Exception var23) {
            throw new CompletionException("Unable to acquire Microsoft access tokens!", var23);
         }
      }, executor);
   }

   public static CompletableFuture<String> acquireXboxAccessToken(String accessToken, Executor executor) {
      return CompletableFuture.supplyAsync(() -> {
         try {
            CloseableHttpClient client = createTrustedHttpClient();
            Throwable var2 = null;

            String var8;
            try {
               HttpPost request = new HttpPost(URI.create("https://user.auth.xboxlive.com/user/authenticate"));
               JsonObject entity = new JsonObject();
               JsonObject properties = new JsonObject();
               properties.addProperty("AuthMethod", "RPS");
               properties.addProperty("SiteName", "user.auth.xboxlive.com");
               properties.addProperty("RpsTicket", String.format("d=%s", accessToken));
               entity.add("Properties", properties);
               entity.addProperty("RelyingParty", "http://auth.xboxlive.com");
               entity.addProperty("TokenType", "JWT");
               request.setConfig(REQUEST_CONFIG);
               request.setHeader("Content-Type", "application/json");
               request.setEntity(new StringEntity(entity.toString()));
               HttpResponse res = client.execute(request);
               JsonObject json = res.getStatusLine().getStatusCode() == 200 ? (new JsonParser()).parse(EntityUtils.toString(res.getEntity())).getAsJsonObject() : new JsonObject();
               var8 = (String)Optional.ofNullable(json.get("Token")).map(JsonElement::getAsString).filter((token) -> {
                  return !StringUtils.isBlank(token);
               }).orElseThrow(() -> {
                  return new Exception(json.has("XErr") ? String.format("%s: %s", json.get("XErr").getAsString(), json.get("Message").getAsString()) : "There was no access token or error description present.");
               });
            } catch (Throwable var19) {
               var2 = var19;
               throw var19;
            } finally {
               if (client != null) {
                  if (var2 != null) {
                     try {
                        client.close();
                     } catch (Throwable var18) {
                        var2.addSuppressed(var18);
                     }
                  } else {
                     client.close();
                  }
               }

            }

            return var8;
         } catch (InterruptedException var21) {
            throw new CancellationException("Xbox Live access token acquisition was cancelled!");
         } catch (Exception var22) {
            throw new CompletionException("Unable to acquire Xbox Live access token!", var22);
         }
      }, executor);
   }

   public static CompletableFuture<Map<String, String>> acquireXboxXstsToken(String accessToken, Executor executor) {
      return CompletableFuture.supplyAsync(() -> {
         try {
            CloseableHttpClient client = createTrustedHttpClient();
            Throwable var2 = null;

            Map var9;
            try {
               HttpPost request = new HttpPost("https://xsts.auth.xboxlive.com/xsts/authorize");
               JsonObject entity = new JsonObject();
               JsonObject properties = new JsonObject();
               JsonArray userTokens = new JsonArray();
               userTokens.add(new JsonPrimitive(accessToken));
               properties.addProperty("SandboxId", "RETAIL");
               properties.add("UserTokens", userTokens);
               entity.add("Properties", properties);
               entity.addProperty("RelyingParty", "rp://api.minecraftservices.com/");
               entity.addProperty("TokenType", "JWT");
               request.setConfig(REQUEST_CONFIG);
               request.setHeader("Content-Type", "application/json");
               request.setEntity(new StringEntity(entity.toString()));
               HttpResponse res = client.execute(request);
               JsonObject json = res.getStatusLine().getStatusCode() == 200 ? (new JsonParser()).parse(EntityUtils.toString(res.getEntity())).getAsJsonObject() : new JsonObject();
               var9 = (Map)Optional.ofNullable(json.get("Token")).map(JsonElement::getAsString).filter((token) -> {
                  return !StringUtils.isBlank(token);
               }).map((token) -> {
                  String uhs = json.get("DisplayClaims").getAsJsonObject().get("xui").getAsJsonArray().get(0).getAsJsonObject().get("uhs").getAsString();
                  Map<String, String> result = new HashMap();
                  result.put("Token", token);
                  result.put("uhs", uhs);
                  return result;
               }).orElseThrow(() -> {
                  return new Exception(json.has("XErr") ? String.format("%s: %s", json.get("XErr").getAsString(), json.get("Message").getAsString()) : "There was no access token or error description present.");
               });
            } catch (Throwable var20) {
               var2 = var20;
               throw var20;
            } finally {
               if (client != null) {
                  if (var2 != null) {
                     try {
                        client.close();
                     } catch (Throwable var19) {
                        var2.addSuppressed(var19);
                     }
                  } else {
                     client.close();
                  }
               }

            }

            return var9;
         } catch (InterruptedException var22) {
            throw new CancellationException("Xbox Live XSTS token acquisition was cancelled!");
         } catch (Exception var23) {
            throw new CompletionException("Unable to acquire Xbox Live XSTS token!", var23);
         }
      }, executor);
   }

   public static CompletableFuture<String> acquireMCAccessToken(String xstsToken, String userHash, Executor executor) {
      return CompletableFuture.supplyAsync(() -> {
         try {
            CloseableHttpClient client = createTrustedHttpClient();
            Throwable var3 = null;

            String var7;
            try {
               HttpPost request = new HttpPost(URI.create("https://api.minecraftservices.com/authentication/login_with_xbox"));
               request.setConfig(REQUEST_CONFIG);
               request.setHeader("Content-Type", "application/json");
               request.setEntity(new StringEntity(String.format("{\"identityToken\": \"XBL3.0 x=%s;%s\"}", userHash, xstsToken)));
               HttpResponse res = client.execute(request);
               JsonObject json = (new JsonParser()).parse(EntityUtils.toString(res.getEntity())).getAsJsonObject();
               var7 = (String)Optional.ofNullable(json.get("access_token")).map(JsonElement::getAsString).filter((token) -> {
                  return !StringUtils.isBlank(token);
               }).orElseThrow(() -> {
                  return new Exception(json.has("error") ? String.format("%s: %s", json.get("error").getAsString(), json.get("errorMessage").getAsString()) : "There was no access token or error description present.");
               });
            } catch (Throwable var18) {
               var3 = var18;
               throw var18;
            } finally {
               if (client != null) {
                  if (var3 != null) {
                     try {
                        client.close();
                     } catch (Throwable var17) {
                        var3.addSuppressed(var17);
                     }
                  } else {
                     client.close();
                  }
               }

            }

            return var7;
         } catch (InterruptedException var20) {
            throw new CancellationException("Minecraft access token acquisition was cancelled!");
         } catch (Exception var21) {
            throw new CompletionException("Unable to acquire Minecraft access token!", var21);
         }
      }, executor);
   }

   public static CompletableFuture<Session> login(String mcToken, Executor executor) {
      return CompletableFuture.supplyAsync(() -> {
         try {
            CloseableHttpClient client = createTrustedHttpClient();
            Throwable var2 = null;

            Session var6;
            try {
               HttpGet request = new HttpGet(URI.create("https://api.minecraftservices.com/minecraft/profile"));
               request.setConfig(REQUEST_CONFIG);
               request.setHeader("Authorization", "Bearer " + mcToken);
               HttpResponse res = client.execute(request);
               JsonObject json = (new JsonParser()).parse(EntityUtils.toString(res.getEntity())).getAsJsonObject();
               if (json.has("error")) {
                  throw new Exception(String.format("%s: %s", json.get("error").getAsString(), json.get("errorMessage").getAsString()));
               }

               var6 = (Session)Optional.ofNullable(json.get("id")).map(JsonElement::getAsString).filter((uuid) -> {
                  return !StringUtils.isBlank(uuid);
               }).map((uuid) -> {
                  return new Session(json.get("name").getAsString(), uuid, mcToken, Type.MOJANG.toString());
               }).orElseThrow(() -> {
                  return new Exception("Minecraft profile ID (UUID) was missing from the response.");
               });
            } catch (Throwable var17) {
               var2 = var17;
               throw var17;
            } finally {
               if (client != null) {
                  if (var2 != null) {
                     try {
                        client.close();
                     } catch (Throwable var16) {
                        var2.addSuppressed(var16);
                     }
                  } else {
                     client.close();
                  }
               }

            }

            return var6;
         } catch (InterruptedException var19) {
            throw new CancellationException("Minecraft profile fetching was cancelled!");
         } catch (Exception var20) {
            throw new CompletionException("Unable to fetch Minecraft profile!", var20);
         }
      }, executor);
   }

   public static CompletableFuture<Session> login(String accessToken, String username, String uuid, Executor executor) {
      return CompletableFuture.supplyAsync(() -> {
         if (!StringUtils.isBlank(accessToken) && !StringUtils.isBlank(username) && !StringUtils.isBlank(uuid)) {
            return new Session(username, uuid, accessToken, Type.MOJANG.toString());
         } else {
            throw new IllegalArgumentException("Access Token, Username, and UUID cannot be empty for direct login.");
         }
      }, executor);
   }
}
