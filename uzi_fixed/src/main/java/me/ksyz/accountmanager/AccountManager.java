package me.ksyz.accountmanager;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Optional;
import me.ksyz.accountmanager.auth.Account;
import me.ksyz.accountmanager.auth.AccountType;
import me.ksyz.accountmanager.auth.CookieAuth;
import me.ksyz.accountmanager.gui.GuiCookieAuth;
import me.ksyz.accountmanager.utils.SSLUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;

public class AccountManager {
   private static final Minecraft mc = Minecraft.getMinecraft();
   private static final File file;
   private static final Gson gson;
   public static final ArrayList<Account> accounts;

   static {
      file = new File(mc.mcDataDir, "accounts.json");
      gson = (new GsonBuilder()).setPrettyPrinting().create();
      accounts = new ArrayList();
   }

   public static void init() {
      SSLUtil.getSSLContext();
      if (!file.exists()) {
         try {
            if ((file.getParentFile().exists() || file.getParentFile().mkdirs()) && file.createNewFile()) {
               System.out.print("Successfully created accounts.json!");
            }
         } catch (IOException var2) {
            System.err.print("Couldn't create accounts.json!");
         }
      }
   }

   public static void load() {
      accounts.clear();
      try {
         JsonElement json = (new JsonParser()).parse(new BufferedReader(new FileReader(file)));
         if (json instanceof JsonArray) {
            JsonArray jsonArray = json.getAsJsonArray();
            Iterator var2 = jsonArray.iterator();
            while (var2.hasNext()) {
               JsonElement jsonElement = (JsonElement)var2.next();
               JsonObject jsonObject = jsonElement.getAsJsonObject();
               accounts.add(Account.fromJson(jsonObject));
            }
         }
      } catch (FileNotFoundException var5) {
         System.err.print("Couldn't find accounts.json!");
      } catch (JsonSyntaxException var6) {
         System.err.println("Error parsing accounts.json: " + var6.getMessage());
      }
   }

   public static void save() {
      try {
         JsonArray jsonArray = new JsonArray();
         Iterator var1 = accounts.iterator();
         while (var1.hasNext()) {
            Account account = (Account)var1.next();
            jsonArray.add(account.toJson());
         }
         PrintWriter printWriter = new PrintWriter(new FileWriter(file));
         printWriter.println(gson.toJson(jsonArray));
         printWriter.close();
      } catch (IOException var3) {
         System.err.print("Couldn't save accounts.json!");
      }
   }

   public static void addCrackedAccount(String username) {
      Optional<Account> existingAccount = accounts.stream().filter((acc) -> {
         return acc.getUsername().equalsIgnoreCase(username) && acc.getType() == AccountType.CRACKED;
      }).findFirst();
      if (existingAccount.isPresent()) {
         System.out.println("Cracked account " + username + " already exists. Skipping add.");
      } else {
         accounts.add(new Account("", "accessToken", username, "", 0L, AccountType.CRACKED));
         save();
         System.out.println("Cracked account " + username + " added successfully!");
      }
   }

   public static void addAccountFromCookieFile(File cookieFile, GuiScreen previousScreen) {
      GuiCookieAuth gui = new GuiCookieAuth(previousScreen);
      CookieAuth.addAccountFromCookieFile(cookieFile, gui);
   }
}
