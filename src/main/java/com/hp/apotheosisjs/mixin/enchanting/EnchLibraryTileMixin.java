package com.hp.apotheosisjs.mixin.enchanting;

import com.hp.apotheosisjs.hook.EnchantingHooks;
import dev.shadowsoffire.apothic_enchanting.library.EnchLibraryTile;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 拦截 1.21.1 EnchLibraryTile 的存入（depositBook）与提取（extractEnchant）操作。
 */
@Mixin(value = EnchLibraryTile.class, remap = false)
public abstract class EnchLibraryTileMixin {

    @Inject(method = "depositBook(Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void apotheosisjs$interceptDeposit(ItemStack book, CallbackInfo ci) {
        EnchLibraryTile self = (EnchLibraryTile) (Object) this;
        if (self.getLevel() != null && self.getLevel().isClientSide()) {
            return;
        }
        if (!EnchantingHooks.fireLibraryDeposit(self, book)) {
            ci.cancel();
        }
    }

    @Inject(
            method = "extractEnchant(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Holder;I)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void apotheosisjs$interceptExtract(ItemStack stack, Holder<Enchantment> ench, int level, CallbackInfo ci) {
        EnchLibraryTile self = (EnchLibraryTile) (Object) this;
        if (self.getLevel() != null && self.getLevel().isClientSide()) {
            return;
        }
        int curLvl = EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(ench);
        if (!EnchantingHooks.fireLibraryExtract(self, ench, level, curLvl)) {
            ci.cancel();
        }
    }
}
