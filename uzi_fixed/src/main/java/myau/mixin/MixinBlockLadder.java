// not rat bro XD
package myau.mixin;

import net.minecraft.block.BlockLadder;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@SideOnly(Side.CLIENT)
@Mixin(value = {BlockLadder.class}, priority = 9999)
public abstract class MixinBlockLadder {
    @Inject(method = {"getBlockLayer"}, at = {@At("HEAD")}, cancellable = true)
    private void getBlockLayer(CallbackInfoReturnable<EnumWorldBlockLayer> cir) {}
}
