package me.ksyz.accountmanager.gui;

import java.io.IOException;
import java.util.Collections;
import java.util.NoSuchElementException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import me.ksyz.accountmanager.AccountManager;
import me.ksyz.accountmanager.auth.Account;
import me.ksyz.accountmanager.auth.AccountType;
import me.ksyz.accountmanager.auth.CrackedAuth;
import me.ksyz.accountmanager.auth.MicrosoftAuth;
import me.ksyz.accountmanager.auth.SessionManager;
import me.ksyz.accountmanager.utils.Notification;
import me.ksyz.accountmanager.utils.TextFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import org.apache.commons.lang3.StringUtils;
import org.lwjgl.input.Keyboard;

public class GuiAccountManager extends GuiScreen {
   protected final GuiScreen previousScreen;
   private GuiButton loginButton = null;
   private GuiButton deleteButton = null;
   private GuiButton cancelButton = null;
   private GuiAccountManager.GuiAccountList guiAccountList = null;
   public static Notification notification = null;
   private int selectedAccount = -1;
   private ExecutorService executor = null;
   private CompletableFuture<Void> task = null;

   public GuiAccountManager(GuiScreen previousScreen) {
      this.previousScreen = previousScreen;
   }

   public GuiAccountManager(GuiScreen previousScreen, Notification notification) {
      this.previousScreen = previousScreen;
      GuiAccountManager.notification = notification;
   }

   public void initGui() {
      AccountManager.load();
      Keyboard.enableRepeatEvents(true);
      this.buttonList.clear();
      this.buttonList.add(this.loginButton = new GuiButton(0, this.width / 2 - 150 - 4, this.height - 52, 150, 20, "Login"));
      this.buttonList.add(new GuiButton(1, this.width / 2 + 4, this.height - 52, 150, 20, "Add"));
      this.buttonList.add(this.deleteButton = new GuiButton(2, this.width / 2 - 150 - 4, this.height - 28, 150, 20, "Delete"));
      this.buttonList.add(this.cancelButton = new GuiButton(3, this.width / 2 + 4, this.height - 28, 150, 20, "Cancel"));
      this.guiAccountList = new GuiAccountManager.GuiAccountList(this.mc);
      this.updateScreen();
   }

   public void onGuiClosed() {
      Keyboard.enableRepeatEvents(false);
      if (this.task != null && !this.task.isDone()) {
         this.task.cancel(true);
         this.executor.shutdownNow();
      }

   }

   public void updateScreen() {
      if (this.loginButton != null && this.deleteButton != null) {
         this.loginButton.enabled = this.deleteButton.enabled = this.selectedAccount >= 0;
         if (this.task != null && !this.task.isDone()) {
            this.loginButton.enabled = false;
         }
      }

   }

   public void drawScreen(int mouseX, int mouseY, float renderPartialTicks) {
      if (this.guiAccountList != null) {
         this.guiAccountList.drawScreen(mouseX, mouseY, renderPartialTicks);
      }

      super.drawScreen(mouseX, mouseY, renderPartialTicks);
      this.drawCenteredString(this.fontRendererObj, TextFormatting.translate(String.format("&rLumiere Account Manager &8(&7%s&8)&r", AccountManager.accounts.size())), this.width / 2, 20, -1);
      String text = TextFormatting.translate(String.format("&7Username: &3%s&r", SessionManager.get().getUsername()));
      this.mc.currentScreen.drawString(this.mc.fontRendererObj, text, 3, 3, -1);
      if (notification != null && !notification.isExpired()) {
         String notificationText = notification.getMessage();
         drawRect(this.mc.currentScreen.width / 2 - this.mc.fontRendererObj.getStringWidth(notificationText) / 2 - 3, 4, this.mc.currentScreen.width / 2 + this.mc.fontRendererObj.getStringWidth(notificationText) / 2 + 3, 7 + this.mc.fontRendererObj.FONT_HEIGHT + 2, 1677721600);
         this.mc.currentScreen.drawCenteredString(this.mc.fontRendererObj, notification.getMessage(), this.mc.currentScreen.width / 2, 7, -1);
      }

   }

   public void handleMouseInput() throws IOException {
      super.handleMouseInput();
      if (this.guiAccountList != null) {
         this.guiAccountList.handleMouseInput();
      }
   }

   protected void keyTyped(char typedChar, int keyCode) {
      switch(keyCode) {
      case 1:
         this.actionPerformed(this.cancelButton);
         break;
      case 28:
         this.actionPerformed(this.loginButton);
         break;
      case 200:
         if (this.selectedAccount > 0) {
            --this.selectedAccount;
            if (isCtrlKeyDown()) {
               Collections.swap(AccountManager.accounts, this.selectedAccount, this.selectedAccount + 1);
               AccountManager.save();
            }
         }
         break;
      case 208:
         if (this.selectedAccount < AccountManager.accounts.size() - 1) {
            ++this.selectedAccount;
            if (isCtrlKeyDown()) {
               Collections.swap(AccountManager.accounts, this.selectedAccount, this.selectedAccount - 1);
               AccountManager.save();
            }
         }
         break;
      case 211:
         this.actionPerformed(this.deleteButton);
      }

      if (isCtrlKeyDown() && this.selectedAccount >= 0) {
         setClipboardString(((Account)AccountManager.accounts.get(this.selectedAccount)).getUsername());
      }

   }

   protected void actionPerformed(GuiButton button) {
      if (button != null) {
         if (button.enabled) {
            switch(button.id) {
            case 0:
               if (this.task == null || this.task.isDone()) {
                  if (this.executor == null) {
                     this.executor = Executors.newSingleThreadExecutor();
                  }

                  Account account = (Account)AccountManager.accounts.get(this.selectedAccount);
                  String username = StringUtils.isBlank(account.getUsername()) ? "???" : account.getUsername();
                  if (account.getType() == AccountType.CRACKED) {
                     boolean loginSuccess = CrackedAuth.login(account.getUsername());
                     if (loginSuccess) {
                        notification = new Notification(TextFormatting.translate(String.format("&aSuccessful login! (%s)&r", account.getUsername())), 5000L);
                     } else {
                        notification = new Notification(TextFormatting.translate(String.format("&cFailed to log in! (%s)&r", account.getUsername())), 5000L);
                     }

                     return;
                  }

                  notification = new Notification(TextFormatting.translate(String.format("&7Fetching your Minecraft profile... (%s)&r", username)), -1L);
                  this.task = MicrosoftAuth.login(account.getAccessToken(), this.executor).handle((session, error) -> {
                     if (session != null) {
                        account.setUsername(session.getUsername());
                        AccountManager.save();
                        SessionManager.set(session);
                        notification = new Notification(TextFormatting.translate(String.format("&aSuccessful login! (%s)&r", account.getUsername())), 5000L);
                        return true;
                     } else {
                        return false;
                     }
                  }).thenComposeAsync((completed) -> {
                     if (completed) {
                        throw new NoSuchElementException();
                     } else {
                        notification = new Notification(TextFormatting.translate(String.format("&7Refreshing Microsoft access tokens... (%s)&r", username)), -1L);
                        return MicrosoftAuth.refreshMSAccessTokens(account.getRefreshToken(), this.executor);
                     }
                  }).thenComposeAsync((msAccessTokens) -> {
                     notification = new Notification(TextFormatting.translate(String.format("&7Acquiring Xbox access token... (%s)&r", username)), -1L);
                     return MicrosoftAuth.acquireXboxAccessToken((String)msAccessTokens.get("access_token"), this.executor);
                  }).thenComposeAsync((xboxAccessToken) -> {
                     notification = new Notification(TextFormatting.translate(String.format("&7Acquiring Xbox XSTS token... (%s)&r", username)), -1L);
                     return MicrosoftAuth.acquireXboxXstsToken(xboxAccessToken, this.executor);
                  }).thenComposeAsync((xboxXstsData) -> {
                     notification = new Notification(TextFormatting.translate(String.format("&7Acquiring Minecraft access token... (%s)&r", username)), -1L);
                     return MicrosoftAuth.acquireMCAccessToken((String)xboxXstsData.get("Token"), (String)xboxXstsData.get("uhs"), this.executor);
                  }).thenComposeAsync((mcToken) -> {
                     notification = new Notification(TextFormatting.translate(String.format("&7Fetching your Minecraft profile... (%s)&r", username)), -1L);
                     return MicrosoftAuth.login(mcToken, this.executor);
                  }).thenAccept((session) -> {
                     account.setUsername(session.getUsername());
                     AccountManager.save();
                     SessionManager.set(session);
                     notification = new Notification(TextFormatting.translate(String.format("&aSuccessful login! (%s)&r", account.getUsername())), 5000L);
                  }).exceptionally((error) -> {
                     if (!(error.getCause() instanceof NoSuchElementException)) {
                        notification = new Notification(TextFormatting.translate(String.format("&c%s (%s)&r", error.getMessage(), username)), 5000L);
                     }

                     return null;
                  });
               }
               break;
            case 1:
               this.mc.displayGuiScreen(new GuiAddAccount(this.previousScreen));
               break;
            case 2:
               if (this.selectedAccount > -1 && this.selectedAccount < AccountManager.accounts.size()) {
                  AccountManager.accounts.remove(this.selectedAccount);
                  AccountManager.save();
                  this.selectedAccount = -1;
                  this.updateScreen();
               }
               break;
            case 3:
               this.mc.displayGuiScreen(new GuiMultiplayer(this.previousScreen));
               break;
            default:
               this.guiAccountList.actionPerformed(button);
            }
         }

      }
   }

   class GuiAccountList extends GuiSlot {
      public GuiAccountList(Minecraft mc) {
         super(mc, GuiAccountManager.this.width, GuiAccountManager.this.height, 32, GuiAccountManager.this.height - 64, 16);
      }

      protected int getSize() {
         return AccountManager.accounts.size();
      }

      protected boolean isSelected(int slotIndex) {
         return slotIndex == GuiAccountManager.this.selectedAccount;
      }

      public int getListWidth() {
         return (this.width + this.getSlotWidth()) / 2 + 2;
      }

      protected void drawBackground() {
      }

      public int getSlotWidth() {
         return 308;
      }

      protected int getContentHeight() {
         return AccountManager.accounts.size() * 16;
      }

      protected void elementClicked(int slotIndex, boolean isDoubleClick, int mouseX, int mouseY) {
         GuiAccountManager.this.selectedAccount = slotIndex;
         GuiAccountManager.this.updateScreen();
         // Single click OR double click both log in immediately
         GuiAccountManager.this.actionPerformed(GuiAccountManager.this.loginButton);
      }

      protected void scrollUp() {
         GuiAccountManager.this.drawDefaultBackground();
      }

      protected void drawSlot(int entryID, int x, int int_4, int k, int mouseXIn, int mouseYIn) {
         FontRenderer fr = GuiAccountManager.this.fontRendererObj;
         Account account = (Account)AccountManager.accounts.get(entryID);
         String username = account.getUsername();
         if (StringUtils.isBlank(username)) {
            username = "&7&l?";
         }

         if (SessionManager.get() != null) {
            if (account.getType() == AccountType.CRACKED && username.equals(SessionManager.get().getUsername())) {
               username = String.format("&a&l%s", username);
            } else if (account.getType() == AccountType.PREMIUM && account.getUsername().equals(SessionManager.get().getUsername())) {
               username = String.format("&a&l%s", username);
            }
         }

         String accountTypeSuffix = account.getType() == AccountType.CRACKED ? " &7(Cracked)" : " &7(Premium)";
         String translatedUsername = TextFormatting.translate(String.format("&r%s", username));
         String translatedSuffix = TextFormatting.translate(accountTypeSuffix);
         GuiAccountManager.this.drawString(fr, translatedUsername, x + 2, int_4 + 2, -1);
         GuiAccountManager.this.drawString(fr, translatedSuffix, x + 2 + fr.getStringWidth(translatedUsername), int_4 + 2, -1);
         long currentTime = System.currentTimeMillis();
         long unbanTime = account.getUnban();
         String unban;
         if (unbanTime < 0L) {
            unban = "&4&l⚠";
         } else if (unbanTime <= currentTime) {
            unban = "&2&l✔";
         } else {
            long diff = unbanTime - currentTime;
            long s = diff / 1000L % 60L;
            long m = diff / 60000L % 60L;
            long h = diff / 3600000L % 24L;
            long d = diff / 86400000L;
            unban = String.format("%s%s%s%s", d > 0L ? String.format("%dd", d) : "", h > 0L ? String.format(" %dh", h) : "", m > 0L ? String.format(" %dm", m) : "", s > 0L ? String.format(" %ds", s) : "");
            unban = unban.trim();
            unban = String.format("%s &c&l⚠", unban);
         }

         unban = TextFormatting.translate(String.format("&r%s&r", unban));
         GuiAccountManager.this.drawString(fr, unban, x + this.getSlotWidth() - 5 - fr.getStringWidth(unban), int_4 + 2, -1);
      }
   }
}
