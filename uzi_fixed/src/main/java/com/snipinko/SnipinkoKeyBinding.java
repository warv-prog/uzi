// not rat bro XD
package com.snipinko;

import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;

public class SnipinkoKeyBinding {

    public static KeyBinding KEY_MENU;

    public static void register() {
        int code = resolve(SnipinkoConfig.boundKey);
        KEY_MENU = new KeyBinding("key.snipinko.menu", code, "key.categories.snipinko");
        ClientRegistry.registerKeyBinding(KEY_MENU);
    }

    public static boolean rebind(String keyName) {
        int code = resolve(keyName);
        if (code == Keyboard.KEY_NONE) return false;
        KEY_MENU.setKeyCode(code);
        KeyBinding.resetKeyBindingArrayAndHash();
        SnipinkoConfig.boundKey = keyName.toUpperCase();
        SnipinkoConfig.save();
        return true;
    }

    public static int resolve(String name) {
        if (name == null || name.isEmpty()) return Keyboard.KEY_NONE;
        int c = Keyboard.getKeyIndex(name.toUpperCase());
        if (c == Keyboard.KEY_NONE) c = Keyboard.getKeyIndex("KEY_" + name.toUpperCase());
        return c;
    }
}
