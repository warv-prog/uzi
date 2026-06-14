// not rat bro XD
package com.snipinko;

import net.minecraft.util.EnumChatFormatting;

public enum SnipinkoTheme {
    ORANGE ("Orange", EnumChatFormatting.GOLD,         0xFFAA00),
    RED    ("Red",    EnumChatFormatting.RED,           0xFF4444),
    PINK   ("Pink",   EnumChatFormatting.LIGHT_PURPLE,  0xFF55FF),
    AQUA   ("Aqua",   EnumChatFormatting.AQUA,          0x55FFFF),
    GREEN  ("Green",  EnumChatFormatting.GREEN,          0x55FF55),
    YELLOW ("Yellow", EnumChatFormatting.YELLOW,         0xFFFF55),
    BLUE   ("Blue",   EnumChatFormatting.BLUE,           0x5555FF),
    PURPLE ("Purple", EnumChatFormatting.DARK_PURPLE,    0xAA00AA),
    WHITE  ("White",  EnumChatFormatting.WHITE,          0xEEEEEE),
    CYAN   ("Cyan",   EnumChatFormatting.DARK_AQUA,      0x00AAAA);

    public final String             displayName;
    public final EnumChatFormatting fmt;
    public final int                rgb;   

    SnipinkoTheme(String displayName, EnumChatFormatting fmt, int rgb) {
        this.displayName = displayName;
        this.fmt  = fmt;
        this.rgb  = rgb;
    }

    
    public int argb(int alpha) { return (alpha << 24) | rgb; }

    
    public String prefix(String tag) { return fmt + "[" + tag + "]" + EnumChatFormatting.RESET; }

    public static SnipinkoTheme fromName(String s) {
        for (SnipinkoTheme t : values())
            if (t.name().equalsIgnoreCase(s) || t.displayName.equalsIgnoreCase(s)) return t;
        return ORANGE;
    }
}
