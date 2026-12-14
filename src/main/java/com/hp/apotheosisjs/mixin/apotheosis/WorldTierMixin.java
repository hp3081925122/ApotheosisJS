package com.hp.apotheosisjs.mixin.apotheosis;

import com.hp.apotheosisjs.hook.ApotheosisHooks;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 拦截 WorldTier.isUnlocked，允许脚本通过 ApothEvents.worldTierUnlock 自定义解锁条件。
 */
@Mixin(value = WorldTier.class, remap = false)
public class WorldTierMixin {

    @Inject(method = "isUnlocked", at = @At("RETURN"), cancellable = true, remap = false)
    private static void apotheosisjs$overrideWorldTierUnlock(Player player, WorldTier tier, CallbackInfoReturnable<Boolean> cir) {
        if (player == null || tier == null) {
            return;
        }
        boolean result = ApotheosisHooks.fireWorldTierUnlock(player, tier, cir.getReturnValueZ());
        if (result != cir.getReturnValueZ()) {
            cir.setReturnValue(result);
        }
    }
}
