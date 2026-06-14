// not rat bro XD
package myau.mixin;

import myau.Myau;
import myau.module.modules.Scaffold;
import myau.module.modules.ScoreboardEdit;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@SideOnly(Side.CLIENT)
@Mixin(value = {GuiIngame.class}, priority = 9999)
public abstract class MixinGuiIngame {
    @Redirect(
            method = {"updateTick"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/player/InventoryPlayer;getCurrentItem()Lnet/minecraft/item/ItemStack;"
            )
    )
    private ItemStack updateTick(InventoryPlayer inventoryPlayer) {
        Scaffold scaffold = (Scaffold) Myau.moduleManager.modules.get(Scaffold.class);
        if (scaffold.isEnabled() && scaffold.itemSpoof.getValue()) {
            int slot = scaffold.getSlot();
            if (slot >= 0) {
                return inventoryPlayer.getStackInSlot(slot);
            }
        }
        return inventoryPlayer.getCurrentItem();
    }

    /**
     * Cancel vanilla GuiIngame.renderScoreboard always when ScoreboardEdit is active.
     * ScoreboardOverlay renders our custom draggable one instead.
     */
    @Inject(
            method = {"renderScoreboard"},
            at = @At("HEAD"),
            cancellable = true
    )
    private void cancelRenderScoreboardVanilla(ScoreObjective objective, ScaledResolution res, CallbackInfo ci) {
        if (Myau.moduleManager == null) return;
        ScoreboardEdit sbe = (ScoreboardEdit) Myau.moduleManager.modules.get(ScoreboardEdit.class);
        if (sbe != null) ci.cancel();
    }
}
