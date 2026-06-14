// not rat bro XD
package myau.mixin;

import myau.Myau;
import myau.module.modules.ItemGlow;
import myau.util.render.ItemOutlineShader;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Hooks the renderItem() call inside renderItemInFirstPerson.
 * This fires AFTER all GL transforms (equip/swing/bob) are on the matrix stack,
 * so the silhouette FBO captures the item at the exact correct position — no lag.
 *
 * EntityLivingBase (not AbstractClientPlayer) is the correct first param type
 * for renderItem() in MC 1.8.9.
 */
@SideOnly(Side.CLIENT)
@Mixin(value = ItemRenderer.class, priority = 1000)
public abstract class MixinItemRendererGlow {

    @Shadow
    private void renderItem(EntityLivingBase player, ItemStack stack,
                            ItemCameraTransforms.TransformType transform) {}

    @Redirect(
        method = "renderItemInFirstPerson",
        at = @At(
            value  = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemRenderer;" +
                     "renderItem(Lnet/minecraft/entity/EntityLivingBase;" +
                     "Lnet/minecraft/item/ItemStack;" +
                     "Lnet/minecraft/client/renderer/block/model/ItemCameraTransforms$TransformType;)V"
        )
    )
    private void itemGlowRedirect(ItemRenderer self,
                                  EntityLivingBase player,
                                  ItemStack stack,
                                  ItemCameraTransforms.TransformType transform) {
        if (Myau.moduleManager == null) { renderItem(player, stack, transform); return; }

        ItemGlow mod = (ItemGlow) Myau.moduleManager.modules.get(ItemGlow.class);
        if (mod == null || !mod.isEnabled() || !mod.shouldGlow(stack)) {
            renderItem(player, stack, transform);
            return;
        }

        // Pass 1 — silhouette into FBO (GL transforms already on stack)
        ItemOutlineShader.begin();
        renderItem(player, stack, transform);

        // Composite colored outline + optional glow bloom onto main framebuffer
        ItemOutlineShader.end(mod.getArgb(), mod.getWidth(), mod.getGlowEnabled(), mod.getGlowRadius());

        // Pass 2 — normal render on top (transforms still active)
        renderItem(player, stack, transform);
    }
}
