// not rat bro XD
package myau.mixin;

import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;

@SideOnly(Side.CLIENT)
@Mixin(value = {BlockRendererDispatcher.class}, priority = 9999)
public abstract class MixinBlockRendererDispatcher {}
