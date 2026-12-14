package com.hp.apotheosisjs.mixin;

import com.hp.apotheosisjs.kubejs.event.LootCategoryEventJS;
import dev.shadowsoffire.apotheosis.adventure.loot.LootCategory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 拦截 LootCategory.forItem，使 KubeJS 注册的按物品 ID、标签与谓词分类覆盖优先生效。
 */
@Mixin(value = LootCategory.class, remap = false)
public abstract class LootCategoryMixin {
    @Inject(method = "forItem", at = @At("HEAD"), cancellable = true)
    private static void apotheosisjs$overrideCategory(ItemStack item, CallbackInfoReturnable<LootCategory> cir) {
        LootCategory override = LootCategoryEventJS.resolveOverride(item);
        if (override != null) {
            cir.setReturnValue(override);
        }
    }
}
