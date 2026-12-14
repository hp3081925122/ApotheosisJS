package com.hp.apotheosisjs.mixin;

import com.hp.apotheosisjs.hook.ApothMixinHooks;
import dev.shadowsoffire.apotheosis.ench.library.EnchLibraryTile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 拦截附魔库存入附魔书与提取附魔校验。
 */
@Mixin(value = EnchLibraryTile.class, remap = false)
public abstract class EnchLibraryTileMixin {
    @Inject(method = "depositBook(Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"), cancellable = true)
    private void apotheosisjs$onDepositBook(ItemStack book, CallbackInfo ci) {
        EnchLibraryTile self = (EnchLibraryTile) (Object) this;
        if (self.getLevel() != null && !self.getLevel().isClientSide) {
            if (!ApothMixinHooks.fireLibraryDeposit(self, book)) {
                ci.cancel();
            }
        }
    }

    @Inject(method = "canExtract(Lnet/minecraft/world/item/enchantment/Enchantment;II)Z", at = @At("RETURN"), cancellable = true)
    private void apotheosisjs$onCanExtract(Enchantment ench, int level, int currentLevel, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue()) {
            return;
        }
        EnchLibraryTile self = (EnchLibraryTile) (Object) this;
        if (self.getLevel() != null && !self.getLevel().isClientSide) {
            if (!ApothMixinHooks.fireLibraryExtract(self, ench, level, currentLevel)) {
                cir.setReturnValue(false);
            }
        }
    }
}
