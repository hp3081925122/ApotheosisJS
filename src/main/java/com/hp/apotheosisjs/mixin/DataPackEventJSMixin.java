package com.hp.apotheosisjs.mixin;

import com.hp.apotheosisjs.kubejs.ApotheosisJSPlugin;
import dev.latvian.mods.kubejs.bindings.event.ServerEvents;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.data.DataPackEventJS;
import dev.latvian.mods.kubejs.script.data.VirtualKubeJSDataPack;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在 KubeJS 6 构造高优先级 DataPackEventJS 时自动注入 ApothEvents.scriptedAffixes 与 ApothEvents.enchantingStats 数据，
 * 即使整合包未单独监听 ServerEvents.highPriorityData，也能确保新命名空间完整注册进 ResourceManager。
 */
@Mixin(value = DataPackEventJS.class, remap = false)
public abstract class DataPackEventJSMixin {
    @Shadow
    @Final
    private VirtualKubeJSDataPack virtualDataPack;

    @Shadow
    protected abstract void afterPosted(EventResult result);

    @Inject(method = "<init>", at = @At("TAIL"))
    private void apotheosisjs$emitHighPriorityData(VirtualKubeJSDataPack pack, MultiPackResourceManager manager, CallbackInfo ci) {
        if (this.virtualDataPack != null && this.virtualDataPack.high) {
            ApotheosisJSPlugin.emitHighPriorityData((DataPackEventJS) (Object) this);
            // 当用户脚本未注册 ServerEvents.highPriorityData 时，KubeJS 会跳过 afterPosted，需手动推送新命名空间
            if (!ServerEvents.HIGH_DATA.hasListeners()) {
                this.afterPosted(EventResult.PASS);
            }
        }
    }
}
