package com.hp.apotheosisjs.mixin;

import com.hp.apotheosisjs.hook.ApothMixinHooks;
import dev.shadowsoffire.apotheosis.Apotheosis.ApotheosisReloadEvent;
import dev.shadowsoffire.apotheosis.ench.EnchModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在 Apotheosis 附魔模块重新加载 enchantments.cfg 后自动重跑 KubeJS 的 ApothEvents.enchantmentInfo 覆盖。
 */
@Mixin(value = EnchModule.class, remap = false)
public abstract class EnchModuleMixin {
    @Inject(method = "reload(Ldev/shadowsoffire/apotheosis/Apotheosis$ApotheosisReloadEvent;)V", at = @At("TAIL"))
    private void apotheosisjs$reapplyEnchantmentInfo(ApotheosisReloadEvent e, CallbackInfo ci) {
        ApothMixinHooks.fireEnchantmentInfo();
    }
}
