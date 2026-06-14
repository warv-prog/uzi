// not rat bro XD
package myau.mixin;

import net.minecraft.client.renderer.BlockModelRenderer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;

@SideOnly(Side.CLIENT)
@Mixin(value = {BlockModelRenderer.class}, priority = 9999)
public abstract class MixinBlockModelRenderer {}
