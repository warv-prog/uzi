// not rat bro XD
package myau.mixin;

import myau.Myau;
import myau.module.modules.Cape;
import myau.module.modules.Sprint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@SideOnly(Side.CLIENT)
@Mixin(value = {AbstractClientPlayer.class}, priority = 9999)
public abstract class MixinAbstractClientPlayer extends MixinEntityPlayer {

    @Shadow
    protected abstract NetworkPlayerInfo getPlayerInfo();

    /**
     * @author Uzi
     * @reason Cape module with OnlyMe support.
     *
     * OnlyMe = true:
     *   - Local player  → our custom cape
     *   - Other players → vanilla fallback (their real premium cape if they have one,
     *                     otherwise null — they appear capeless)
     *
     * OnlyMe = false (default):
     *   - Everyone gets the chosen cape texture
     */
    @Overwrite
    public ResourceLocation getLocationCape() {
        if (Myau.moduleManager != null) {
            Cape capeModule = (Cape) Myau.moduleManager.modules.get(Cape.class);
            if (capeModule != null && capeModule.isEnabled()) {
                boolean isLocalPlayer = ((AbstractClientPlayer)(Object) this)
                        == Minecraft.getMinecraft().thePlayer;

                if (!capeModule.onlyMe || isLocalPlayer) {
                    // Return our cape for this player
                    return capeModule.getActiveCapeLocation();
                }
                // OnlyMe=true and this is someone else — fall through to vanilla
            }
        }
        // Vanilla fallback: reads from NetworkPlayerInfo (null for cracked players)
        NetworkPlayerInfo info = getPlayerInfo();
        return info == null ? null : info.getLocationCape();
    }

    @Redirect(
            method = {"getFovModifier"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/ai/attributes/IAttributeInstance;getAttributeValue()D"
            )
    )
    private double getFovModifier(IAttributeInstance iAttributeInstance) {
        double attributeValue = iAttributeInstance.getAttributeValue();
        if ((((Entity) (Object) this)) instanceof EntityPlayerSP && Myau.moduleManager != null) {
            Sprint sprint = (Sprint) Myau.moduleManager.modules.get(Sprint.class);
            return sprint.isEnabled() && sprint.shouldApplyFovFix(iAttributeInstance) ? attributeValue * 1.300000011920929 : attributeValue;
        } else {
            return attributeValue;
        }
    }
}
