// not rat bro XD
package myau.command.commands;

import me.ksyz.accountmanager.gui.AltManagerScreen;
import myau.command.Command;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Arrays;

public class AltCommand extends Command {

    private static final Minecraft mc = Minecraft.getMinecraft();

    public AltCommand() {
        super(new ArrayList<>(Arrays.asList("alt", "alts", "accounts")));
    }

    @Override
    public void runCommand(ArrayList<String> args) {
        mc.displayGuiScreen(new AltManagerScreen(mc.currentScreen));
    }
}
