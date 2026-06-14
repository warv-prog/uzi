package me.ksyz.accountmanager.gui;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;

public class GuiTextArea extends Gui {
   private final FontRenderer fontRenderer;
   private final int x;
   private final int y;
   private final int width;
   private final int height;
   private String text = "";
   private int maxStringLength = 32;
   private int cursorCounter;
   private boolean isFocused;
   private int cursorPosition = 0;
   private int scrollOffset = 0;

   public GuiTextArea(int id, FontRenderer fontRenderer, int x, int y, int width, int height) {
      this.fontRenderer = fontRenderer;
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
   }

   public void setMaxStringLength(int length) {
      this.maxStringLength = length;
      if (this.text.length() > length) {
         this.text = this.text.substring(0, length);
         this.cursorPosition = Math.min(this.cursorPosition, this.text.length());
      }

   }

   public String getText() {
      return this.text;
   }

   public void setText(String text) {
      if (text.length() > this.maxStringLength) {
         this.text = text.substring(0, this.maxStringLength);
      } else {
         this.text = text;
      }

      this.cursorPosition = this.text.length();
   }

   public void setFocused(boolean focused) {
      this.isFocused = focused;
   }

   public void updateCursorCounter() {
      ++this.cursorCounter;
   }

   public void textboxKeyTyped(char typedChar, int keyCode) {
      if (this.isFocused) {
         if (GuiScreen.isAltKeyDown()) {
            this.cursorPosition = this.text.length();
         } else if (GuiScreen.isCtrlKeyDown()) {
            GuiScreen.setClipboardString(this.text);
         } else if (GuiScreen.isShiftKeyDown()) {
            this.writeText(GuiScreen.getClipboardString());
         } else if (GuiScreen.isKeyComboCtrlA(keyCode)) {
            GuiScreen.setClipboardString(this.text);
            this.text = "";
            this.cursorPosition = 0;
         } else {
            switch(keyCode) {
            case 14:
               if (!this.text.isEmpty() && this.cursorPosition > 0) {
                  this.text = this.text.substring(0, this.cursorPosition - 1) + this.text.substring(this.cursorPosition);
                  --this.cursorPosition;
               }
               break;
            case 28:
               this.writeText("\n");
               break;
            case 199:
               this.cursorPosition = 0;
               break;
            case 200:
               if (this.scrollOffset > 0) {
                  --this.scrollOffset;
               }
               break;
            case 203:
               if (this.cursorPosition > 0) {
                  --this.cursorPosition;
               }
               break;
            case 205:
               if (this.cursorPosition < this.text.length()) {
                  ++this.cursorPosition;
               }
               break;
            case 207:
               this.cursorPosition = this.text.length();
               break;
            case 208:
               String[] lines = this.text.split("\\r?\\n", -1);
               int lineHeight = this.fontRenderer.FONT_HEIGHT + 2;
               int maxVisibleLines = (this.height - 4) / lineHeight;
               if (this.scrollOffset < Math.max(0, lines.length - maxVisibleLines)) {
                  ++this.scrollOffset;
               }
               break;
            case 211:
               if (!this.text.isEmpty() && this.cursorPosition < this.text.length()) {
                  this.text = this.text.substring(0, this.cursorPosition) + this.text.substring(this.cursorPosition + 1);
               }
               break;
            default:
               if (GuiTextArea.ChatAllowedCharacters.isAllowedCharacter(typedChar)) {
                  this.writeText(Character.toString(typedChar));
               }
            }

         }
      }
   }

   private void writeText(String text) {
      StringBuilder filtered = new StringBuilder();
      char[] var3 = text.toCharArray();
      int availableSpace = var3.length;

      for(int var5 = 0; var5 < availableSpace; ++var5) {
         char c = var3[var5];
         if (c == '\n' || c == '\r' || GuiTextArea.ChatAllowedCharacters.isAllowedCharacter(c)) {
            filtered.append(c);
         }
      }

      String filteredStr = filtered.toString();
      availableSpace = this.maxStringLength - this.text.length();
      if (availableSpace > 0) {
         if (filteredStr.length() > availableSpace) {
            filteredStr = filteredStr.substring(0, availableSpace);
         }

         this.text = this.text.substring(0, this.cursorPosition) + filteredStr + this.text.substring(this.cursorPosition);
         this.cursorPosition += filteredStr.length();
      }

   }

   public void mouseClicked(int mouseX, int mouseY, int mouseButton) {
      boolean wasClicked = mouseX >= this.x && mouseX < this.x + this.width && mouseY >= this.y && mouseY < this.y + this.height;
      this.setFocused(wasClicked);
      if (wasClicked && mouseButton == 0) {
         this.cursorPosition = this.text.length();
      }

   }

   public void drawTextBox() {
      drawRect(this.x - 1, this.y - 1, this.x + this.width + 1, this.y + this.height + 1, -6250336);
      drawRect(this.x, this.y, this.x + this.width, this.y + this.height, -16777216);
      String[] lines = this.text.split("\\r?\\n", -1);
      int lineHeight = this.fontRenderer.FONT_HEIGHT + 2;
      int maxVisibleLines = (this.height - 4) / lineHeight;
      int totalLines = lines.length;
      if (this.scrollOffset > Math.max(0, totalLines - maxVisibleLines)) {
         this.scrollOffset = Math.max(0, totalLines - maxVisibleLines);
      }

      int maxCharsPerLine = (this.width - 8) / (this.fontRenderer.FONT_HEIGHT / 2);
      int displayLineIndex = 0;

      int lineStart;
      for(int i = this.scrollOffset; i < lines.length && displayLineIndex < maxVisibleLines; ++i) {
         String line = lines[i];

         for(lineStart = 0; lineStart < line.length() && displayLineIndex < maxVisibleLines; ++displayLineIndex) {
            int lineEnd = Math.min(lineStart + maxCharsPerLine, line.length());

            String displayPart;
            for(displayPart = line.substring(lineStart, lineEnd); this.fontRenderer.getStringWidth(displayPart) > this.width - 8 && displayPart.length() > 0; displayPart = displayPart.substring(0, displayPart.length() - 1)) {
            }

            this.fontRenderer.drawStringWithShadow(displayPart, this.x + 4, this.y + 4 + displayLineIndex * lineHeight, 14737632);
            lineStart = lineEnd;
         }

         if (line.isEmpty()) {
            ++displayLineIndex;
         }
      }

      if (this.isFocused && this.cursorCounter / 6 % 2 == 0) {
         String textBeforeCursor = this.text.substring(0, Math.min(this.cursorPosition, this.text.length()));
         String[] linesBeforeCursor = textBeforeCursor.split("\\r?\\n", -1);
         lineStart = linesBeforeCursor.length - 1;
         String currentLine = linesBeforeCursor[linesBeforeCursor.length - 1];
         int cursorX = this.x + 4 + this.fontRenderer.getStringWidth(currentLine);
         int cursorY = this.y + 4 + (lineStart - this.scrollOffset) * lineHeight;
         if (lineStart >= this.scrollOffset && lineStart < this.scrollOffset + maxVisibleLines) {
            drawRect(cursorX, cursorY - 1, cursorX + 1, cursorY + this.fontRenderer.FONT_HEIGHT, -3092272);
         }
      }

   }

   private static class ChatAllowedCharacters {
      static boolean isAllowedCharacter(char character) {
         return character >= ' ' && character != 127;
      }
   }
}
