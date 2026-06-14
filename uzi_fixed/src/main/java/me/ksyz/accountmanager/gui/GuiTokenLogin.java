package me.ksyz.accountmanager.gui;

import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import me.ksyz.accountmanager.AccountManager;
import me.ksyz.accountmanager.auth.Account;
import me.ksyz.accountmanager.auth.MicrosoftAuth;
import me.ksyz.accountmanager.utils.Notification;
import me.ksyz.accountmanager.utils.TextFormatting;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.Session;
import net.minecraft.util.Session;
import org.apache.commons.lang3.StringUtils;
import org.lwjgl.input.Keyboard;

public class GuiTokenLogin extends GuiScreen {
   private final GuiScreen previousScreen;
   private GuiTextArea tokenField;
   private GuiButton loginButton;
   private GuiButton cancelButton;
   private String status = "§7Enter your Minecraft Access Token(s)§r";
   private ExecutorService executor;
   private CompletableFuture<Void> task;
   private static final Pattern UUID_PATTERN = Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
   private static final Pattern CORE_INFO_EXTRACTION_PATTERN = Pattern.compile("(?:(?:.*?[:|\\s])?(?:Accesstoken|accesstoken|Mctoken|mctoken):([a-zA-Z0-9\\-_\\.]+))|([a-zA-Z0-9\\-_\\.]+)(?:\\s*\\|McName:([a-zA-Z0-9_]+))?(?:\\s*\\|([a-zA-Z0-9_]+))?(?:\\s*\\|([0-9a-fA-F-]{36}))?");
   private static final Pattern ACCOUNT_FULL_EXTRACTION_PATTERN = Pattern.compile("(?:.*?)?(?:Accesstoken|accesstoken|Mctoken|mctoken):([a-zA-Z0-9\\-_\\.]+)(?:\\s*\\|McName:([a-zA-Z0-9_]+))?(?:\\s*\\|([a-zA-Z0-9_]+))?(?:\\s*\\|([0-9a-fA-F-]{36}))?|([a-zA-Z0-9\\-_\\.]+)\\|([a-zA-Z0-9_]+)\\|?([0-9a-fA-F-]{36})?", 32);
   private static final Pattern JWT_TOKEN_PATTERN = Pattern.compile("eyJ[a-zA-Z0-9_-]*\\.eyJ[a-zA-Z0-9_-]*\\.[a-zA-Z0-9_-]*");
   private static final Pattern TOKEN_LIKE_PATTERN = Pattern.compile("[a-zA-Z0-9\\-_]{20,}(?:\\.[a-zA-Z0-9\\-_]+){2,}|[a-zA-Z0-9\\-_]{100,}");

   public GuiTokenLogin(GuiScreen previousScreen) {
      this.previousScreen = previousScreen;
   }

   public void initGui() {
      Keyboard.enableRepeatEvents(true);
      this.buttonList.clear();
      this.buttonList.add(this.loginButton = new GuiButton(0, this.width / 2 - 100, this.height / 2 + 30, 200, 20, "Login Account(s)"));
      this.buttonList.add(this.cancelButton = new GuiButton(1, this.width / 2 - 100, this.height / 2 + 55, 200, 20, "Cancel"));
      this.tokenField = new GuiTextArea(2, this.fontRendererObj, this.width / 2 - 100, this.height / 2 - 60, 200, 80);
      this.tokenField.setMaxStringLength(50000);
      this.tokenField.setFocused(true);
   }

   public void onGuiClosed() {
      Keyboard.enableRepeatEvents(false);
      if (this.task != null && !this.task.isDone()) {
         this.task.cancel(true);
         if (this.executor != null && !this.executor.isShutdown()) {
            this.executor.shutdownNow();
         }
      }

   }

   protected void actionPerformed(GuiButton button) {
      if (button.enabled) {
         switch(button.id) {
         case 0:
            String input = this.tokenField.getText().trim();
            if (!input.isEmpty()) {
               this.processInputAndLogin(input);
            } else {
               this.status = "§cPlease enter at least one account.§r";
            }
            break;
         case 1:
            this.mc.displayGuiScreen(this.previousScreen);
         }
      }

   }

   protected void keyTyped(char typedChar, int keyCode) {
      if (keyCode == 1) {
         this.actionPerformed(this.cancelButton);
      } else {
         this.tokenField.textboxKeyTyped(typedChar, keyCode);
         if (keyCode == 28 && isCtrlKeyDown() && !this.tokenField.getText().trim().isEmpty()) {
            this.actionPerformed(this.loginButton);
         }

      }
   }

   protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
      super.mouseClicked(mouseX, mouseY, mouseButton);
      this.tokenField.mouseClicked(mouseX, mouseY, mouseButton);
   }

   public void updateScreen() {
      this.tokenField.updateCursorCounter();
   }

   public void drawScreen(int mouseX, int mouseY, float partialTicks) {
      this.drawDefaultBackground();
      this.drawCenteredString(this.fontRendererObj, "§fLogin with Access Token(s)", this.width / 2, this.height / 2 - 90, 16777215);
      this.drawCenteredString(this.fontRendererObj, this.status, this.width / 2, this.height / 2 - 75, 11184810);
      this.tokenField.drawTextBox();
      super.drawScreen(mouseX, mouseY, partialTicks);
   }

   private void processInputAndLogin(String fullInput) {
      if (this.executor == null || this.executor.isShutdown()) {
         this.executor = Executors.newFixedThreadPool(5);
      }

      this.status = "§7Processing accounts...§r";
      this.loginButton.enabled = false;
      List<CompletableFuture<Void>> loginTasks = new ArrayList();
      List<String> failedAccounts = new ArrayList();
      List<String> successfulAccounts = new ArrayList();
      List<String> processedTokens = new ArrayList();
      Matcher jwtMatcher = JWT_TOKEN_PATTERN.matcher(fullInput);

      while(jwtMatcher.find()) {
         String token = jwtMatcher.group();
         if (!processedTokens.contains(token)) {
            processedTokens.add(token);
            this.processSimpleToken(token, loginTasks, failedAccounts, successfulAccounts);
         }
      }

      if (!processedTokens.isEmpty()) {
         this.completeLoginProcess(loginTasks, failedAccounts, successfulAccounts);
      } else {
         List<String> extractedAccountBlocks = new ArrayList();
         Matcher fullExtractorMatcher = ACCOUNT_FULL_EXTRACTION_PATTERN.matcher(fullInput);

         while(true) {
            do {
               if (!fullExtractorMatcher.find()) {
                  String[] lines = fullInput.split("[\\r\\n]+");
                  String[] var10 = lines;
                  int var11 = lines.length;

                  for(int var12 = 0; var12 < var11; ++var12) {
                     String line = var10[var12];
                     line = line.trim();
                     if (!line.isEmpty()) {
                        Matcher lineJwtMatcher = JWT_TOKEN_PATTERN.matcher(line);

                        while(lineJwtMatcher.find()) {
                           String token = lineJwtMatcher.group();
                           if (!processedTokens.contains(token)) {
                              processedTokens.add(token);
                              this.processSimpleToken(token, loginTasks, failedAccounts, successfulAccounts);
                           }
                        }

                        if (lineJwtMatcher.find()) {
                           lineJwtMatcher.reset();
                        } else {
                           boolean hasStructuredFormat = line.contains("McName:") || line.contains("Accesstoken:") || line.contains("accesstoken:") || line.contains("Mctoken:") || line.contains("mctoken:");
                           if (hasStructuredFormat) {
                              this.processAccountEntry(line, loginTasks, failedAccounts, successfulAccounts);
                           } else if (line.contains("|")) {
                              String[] parts = line.split("\\|");
                              String[] var17 = parts;
                              int var18 = parts.length;

                              for(int var19 = 0; var19 < var18; ++var19) {
                                 String part = var17[var19];
                                 part = part.trim();
                                 if (!part.isEmpty()) {
                                    if (JWT_TOKEN_PATTERN.matcher(part).matches()) {
                                       if (!processedTokens.contains(part)) {
                                          processedTokens.add(part);
                                          this.processSimpleToken(part, loginTasks, failedAccounts, successfulAccounts);
                                       }
                                    } else if (TOKEN_LIKE_PATTERN.matcher(part).matches() && !processedTokens.contains(part)) {
                                       processedTokens.add(part);
                                       this.processSimpleToken(part, loginTasks, failedAccounts, successfulAccounts);
                                    }
                                 }
                              }
                           } else if (TOKEN_LIKE_PATTERN.matcher(line).matches() && !processedTokens.contains(line)) {
                              processedTokens.add(line);
                              this.processSimpleToken(line, loginTasks, failedAccounts, successfulAccounts);
                           }
                        }
                     }
                  }

                  Iterator var22 = extractedAccountBlocks.iterator();

                  while(var22.hasNext()) {
                     String rawEntry = (String)var22.next();
                     this.processAccountEntry(rawEntry.trim(), loginTasks, failedAccounts, successfulAccounts);
                  }

                  if (loginTasks.isEmpty() && !fullInput.trim().isEmpty()) {
                     String trimmed = fullInput.trim().replaceAll("[\\r\\n]+", "");
                     if (TOKEN_LIKE_PATTERN.matcher(trimmed).matches()) {
                        this.processSimpleToken(trimmed, loginTasks, failedAccounts, successfulAccounts);
                     } else {
                        this.processAccountEntry(fullInput.trim(), loginTasks, failedAccounts, successfulAccounts);
                     }
                  }

                  this.completeLoginProcess(loginTasks, failedAccounts, successfulAccounts);
                  return;
               }
            } while(fullExtractorMatcher.group(1) == null && fullExtractorMatcher.group(5) == null);

            extractedAccountBlocks.add(fullExtractorMatcher.group(0));
         }
      }
   }

   private void processSimpleToken(String token, List<CompletableFuture<Void>> loginTasks, List<String> failedAccounts, List<String> successfulAccounts) {
      final String finalToken = token.trim();
      if (!finalToken.isEmpty() && finalToken.length() >= 20) {
         CompletableFuture<Session> loginFuture = MicrosoftAuth.login(finalToken, this.executor);
         CompletableFuture<Void> currentTask = loginFuture.thenAcceptAsync((session) -> {
            String finalUsername = session.getUsername();
            String finalUuid = session.getPlayerID();
            Optional<Account> existingAccountOptional = AccountManager.accounts.stream().filter((acc) -> {
               return acc.getAccessToken().equals(finalToken);
            }).findFirst();
            Account accountToSave;
            if (existingAccountOptional.isPresent()) {
               accountToSave = (Account)existingAccountOptional.get();
               accountToSave.setUsername(finalUsername);
               accountToSave.setUuid(finalUuid);
            } else {
               accountToSave = new Account(finalUsername, finalToken, finalUuid);
               AccountManager.accounts.add(accountToSave);
            }

            successfulAccounts.add(finalUsername);
         }, this.executor).exceptionally((error) -> {
            String errorMessage = "Login failed!";
            if (error != null) {
               Throwable cause = error.getCause();
               errorMessage = cause != null ? cause.getMessage() : error.getMessage();
            }

            String tokenPreview = finalToken.length() > 30 ? finalToken.substring(0, 30) + "..." : finalToken;
            failedAccounts.add("§cFailed (" + errorMessage + ") for token: " + tokenPreview + "§r");
            System.err.println("Error processing token: " + tokenPreview + " - " + errorMessage);
            return null;
         });
         loginTasks.add(currentTask);
      }
   }

   private void processAccountEntry(String trimmedEntry, List<CompletableFuture<Void>> loginTasks, List<String> failedAccounts, List<String> successfulAccounts) {
      if (!trimmedEntry.isEmpty()) {
         String token = null;
         String usernameFromInput = null;
         String uuidFromInput = null;
         Matcher jwtMatcher = JWT_TOKEN_PATTERN.matcher(trimmedEntry);
         if (jwtMatcher.find()) {
            token = jwtMatcher.group();
         }

         if (token == null) {
            Matcher coreInfoMatcher = CORE_INFO_EXTRACTION_PATTERN.matcher(trimmedEntry);

            while(coreInfoMatcher.find()) {
               if (coreInfoMatcher.group(1) != null) {
                  token = coreInfoMatcher.group(1);
               }

               if (token == null && coreInfoMatcher.group(2) != null) {
                  token = coreInfoMatcher.group(2);
               }

               if (coreInfoMatcher.group(3) != null) {
                  usernameFromInput = coreInfoMatcher.group(3);
               } else if (coreInfoMatcher.group(4) != null) {
                  usernameFromInput = coreInfoMatcher.group(4);
               }

               if (coreInfoMatcher.group(5) != null) {
                  String potentialUuid = coreInfoMatcher.group(5);
                  if (potentialUuid != null && UUID_PATTERN.matcher(potentialUuid).matches()) {
                     uuidFromInput = potentialUuid;
                  }
               }

               if (token != null) {
                  break;
               }
            }
         }

         if (token != null && token.length() < 20 && !token.contains(".")) {
            token = null;
         }

         if (token != null && !token.isEmpty()) {
            final String finalToken = token;
            final String finalUsernameFromInput = usernameFromInput;
            CompletableFuture<Session> loginFuture;
            if (!StringUtils.isBlank(usernameFromInput) && !StringUtils.isBlank(uuidFromInput)) {
               loginFuture = MicrosoftAuth.login(finalToken, usernameFromInput, uuidFromInput, this.executor);
            } else {
               loginFuture = MicrosoftAuth.login(finalToken, this.executor);
            }

            CompletableFuture<Void> currentTask = loginFuture.thenAcceptAsync((session) -> {
               String finalUsername = session.getUsername();
               String finalUuid = session.getPlayerID();
               Optional<Account> existingAccountOptional = AccountManager.accounts.stream().filter((acc) -> {
                  return acc.getAccessToken().equals(finalToken);
               }).findFirst();
               Account accountToSave;
               if (existingAccountOptional.isPresent()) {
                  accountToSave = (Account)existingAccountOptional.get();
                  accountToSave.setUsername(finalUsername);
                  accountToSave.setUuid(finalUuid);
               } else {
                  accountToSave = new Account(finalUsername, finalToken, finalUuid);
                  AccountManager.accounts.add(accountToSave);
               }

               successfulAccounts.add(finalUsername);
            }, this.executor).exceptionally((error) -> {
               String errorMessage = "Login failed!";
               if (error != null) {
                  Throwable cause = error.getCause();
                  errorMessage = cause != null ? cause.getMessage() : error.getMessage();
               }

               failedAccounts.add("§cFailed (" + errorMessage + ") for: " + (finalUsernameFromInput != null ? finalUsernameFromInput : "Unknown Username/Invalid Token") + "§r");
               System.err.println("Error processing account: " + trimmedEntry + " - " + errorMessage);
               return null;
            });
            loginTasks.add(currentTask);
         } else {
            failedAccounts.add("§cInvalid format or missing token for: " + (trimmedEntry.length() > 50 ? trimmedEntry.substring(0, 50) + "..." : trimmedEntry) + "§r");
         }
      }
   }

   private void completeLoginProcess(List<CompletableFuture<Void>> loginTasks, List<String> failedAccounts, List<String> successfulAccounts) {
      this.task = CompletableFuture.allOf((CompletableFuture[])loginTasks.toArray(new CompletableFuture[0])).thenRunAsync(() -> {
         AccountManager.save();
         this.mc.addScheduledTask(() -> {
            String finalMessage;
            if (!successfulAccounts.isEmpty() && failedAccounts.isEmpty()) {
               finalMessage = String.format("§aSuccessfully logged in %d account(s)!§r", successfulAccounts.size());
            } else if (successfulAccounts.isEmpty() && !failedAccounts.isEmpty()) {
               finalMessage = String.format("§cFailed to log in %d account(s).§r", failedAccounts.size());
            } else {
               finalMessage = String.format("§aLogged in %d, §cfailed %d account(s).§r", successfulAccounts.size(), failedAccounts.size());
            }

            this.mc.displayGuiScreen(new GuiAccountManager(this.previousScreen, new Notification(TextFormatting.translate(finalMessage), 5000L)));
            if (!failedAccounts.isEmpty()) {
               System.err.println("Failed account details:");
               PrintStream var10001 = System.err;
               failedAccounts.forEach(var10001::println);
            }

         });
      }, this.executor).exceptionally((totalError) -> {
         this.mc.addScheduledTask(() -> {
            this.status = "§cAn unexpected error occurred during batch processing.§r";
            this.loginButton.enabled = true;
         });
         return null;
      });
   }
}
