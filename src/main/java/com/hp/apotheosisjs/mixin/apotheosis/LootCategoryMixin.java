package com.hp.apotheosisjs.mixin.apotheosis;

import com.hp.apotheosisjs.hook.ApotheosisHooks;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 在 LootCategory.forItem 入口优先应用 KubeJS 注册的分类覆盖规则。
 */
@Mixin(value = LootCategory.class, remap = false)
public class LootCategoryMixin {

    @Inject(method = "forItem", at = @At("HEAD"), cancellable = true, remap = false)
    private static void apotheosisjs$overrideLootCategory(ItemStack stack, CallbackInfoReturnable<LootCategory> cir) {
        LootCategory override = ApotheosisHooks.resolveLootCategoryOverride(stack);
        if (override != null) {
            cir.setReturnValue(override);
        }
    }
}
