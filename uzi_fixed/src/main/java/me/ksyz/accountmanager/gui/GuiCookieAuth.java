package me.ksyz.accountmanager.gui;

import java.awt.FileDialog;
import java.awt.Frame;
import java.io.File;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import me.ksyz.accountmanager.auth.CookieAuth;
import me.ksyz.accountmanager.utils.TextFormatting;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

public class GuiCookieAuth extends GuiScreen {
   private final GuiScreen previousScreen;
   private ExecutorService executor = null;
   private CompletableFuture<Void> task = null;
   private GuiButton openButton = null;
   private boolean openButtonEnabled = true;
   private GuiButton cancelButton = null;
   public String status = null;
   private String cause = null;

   public GuiCookieAuth(GuiScreen previousScreen) {
      this.previousScreen = previousScreen;
   }

   public void initGui() {
      this.buttonList.clear();
      int buttonWidth = 200;
      int buttonHeight = 20;
      int spacing = 5;
      int centerX = this.width / 2;
      int startX = centerX - buttonWidth / 2;
      int baseY = this.height / 2 + this.fontRendererObj.FONT_HEIGHT / 2 + this.fontRendererObj.FONT_HEIGHT * 2;
      this.buttonList.add(this.openButton = new GuiButton(0, startX, baseY, buttonWidth, buttonHeight, "Open Cookie File"));
      this.buttonList.add(this.cancelButton = new GuiButton(1, startX, baseY + buttonHeight + spacing, buttonWidth, buttonHeight, "Cancel"));
      this.status = "&fSelect a cookie file to authenticate&r";
      if (this.executor == null) {
         this.executor = Executors.newSingleThreadExecutor();
      }

   }

   public void onGuiClosed() {
      if (this.task != null && !this.task.isDone()) {
         this.task.cancel(true);
         this.executor.shutdownNow();
      }

   }

   public void drawScreen(int mouseX, int mouseY, float partialTicks) {
      if (this.openButton != null) {
         this.openButton.enabled = this.openButtonEnabled;
      }

      this.drawDefaultBackground();
      super.drawScreen(mouseX, mouseY, partialTicks);
      this.drawCenteredString(this.fontRendererObj, "Cookie Authentication", this.width / 2, this.height / 2 - this.fontRendererObj.FONT_HEIGHT / 2 - this.fontRendererObj.FONT_HEIGHT * 2, 11184810);
      if (this.status != null) {
         this.drawCenteredString(this.fontRendererObj, TextFormatting.translate(this.status), this.width / 2, this.height / 2 - this.fontRendererObj.FONT_HEIGHT / 2, -1);
      }

      if (this.cause != null) {
         String causeText = TextFormatting.translate(this.cause);
         drawRect(0, this.height - 2 - this.fontRendererObj.FONT_HEIGHT - 3, 3 + this.mc.fontRendererObj.getStringWidth(causeText) + 3, this.height, 1677721600);
         this.drawString(this.fontRendererObj, TextFormatting.translate(this.cause), 3, this.height - 2 - this.fontRendererObj.FONT_HEIGHT, -1);
      }

   }

   protected void keyTyped(char typedChar, int keyCode) {
      if (keyCode == 1) {
         this.actionPerformed(this.cancelButton);
      }

   }

   protected void actionPerformed(GuiButton button) {
      if (button != null) {
         if (button.enabled) {
            switch(button.id) {
            case 0:
               try {
                  UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
               } catch (Exception var3) {
                  var3.printStackTrace();
               }

               SwingUtilities.invokeLater(() -> {
                  FileDialog fileDialog = new FileDialog((Frame)null, "Select Cookie File", 0);
                  fileDialog.setDirectory(System.getProperty("user.home") + File.separator + "Downloads");
                  this.status = "&aFile Picker has been opened in the Background!&r";
                  fileDialog.setFile("*.txt");
                  fileDialog.setModal(true);
                  fileDialog.setVisible(true);
                  String selectedFileName = fileDialog.getFile();
                  if (selectedFileName != null) {
                     File selectedFile = new File(fileDialog.getDirectory(), selectedFileName);
                     if (selectedFile.exists()) {
                        this.openButtonEnabled = false;
                        this.status = "&fReading cookie file...&r";
                        CompletableFuture<Boolean> authTask = CookieAuth.addAccountFromCookieFile(selectedFile, this);
                        authTask.thenAccept((success) -> {
                           if (success) {
                              this.mc.displayGuiScreen(new GuiAccountManager(this.previousScreen));
                           }

                        });
                     } else {
                        this.status = "&cSelected file does not exist!&r";
                     }
                  } else {
                     this.status = "&eFile selection canceled.&r";
                  }

               });
               break;
            case 1:
               this.mc.displayGuiScreen(this.previousScreen);
               break;
            default:
               System.err.println("Unknown button ID: " + button.id);
            }
         }

      }
   }
}
